package com.churnofages.server;

import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.rival.Difficulty;
import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.CampaignRepository;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.churn.RivalSettings;
import com.churnofages.server.raid.RaidRepository;
import com.churnofages.server.raid.RaidSeeds;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Live raids through the API, against a real MongoDB in Docker. Skipped without Docker. The
 * rival's and the raid's seeds are fixed, and the clock is moved by hand, so every battle is
 * the same on every run.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import({GameApiTest.Config.class, RaidApiTest.FixedSeeds.class})
class RaidApiTest {

    private static final String PLAYER = "test-player-0004";
    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    @TestConfiguration
    static class FixedSeeds {
        @Bean
        @Primary
        RivalSettings fixedSeedRivalForRaids() {
            return new RivalSettings(Difficulty.NORMAL, () -> 42L);
        }

        @Bean
        @Primary
        RaidSeeds fixedRaidSeeds() {
            return new RaidSeeds(() -> 7L);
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

    @Autowired
    private RaidRepository raids;

    @Autowired
    private CampService campService;

    @Autowired
    private ChurnService churnService;

    @BeforeEach
    void reset() {
        camps.deleteAll();
        campaigns.deleteAll();
        raids.deleteAll();
        clock.set(T0);
    }

    /** Gives the player trained troops, and leaves the rival with only its Sabha and no troops. */
    private void readyForARaid(int guardians, int archers) {
        campService.change(PLAYER, (camp, now) -> camp.withArmy(
                camp.army().withUnits(Map.of(UnitType.GUARDIAN, guardians, UnitType.SKY_ARCHER, archers))));
        churnService.changeRivalCamp(PLAYER, (camp, now) -> camp
                .withBuildings(camp.buildings().stream().filter(b -> b.type() == BuildingType.SABHA).toList())
                .withArmy(Army.EMPTY));
    }

    @Test
    void withNoRaidUnderWayThereIsNothingToShow() throws Exception {
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raid").value(nullValue()));
    }

    @Test
    void aRaidNeedsTrainedTroops() throws Exception {
        readyForARaid(2, 0);

        start("{\"units\":{\"GUARDIAN\":0}}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_TROOPS"));
        start("{\"units\":{\"GUARDIAN\":3}}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_ENOUGH_TROOPS"));
        start("{\"units\":{\"DANAVA_WARRIOR\":1}}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WRONG_SIDE"));
        start("{\"units\":{\"ELEPHANT\":1}}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void startingARaidShowsTheRivalsCampAndTheTroopsToDrop() throws Exception {
        readyForARaid(4, 2);

        start("{\"units\":{\"GUARDIAN\":4,\"SKY_ARCHER\":1}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.tick").value(0))
                .andExpect(jsonPath("$.durationTicks").value(1800))
                .andExpect(jsonPath("$.endsAt").value("2026-12-18T00:03:00Z"))
                .andExpect(jsonPath("$.troops[?(@.type == 'GUARDIAN')].remaining").value(4))
                .andExpect(jsonPath("$.troops[?(@.type == 'SKY_ARCHER')].brought").value(1))
                .andExpect(jsonPath("$.champion.state").value("READY"))
                .andExpect(jsonPath("$.astra.used").value(false))
                .andExpect(jsonPath("$.structures[0].type").value("SABHA"))
                .andExpect(jsonPath("$.fighters", hasSize(0)));

