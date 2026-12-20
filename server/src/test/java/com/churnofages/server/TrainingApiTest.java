package com.churnofages.server;

import com.churnofages.server.GameApiTest.MutableClock;
import com.churnofages.server.camp.CampRepository;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Barracks training through the API, against a real MongoDB (and the accounts' PostgreSQL).
 * Skipped when Docker isn't available. Calls are signed in as {@link #PLAYER}.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(GameApiTest.Config.class)
class TrainingApiTest {

    private static final String PLAYER = "test-player-0002";
    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private CampRepository repository;

    @BeforeEach
    void reset() {
        repository.deleteAll();
        clock.set(T0);
    }

    @Test
    void aNewCampHasNoArmyAndNoBarracks() throws Exception {
        state()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.army.units.GUARDIAN").value(0))
                .andExpect(jsonPath("$.camp.army.queue.length()").value(0))
                .andExpect(jsonPath("$.camp.army.barracksLevel").value(0))
                .andExpect(jsonPath("$.camp.army.armySpace").value(0));

        command("""
                {"type":"TRAIN_UNITS","payload":{"unitType":"GUARDIAN","count":1}}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_BARRACKS"));
    }

    @Test
    void theServerTrainsGuardiansOnItsOwnClock() throws Exception {
        buildBarracks();

        command("""
                {"type":"TRAIN_UNITS","payload":{"unitType":"GUARDIAN","count":3}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.army.queue[0].id").value("t1"))
                .andExpect(jsonPath("$.camp.army.queue[0].finishesAt").value("2026-12-18T00:03:00Z"))
                .andExpect(jsonPath("$.camp.army.queue[0].nextUnitAt").value("2026-12-18T00:02:20Z"))
                .andExpect(jsonPath("$.camp.army.armyUsed").value(3))
                // 500 - 200 for the barracks, then 3 x 40 for the guardians.
                .andExpect(jsonPath("$.camp.resources.GRAIN.amount").value(180.0))
                .andExpect(jsonPath("$.events[0].type").value("TRAINING_STARTED"));

        clock.advance(Duration.ofSeconds(45));
        state()
                .andExpect(jsonPath("$.camp.army.units.GUARDIAN").value(2))
                .andExpect(jsonPath("$.camp.army.queue[0].delivered").value(2))
                .andExpect(jsonPath("$.events[0].type").value("UNITS_TRAINED"))
                .andExpect(jsonPath("$.events[0].count").value(2));

        clock.advance(Duration.ofMinutes(5));
        state()
                .andExpect(jsonPath("$.camp.army.units.GUARDIAN").value(3))
                .andExpect(jsonPath("$.camp.army.queue.length()").value(0));
    }

    @Test
    void skyArchersAreLockedAtBarracksLevelOne() throws Exception {
        buildBarracks();
        command("""
                {"type":"TRAIN_UNITS","payload":{"unitType":"SKY_ARCHER","count":1}}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UNIT_LOCKED"));
    }

    @Test
    void cancellingABatchRefundsIt() throws Exception {
        buildBarracks();
        command("""
                {"type":"TRAIN_UNITS","payload":{"unitType":"GUARDIAN","count":2}}""");

        command("""
                {"type":"CANCEL_TRAINING","payload":{"batchId":"t1"}}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.army.queue.length()").value(0))
                .andExpect(jsonPath("$.camp.resources.GRAIN.amount").value(300.0))
                .andExpect(jsonPath("$.events[0].type").value("TRAINING_CANCELLED"));
    }

    @Test
    void badTrainingRequestsAreRejected() throws Exception {
        command("""
                {"type":"TRAIN_UNITS","payload":{"unitType":"GUARDIAN"}}""")
                .andExpect(status().isBadRequest());
        command("""
                {"type":"TRAIN_UNITS","payload":{"unitType":"ELEPHANT","count":1}}""")
                .andExpect(status().isBadRequest());
    }

    @Test
    void theCatalogListsUnitsAndBarracksLevels() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.training.units.length()").value(3))
                .andExpect(jsonPath("$.training.units[2].type").value("GANDHARVA_RIDER"))
                .andExpect(jsonPath("$.training.units[2].trainedAt").value("STABLE"))
                .andExpect(jsonPath("$.training.units[2].housing").value(2))
                .andExpect(jsonPath("$.training.stableLevels[0].riders").value(4))
                .andExpect(jsonPath("$.training.units[0].type").value("GUARDIAN"))
                .andExpect(jsonPath("$.training.units[0].trainSeconds").value(20))
                .andExpect(jsonPath("$.training.units[1].barracksLevel").value(2))
                .andExpect(jsonPath("$.training.barracksLevels[0].armySpace").value(20));
    }

    /** Places a barracks at T0 and moves the clock to when it finishes, two minutes later. */
    private void buildBarracks() throws Exception {
        command("""
                {"type":"PLACE_BUILDING","payload":{"buildingType":"BARRACKS","x":2,"y":2}}""")
                .andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(2));
        state().andExpect(jsonPath("$.camp.army.barracksLevel").value(1));
    }

    private ResultActions state() throws Exception {
        return mvc.perform(get("/api/state").with(player()));
    }

    private ResultActions command(String body) throws Exception {
        return mvc.perform(post("/api/commands")
                .with(player())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** Signed in as {@link #PLAYER}: the token's subject is the account id that owns the camp. */
    private static RequestPostProcessor player() {
        return jwt().jwt(j -> j.subject(PLAYER));
    }
}
