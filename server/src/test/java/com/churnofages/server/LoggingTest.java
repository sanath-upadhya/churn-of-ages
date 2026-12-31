package com.churnofages.server;

import com.churnofages.rules.model.UnitType;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.ChurnService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The log as production writes it: JSON lines whose fields alerts key on (docs/logging.md). Reads
 * the real console output, so it also covers the settings in application.yml and what the
 * libraries log. Each test has its own player.
 */
@SpringBootTest(properties = {
        "auth.jwt-secret=test-secret-test-secret-test-secret-0123",
        "logging.structured.format.console=logstash"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@ExtendWith(OutputCaptureExtension.class)
@Import(LoggingTest.Config.class)
class LoggingTest {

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
    }

    /**
     * Spring sets logging up once per JVM, so without this the format would be whatever the first
     * test class to run used. Before: this class's context sets it up afresh. After: the next one's does.
     */
    @BeforeAll
    @AfterAll
    static void setLoggingUpAfresh() {
        LoggingSystem.get(LoggingTest.class.getClassLoader()).cleanUp();
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CampService camps;

    @MockitoSpyBean
    private ChurnService churn;

    @Test
    void aRequestIsTakenApartIntoFields(CapturedOutput output) throws Exception {
        mvc.perform(get("/api/state").with(player("reader")).header("X-Request-Id", "req-1")).andExpect(status().isOk());

        Map<String, Object> line = only(output, "http_request");
        assertThat(line).containsEntry("level", "INFO").containsEntry("service", "churn-server")
                .containsEntry("method", "GET").containsEntry("path", "/api/state").containsEntry("status", 200)
                .containsEntry("requestId", "req-1").containsEntry("playerId", "reader")
                .containsKeys("@timestamp", "message", "logger_name", "duration_ms", "ip", "version")
                .doesNotContainKeys("@version", "level_value");
        assertThat(only(output, "camp_created")).containsEntry("playerId", "reader").containsEntry("requestId", "req-1");
    }

    @Test
    void aRaidWhosePayoutFailsIsAnError(CapturedOutput output) throws Exception {
        startRaid("raider");
        doThrow(new DataAccessResourceFailureException("no database")).when(churn).changeRivalCamp(eq("raider"), any());

        send("raider", "/api/raids/current/inputs", "{\"kind\":\"RETREAT\"}", 500);

        Map<String, Object> line = only(output, "raid_payout_failed");
        assertThat(line).containsEntry("level", "ERROR").containsEntry("step", "rival_camp")
                .containsEntry("playerId", "raider").containsKey("raidId");
        assertThat((String) line.get("stack_trace")).contains("no database");
        // The library's own line for the same failure has a name and the player too.
        assertThat(only(output, "unhandled_error")).containsEntry("level", "ERROR").containsEntry("playerId", "raider")
                .containsEntry("requestId", line.get("requestId"));
        assertThat(events(output, "http_request")).anySatisfy(l ->
                assertThat(l).containsEntry("status", 500).containsEntry("level", "WARN"));
        assertThat(events(output, "raid_finished")).isEmpty();
    }

    /** The caller takes a lost race for "someone else finished it" and carries on, so only the log shows this. */
    @Test
    void aPayoutLostToAnotherChangeIsAnErrorEvenThoughThePlayerSeesNone(CapturedOutput output) throws Exception {
        startRaid("racer");
        doThrow(new OptimisticLockingFailureException("someone else saved")).when(churn)
                .changeRivalCamp(eq("racer"), any());

        send("racer", "/api/raids/current/inputs", "{\"kind\":\"RETREAT\"}", 409);

        assertThat(only(output, "raid_payout_failed")).containsEntry("level", "ERROR").containsEntry("playerId", "racer");
    }

    @Test
    void aRaidThatWorksIsLoggedFromStartToFinish(CapturedOutput output) throws Exception {
        startRaid("winner");
        send("winner", "/api/raids/current/inputs", "{\"kind\":\"RETREAT\"}", 200);

        Object raidId = only(output, "raid_started").get("raidId");
        assertThat(only(output, "raid_finished")).containsEntry("raidId", raidId).containsEntry("victory", false)
                .containsEntry("target", "CAMP").containsEntry("level", "INFO");
    }

    @Test
    void refusalsAndBadRequestsAreNotErrors(CapturedOutput output) throws Exception {
        send("builder", "/api/raids/current/inputs", "{\"kind\":\"RETREAT\"}", 409);
        send("builder", "/api/commands", "{\"type\":\"FLY\\nERROR fake line\",\"payload\":{}}", 400);
        send("builder", "/api/commands", "not json", 400);

        assertThat(only(output, "command_refused")).containsEntry("reason", "NO_RAID").containsEntry("level", "INFO");
        assertThat(events(output, "bad_request")).hasSize(2).allSatisfy(l ->
                assertThat(l).containsEntry("level", "INFO").containsKey("error"));
        assertThat(lines(output)).noneMatch(l -> "ERROR".equals(l.get("level")));
    }

    @Test
    void failedSignInsAreLoggedWithoutTheNameTyped(CapturedOutput output) throws Exception {
        mvc.perform(json("/api/auth/login", "{\"login\":\"someone@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());

        assertThat(only(output, "login_failed")).containsEntry("level", "INFO").containsKeys("outcome", "ip")
                .doesNotContainKey("playerId");
        assertThat(output.getAll()).doesNotContain("someone@example.com", "wrong-password");
    }

    @Test
    void aBrowsersCrashesAreLoggedCutToSizeAndOnlyAFewAMinute(CapturedOutput output) throws Exception {
        String report = "{\"kind\":\"error\",\"message\":\"TypeError: x\",\"stack\":\"" + "s".repeat(20_000)
                + "\",\"page\":\"/\"}";
        for (int i = 0; i < 15; i++) {
            send("crasher", "/api/client-errors", report, 204);
        }
        mvc.perform(json("/api/client-errors", report)).andExpect(status().isUnauthorized());

        List<Map<String, Object>> crashes = events(output, "client_error");
        assertThat(crashes).hasSize(10).allSatisfy(l -> assertThat(l).containsEntry("level", "WARN")
                .containsEntry("error", "TypeError: x").containsEntry("playerId", "crasher"));
        assertThat((String) crashes.getFirst().get("client_stack")).hasSize(4_000);
    }

    private void startRaid(String playerId) throws Exception {
        camps.change(playerId, (camp, now) -> camp.withArmy(camp.army().withUnits(Map.of(UnitType.GUARDIAN, 2))));
        send(playerId, "/api/raids", "{\"units\":{\"GUARDIAN\":2}}", 200);
    }

    private void send(String playerId, String path, String body, int status) throws Exception {
        mvc.perform(json(path, body).with(player(playerId))).andExpect(status().is(status));
    }

    private static MockHttpServletRequestBuilder json(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestPostProcessor player(String id) {
        return jwt().jwt(token -> token.subject(id));
    }

    private static List<Map<String, Object>> lines(CapturedOutput output) {
        return output.getOut().lines().filter(l -> l.startsWith("{"))
                .map(l -> JsonPath.<Map<String, Object>>read(l, "$")).toList();
    }

    private static List<Map<String, Object>> events(CapturedOutput output, String event) {
        return lines(output).stream().filter(l -> event.equals(l.get("event"))).toList();
    }

    private static Map<String, Object> only(CapturedOutput output, String event) {
        List<Map<String, Object>> found = events(output, event);
        assertThat(found).as(event).hasSize(1);
        return found.getFirst();
    }
}