        start("{\"units\":{\"GUARDIAN\":1}}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RAID_UNDER_WAY"));
    }

    @Test
    void dropsHappenAtTheServersTickAndOnlyNearTheEdge() throws Exception {
        readyForARaid(4, 0);
        start("{\"units\":{\"GUARDIAN\":4}}").andExpect(status().isOk());

        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":2,\"x\":12,\"y\":3}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OUTSIDE_DROP_ZONE"));
        input("{\"kind\":\"FIRE_ASTRA\",\"x\":12,\"y\":8}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CHAMPION_NOT_ON_FIELD"));

        clock.advance(Duration.ofMillis(1_250));
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":2,\"x\":0.5,\"y\":8}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tick").value(12))
                .andExpect(jsonPath("$.troops[0].remaining").value(2))
                .andExpect(jsonPath("$.fighters", hasSize(2)));

        // Polling replays the battle from its seed and inputs: the same moment gives the same picture.
        clock.advance(Duration.ofSeconds(3));
        String first = mvc.perform(get("/api/raids/current").with(player())).andReturn().getResponse().getContentAsString();
        String again = mvc.perform(get("/api/raids/current").with(player())).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Object>read(first, "$.raid.fighters")).isEqualTo(JsonPath.read(again, "$.raid.fighters"));
        assertThat(JsonPath.<Integer>read(first, "$.raid.tick")).isEqualTo(42);
        double x = JsonPath.<Double>read(first, "$.raid.fighters[0].x");
        assertThat(x).isGreaterThan(1.5);
    }

    @Test
    void aWonRaidMovesLootToThePlayerAndTakesItFromTheRival() throws Exception {
        readyForARaid(6, 0);
        start("{\"units\":{\"GUARDIAN\":6}}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":8}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":3,\"x\":0.5,\"y\":9}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_CHAMPION\",\"x\":0.5,\"y\":7}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.champion.state").value("ON_FIELD"));

        clock.advance(Duration.ofMinutes(4));
        double grainBefore = grain(mvc.perform(get("/api/state").with(player())).andReturn().getResponse().getContentAsString());
        double rivalGrainAtStart = raids.findAll().getFirst().getDefender().resources().get("GRAIN").amount();

        String finished = mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raid.status").value("FINISHED"))
                .andExpect(jsonPath("$.raid.result.reason").value("ALL_DESTROYED"))
                .andExpect(jsonPath("$.raid.result.victory").value(true))
                .andExpect(jsonPath("$.raid.result.destructionPercent").value(100))
                .andExpect(jsonPath("$.raid.result.raiderLosses", hasSize(0)))
                .andReturn().getResponse().getContentAsString();
        long loot = JsonPath.<Number>read(finished, "$.raid.result.lootGrain").longValue();
        assertThat(loot).isEqualTo((long) Math.floor(Math.floor(rivalGrainAtStart) * 0.4));
        assertThat(loot).isPositive();

        double grainAfter = grain(mvc.perform(get("/api/state").with(player())).andReturn().getResponse().getContentAsString());
        assertThat(grainAfter).isEqualTo(grainBefore + loot);
        double rivalGrainAfter = campaigns.findByPlayerId(PLAYER).orElseThrow().getRival().camp().resources().get("GRAIN").amount();
        assertThat(rivalGrainAfter).isLessThan(rivalGrainAtStart);

        // Reading it again doesn't pay the loot twice.
        mvc.perform(get("/api/raids/current").with(player())).andExpect(jsonPath("$.raid.status").value("FINISHED"));
        assertThat(grain(mvc.perform(get("/api/state").with(player())).andReturn().getResponse().getContentAsString()))
                .isEqualTo(grainAfter);

        mvc.perform(post("/api/raids/current/dismiss").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raid").value(nullValue()));
    }

    @Test
    void fallenTroopsLeaveTheArmyAfterTheRaid() throws Exception {
        readyForARaid(3, 0);
        // Give the rival a barracks with warriors to defend it.
        churnService.changeRivalCamp(PLAYER, (camp, now) -> {
            var buildings = new java.util.ArrayList<>(camp.buildings());
            buildings.add(new com.churnofages.rules.model.Building("b90", BuildingType.BARRACKS, 3, 2, 1, null));
            return camp.withBuildings(buildings).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, 8)));
        });
        start("{\"units\":{\"GUARDIAN\":2}}").andExpect(status().isOk());
        input("{\"kind\":\"DROP_TROOPS\",\"unit\":\"GUARDIAN\",\"count\":2,\"x\":0.5,\"y\":3}").andExpect(status().isOk());

        clock.advance(Duration.ofMinutes(4));
        mvc.perform(get("/api/raids/current").with(player()))
                .andExpect(jsonPath("$.raid.result.reason").value("TIME_UP"))
                .andExpect(jsonPath("$.raid.result.victory").value(false))
                .andExpect(jsonPath("$.raid.result.raiderLosses[0].count").value(2));

        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.army.units.GUARDIAN").value(1));
    }

    @Test
    void retreatingEndsTheRaidAtOnce() throws Exception {
        readyForARaid(2, 0);
        start("{\"units\":{\"GUARDIAN\":2}}").andExpect(status().isOk());
        clock.advance(Duration.ofSeconds(2));

        input("{\"kind\":\"RETREAT\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.result.reason").value("RETREAT"))
                .andExpect(jsonPath("$.tick").value(20));

        input("{\"kind\":\"DROP_CHAMPION\",\"x\":0.5,\"y\":7}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_RAID"));

        // A new raid can start once the last one is over.
        start("{\"units\":{\"GUARDIAN\":2}}").andExpect(status().isOk());
    }

    private static double grain(String stateJson) {
        return JsonPath.<Number>read(stateJson, "$.camp.resources.GRAIN.amount").doubleValue();
    }

    private ResultActions start(String body) throws Exception {
        return mvc.perform(post("/api/raids").with(player()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions input(String body) throws Exception {
        return mvc.perform(post("/api/raids/current/inputs").with(player())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static RequestPostProcessor player() {
        return jwt().jwt(token -> token.subject(PLAYER));
    }
}
