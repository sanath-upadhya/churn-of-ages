package com.churnofages.server;

import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.churn.CampaignRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The rope post and churn meter API against a real MongoDB (and the accounts' PostgreSQL) in
 * Docker. Skipped without Docker. Calls are signed in as {@link #PLAYER} with {@link #player()}.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(GameApiTest.Config.class)
class ChurnApiTest {

    private static final String PLAYER = "test-player-0002";
    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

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
    void firstVisitShowsAnEmptyMeterAndNoRopePost() throws Exception {
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.churn.playerSide").value("DEVA"))
                .andExpect(jsonPath("$.churn.progress").value(0.0))
                .andExpect(jsonPath("$.churn.limit").value(1500.0))
                .andExpect(jsonPath("$.churn.treasures[0].key").value("KAMADHENU"))
                .andExpect(jsonPath("$.churn.treasures[0].points").value(1500))
                .andExpect(jsonPath("$.churn.ropePost.built").value(false))
                .andExpect(jsonPath("$.churn.ropePost.workerSlots").value(0))
                .andExpect(jsonPath("$.state.camp.faction").value("DEVA"));
    }

    @Test
    void aShiftNeedsAFinishedRopePost() throws Exception {
        command("START_SHIFT", 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_ROPE_POST"));
    }

    @Test
    void workersPullTheMeterAndTheirGrainComesOutOfTheCamp() throws Exception {
        buildRopePost();

        command("START_SHIFT", 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.churn.sides.DEVA.workers").value(3))
                .andExpect(jsonPath("$.churn.sides.DEVA.pullPerHour").value(150.0))
                .andExpect(jsonPath("$.churn.sides.DEVA.shiftEndsAt").value("2026-12-18T02:02:00Z"))
                .andExpect(jsonPath("$.churn.events[0].type").value("SHIFT_STARTED"))
                // 500 - 150 for the rope post - 90 for three workers.
                .andExpect(jsonPath("$.state.camp.resources.GRAIN.amount").value(260.0));

        command("START_SHIFT", 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SHIFT_RUNNING"));

        // The computer-run asura rival pulls the same meter, so check the deva side's own pull.
        // Its turns split the settling into smaller steps, so allow for rounding.
        clock.advance(Duration.ofHours(1));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.sides.DEVA.totalPull", closeTo(150.0, 1e-6)));

        clock.advance(Duration.ofHours(2));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.sides.DEVA.totalPull", closeTo(300.0, 1e-6)))
                .andExpect(jsonPath("$.churn.sides.DEVA.workers").isEmpty())
                .andExpect(jsonPath("$.churn.events[?(@.side == 'DEVA')].type").value("SHIFT_ENDED"));
    }

    @Test
    void workersCanBeCalledHome() throws Exception {
        buildRopePost();
        command("START_SHIFT", 2).andExpect(status().isOk());

        clock.advance(Duration.ofMinutes(30));
        mvc.perform(post("/api/churn/commands")
                        .with(player())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"RECALL_WORKERS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.churn.sides.DEVA.totalPull", closeTo(50.0, 1e-6)))
                .andExpect(jsonPath("$.churn.events[?(@.side == 'DEVA')].recalled").value(true));
    }

    @Test
    void tooManyWorkersIsRefusedAndNothingIsCharged() throws Exception {
        buildRopePost();

        command("START_SHIFT", 4)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BAD_WORKER_COUNT"));

        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.resources.GRAIN.amount").value(350.0));
    }

    /** Places a rope post and waits the two minutes it takes to build. */
    private void buildRopePost() throws Exception {
        mvc.perform(post("/api/commands")
                        .with(player())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"PLACE_BUILDING\",\"payload\":{\"buildingType\":\"ROPE_POST\",\"x\":2,\"y\":2}}"))
                .andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/churn").with(player()))
                .andExpect(jsonPath("$.churn.ropePost.level").value(1))
                .andExpect(jsonPath("$.churn.ropePost.workerSlots").value(3));
    }

    private ResultActions command(String type, int workers) throws Exception {
        return mvc.perform(post("/api/churn/commands")
                .with(player())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"%s\",\"payload\":{\"workers\":%d}}".formatted(type, workers)));
    }

    @Test
    void requestsWithoutASignInAreRejected() throws Exception {
        mvc.perform(get("/api/churn")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/churn/commands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"RECALL_WORKERS\"}"))
                .andExpect(status().isUnauthorized());
    }

    /** Signed in as {@link #PLAYER}: the token's subject is the account id that owns the camp. */
    private static RequestPostProcessor player() {
        return jwt().jwt(j -> j.subject(PLAYER));
    }
}
