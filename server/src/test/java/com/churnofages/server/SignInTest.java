package com.churnofages.server;

import com.churnofages.server.camp.CampRepository;
import com.jayway.jsonpath.JsonPath;
import com.sanathupadhya.auth.mail.VerificationEmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sign-up, sign-in and each player's own camp, end to end through auth-starter, against real
 * MongoDB and PostgreSQL in Docker. Skipped when Docker isn't available.
 */
@SpringBootTest(properties = "auth.jwt-secret=test-secret-test-secret-test-secret-0123")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(SignInTest.Config.class)
class SignInTest {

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

        /** Keeps the emailed codes instead of sending them. */
        @Bean
        CapturedCodes verificationEmailSender() {
            return new CapturedCodes();
        }
    }

    static class CapturedCodes implements VerificationEmailSender {
        final Map<String, String> byEmail = new ConcurrentHashMap<>();

        @Override
        public void sendCode(String to, String username, String code, Duration validFor) {
            byEmail.put(to, code);
        }

        @Override
        public void sendPasswordResetCode(String to, String username, String code, Duration validFor) {
            byEmail.put(to, code);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CapturedCodes codes;

    @Autowired
    private CampRepository camps;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void reset() {
        camps.deleteAll();
        jdbc.sql("DELETE FROM pending_registrations").update();
        jdbc.sql("DELETE FROM users").update();
        codes.byEmail.clear();
    }

    @Test
    void aNewPlayerSignsUpWithTheEmailedCodeAndGetsACamp() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");

        mvc.perform(get("/api/state").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camp.faction").value("DEVA"))
                .andExpect(jsonPath("$.camp.buildings[0].type").value("SABHA"));
    }

    @Test
    void signingInAgainOpensTheSameCamp() throws Exception {
        String first = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        place(first, "FIELDS", 2, 2).andExpect(status().isOk());

        String again = login("ARJUNA@example.com", "gandiva-bow-42");
        mvc.perform(get("/api/state").header("Authorization", "Bearer " + again))
                .andExpect(jsonPath("$.camp.buildings.length()").value(2));
    }

    @Test
    void eachPlayerHasTheirOwnCamp() throws Exception {
        String arjuna = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        String bhima = signUp("bhima", "bhima@example.com", "mace-of-wind-7");
        place(arjuna, "FIELDS", 2, 2).andExpect(status().isOk());

        mvc.perform(get("/api/state").header("Authorization", "Bearer " + bhima))
                .andExpect(jsonPath("$.camp.buildings.length()").value(1));
        assertThat(camps.count()).isEqualTo(2);
    }

    @Test
    void aWrongPasswordIsRefused() throws Exception {
        signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"arjuna\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aForgedTokenIsRefused() throws Exception {
        mvc.perform(get("/api/state").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theCatalogNeedsNoSignIn() throws Exception {
        mvc.perform(get("/api/catalog")).andExpect(status().isOk());
    }

    private String signUp(String username, String email, String password) throws Exception {
        String started = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}"
                                .formatted(username, email, password)))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(started, "$.id");
        String verified = mvc.perform(post("/api/auth/register/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"registrationId\":\"%s\",\"code\":\"%s\"}".formatted(id, codes.byEmail.get(email))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.username").value(username))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(verified, "$.accessToken");
    }

    private String login(String login, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"%s\",\"password\":\"%s\"}".formatted(login, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private org.springframework.test.web.servlet.ResultActions place(String token, String type, int x, int y)
            throws Exception {
        return mvc.perform(post("/api/commands").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"PLACE_BUILDING\",\"payload\":{\"buildingType\":\"%s\",\"x\":%d,\"y\":%d}}"
                        .formatted(type, x, y)));
    }
}
