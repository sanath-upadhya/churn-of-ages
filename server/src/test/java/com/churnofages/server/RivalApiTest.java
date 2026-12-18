package com.churnofages.server;

import com.churnofages.rules.rival.Difficulty;
import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.churn.CampaignRepository;
import com.churnofages.server.churn.RivalSettings;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The computer-run asura rival through the API, against a real MongoDB in Docker. Skipped
 * without Docker. The rival's seed is fixed so its moves are the same on every run.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import({GameApiTest.Config.class, RivalApiTest.FixedSeed.class})
class RivalApiTest {

    private static final String PLAYER = "test-player-0003";
    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    @TestConfiguration
    static class FixedSeed {
        @Bean
        @Primary
        RivalSettings fixedSeedRival() {
            return new RivalSettings(Difficulty.NORMAL, () -> 42L);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private GameApiTest.MutableClock clock;

    @Autowired
    private CampRepository camps;

    @Autowired
    private CampaignRepository campaigns;

    @BeforeEach
    void reset() {
        camps.deleteAll();
        campaigns.deleteAll();
        clock.set(T0);
    }

    @Test
    void theRivalStartsWithAnAsuraCampAndTakesItsFirstTurnAtOnce() throws Exception {
        mvc.perform(get("/api/rival").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.difficulty").value("NORMAL"))
                .andExpect(jsonPath("$.campLevel").value(1))
                .andExpect(jsonPath("$.recentMoves[0].kind").value("BUILD"))
                .andExpect(jsonPath("$.recentMoves[0].text").value("Started building fields"))
                .andExpect(jsonPath("$.buildings[?(@.type == 'FIELDS')].upgradeFinishesAt").isNotEmpty())
                .andExpect(jsonPath("$.army.units[0].type").value("DANAVA_WARRIOR"))
                .andExpect(jsonPath("$.army.units[1].type").value("DAITYA_SLINGER"))
                .andExpect(jsonPath("$.rope.totalPull").value(0.0));
    }

    @Test
    void whileThePlayerIsAwayTheRivalBuildsTrainsAndPullsTheSharedMeter() throws Exception {
        mvc.perform(get("/api/rival").with(player())).andExpect(status().isOk());

        clock.advance(Duration.ofHours(6));
        var rival = mvc.perform(get("/api/rival").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buildings[?(@.type == 'ROPE_POST')]").isNotEmpty())
                .andExpect(jsonPath("$.buildings[?(@.type == 'BARRACKS')]").isNotEmpty())
                .andExpect(jsonPath("$.army.units[0].trained", greaterThan(0)))
                .andExpect(jsonPath("$.rope.totalPull", greaterThan(0.0)))
                .andExpect(jsonPath("$.rope.playerTotalPull").value(0.0))
                .andReturn().getResponse().getContentAsString();
        double asuraPull = JsonPath.read(rival, "$.rope.totalPull");

        // The meter the player sees counts the rival's pull on the asura side.
        var churn = mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.sides.DEVA.totalPull").value(0.0))
                .andReturn().getResponse().getContentAsString();
        double asuraOnMeter = JsonPath.read(churn, "$.churn.sides.ASURA.totalPull");
        double progress = JsonPath.read(churn, "$.churn.progress");
        assertThat(asuraOnMeter).isEqualTo(asuraPull);
        assertThat(progress).isEqualTo(asuraPull);

        // The player's own camp is untouched and still deva.
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.faction").value("DEVA"))
                .andExpect(jsonPath("$.camp.buildings.length()").value(1));
    }

    @Test
    void readingTwiceAtTheSameMomentChangesNothing() throws Exception {
        clock.advance(Duration.ofHours(1));
        String first = mvc.perform(get("/api/rival").with(player())).andReturn().getResponse().getContentAsString();
        String second = mvc.perform(get("/api/rival").with(player())).andReturn().getResponse().getContentAsString();
        assertThat(second).isEqualTo(first);
    }

    @Test
    void requestsWithoutASignInAreRejected() throws Exception {
        mvc.perform(get("/api/rival")).andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor player() {
        return jwt().jwt(j -> j.subject(PLAYER));
    }
}
