package com.churnofages.server;

import com.churnofages.server.camp.CampRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the API against a real MongoDB (and the accounts' PostgreSQL) in Docker. Skipped when
 * Docker isn't available. Calls are signed in as {@link #PLAYER} with {@link #player()}.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(GameApiTest.Config.class)
class GameApiTest {

    private static final String PLAYER = "test-player-0001";
    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    @TestConfiguration
    static class Config {
        @Bean
        @ServiceConnection
        MongoDBContainer mongoContainer() {
            return new MongoDBContainer("mongo:8");
        }

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresContainer() {
            return new PostgreSQLContainer("postgres:16");
        }

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(T0);
        }
    }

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
    void firstVisitCreatesADevaCampWithASabha() throws Exception {
        mvc.perform(get("/api/state").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.faction").value("DEVA"))
                .andExpect(jsonPath("$.camp.buildings[0].type").value("SABHA"))
                .andExpect(jsonPath("$.camp.buildings[0].level").value(1))
                .andExpect(jsonPath("$.camp.resources.GRAIN.amount").value(500.0))
                .andExpect(jsonPath("$.camp.storageCap").value(1500));
    }

    @Test
    void theServerEnforcesTheBuildTimer() throws Exception {
        place("FIELDS", 2, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.buildings[1].level").value(0))
                .andExpect(jsonPath("$.camp.buildings[1].upgradeFinishesAt").value("2026-12-18T00:00:30Z"))
                .andExpect(jsonPath("$.events[0].type").value("BUILDING_PLACED"));

        // The builder is busy until the fields finish.
        clock.advance(Duration.ofSeconds(10));
        place("TIMBER_YARD", 5, 2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BUILDER_BUSY"));

        clock.advance(Duration.ofSeconds(20));
        mvc.perform(get("/api/state").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.buildings[1].level").value(1))
                .andExpect(jsonPath("$.camp.resources.GRAIN.ratePerHour").value(240.0))
                .andExpect(jsonPath("$.events[0].type").value("UPGRADE_FINISHED"));

        place("TIMBER_YARD", 5, 2).andExpect(status().isOk());
    }

    @Test
    void refusedCommandsLeaveTheCampUnchanged() throws Exception {
        place("FIELDS", 11, 7)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OVERLAPS"));

        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.buildings.length()").value(1))
                .andExpect(jsonPath("$.camp.resources.TIMBER.amount").value(500.0));
    }

    @Test
    void requestsWithoutASignInAreRejected() throws Exception {
        mvc.perform(get("/api/state")).andExpect(status().isUnauthorized());
    }

    @Test
    void theCatalogListsEveryBuilding() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buildings.length()").value(21))
                .andExpect(jsonPath("$.buildings[1].type").value("FIELDS"))
                .andExpect(jsonPath("$.buildings[1].levels[0].buildSeconds").value(30))
                .andExpect(jsonPath("$.buildings[10].type").value("RITUAL_GROUND"))
                .andExpect(jsonPath("$.buildings[10].levels[0].tapasPerHour").value(30))
                .andExpect(jsonPath("$.buildings[10].levels[0].tapasStorage").value(300))
                .andExpect(jsonPath("$.buildings[11].type").value("SIEGE_WORKSHOP"))
                .andExpect(jsonPath("$.buildings[11].maxCountBySabhaLevel[2]").value(1))
                .andExpect(jsonPath("$.training.units[?(@.type == 'GAJA_RAM')].trainedAt").value("SIEGE_WORKSHOP"))
                .andExpect(jsonPath("$.training.siegeLevels[0].units").value(2))
                .andExpect(jsonPath("$.buildings[19].type").value("ORE_PIT"))
                .andExpect(jsonPath("$.buildings[19].levels[0].orePerHour").value(120))
                .andExpect(jsonPath("$.buildings[19].levels[2].orePerHour").value(400))
                .andExpect(jsonPath("$.buildings[19].maxCountBySabhaLevel[2]").value(2))
                .andExpect(jsonPath("$.buildings[20].type").value("FORGE"))
                .andExpect(jsonPath("$.buildings[20].levels[1].ore").value(300))
                .andExpect(jsonPath("$.buildings[20].maxCountBySabhaLevel[2]").value(1))
                .andExpect(jsonPath("$.forge.percentPerLevel").value(10))
                .andExpect(jsonPath("$.forge.levels[0].ore").value(200))
                .andExpect(jsonPath("$.forge.levels[2].timber").value(1000))
                .andExpect(jsonPath("$.forge.levels[2].seconds").value(3000));
    }

    @Test
    void aNewCampHasForgedNothingAndCannotForgeWithoutAForge() throws Exception {
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.army.forge.weapons").value(0))
                .andExpect(jsonPath("$.camp.army.forge.armor").value(0))
                .andExpect(jsonPath("$.camp.army.forge.job").doesNotExist());
        command("""
                {"type":"FORGE_UPGRADE","payload":{"line":"WEAPONS"}}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_FORGE"));
    }

    @Test
    void aNewCampHasNoOre() throws Exception {
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.resources.ORE.amount").value(0.0))
                .andExpect(jsonPath("$.camp.resources.ORE.ratePerHour").value(0.0));
    }

    @Test
    void aNewCampHasNoTapasAndNowhereToStoreIt() throws Exception {
        mvc.perform(get("/api/state").with(player()))
                .andExpect(jsonPath("$.camp.resources.TAPAS.amount").value(0.0))
                .andExpect(jsonPath("$.camp.tapasCap").value(0));
    }

    @Test
    void aRunOfWallsIsOneBuildAndAFinishedBuildingCanMove() throws Exception {
        command("""
                {"type":"PLACE_WALL_RUN","payload":{"x":2,"y":3,"toX":2,"toY":9}}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.buildings.length()").value(8))
                .andExpect(jsonPath("$.camp.buildings[1].job").value("run-b2"))
                .andExpect(jsonPath("$.camp.buildings[7].upgradeFinishesAt").value("2026-12-18T00:01:10Z"))
                .andExpect(jsonPath("$.camp.resources.TIMBER.amount").value(325.0))
                .andExpect(jsonPath("$.events[0].type").value("WALLS_PLACED"))
                .andExpect(jsonPath("$.events[0].count").value(7));
        command("""
                {"type":"PLACE_WALL_RUN","payload":{"x":4,"y":3,"toX":6,"toY":5}}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_STRAIGHT"));

        clock.advance(Duration.ofSeconds(70));
        command("""
                {"type":"MOVE_BUILDING","payload":{"buildingId":"b2","x":5,"y":3}}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.buildings[1].x").value(5))
                .andExpect(jsonPath("$.events[?(@.type == 'BUILDING_MOVED')]").exists());
        command("""
                {"type":"RAISE_WALLS","payload":{"level":1}}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAPPED_BY_SABHA"));
        command("""
                {"type":"RAISE_WALLS","payload":{}}
                """)
                .andExpect(status().isBadRequest());
    }

    private org.springframework.test.web.servlet.ResultActions command(String body) throws Exception {
        return mvc.perform(post("/api/commands")
                .with(player())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private org.springframework.test.web.servlet.ResultActions place(String type, int x, int y) throws Exception {
        String body = """
                {"type":"PLACE_BUILDING","payload":{"buildingType":"%s","x":%d,"y":%d}}
                """.formatted(type, x, y);
        return mvc.perform(post("/api/commands")
                .with(player())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** Signed in as {@link #PLAYER}: the token's subject is the account id that owns the camp. */
    static RequestPostProcessor player() {
        return jwt().jwt(j -> j.subject(PLAYER));
    }

    /** A clock the tests move by hand, so timers can be checked without waiting. */
    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void set(Instant instant) {
            now = instant;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
