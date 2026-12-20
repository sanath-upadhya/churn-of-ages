package com.churnofages.server;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * What the live socket tests share: the server on a real port with MongoDB and PostgreSQL in
 * Docker, real sign-ups for real tokens, a clock that starts at the real time (tokens are checked
 * against it) and is moved on by hand, and a STOMP client. Skipped without Docker.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "auth.jwt-secret=test-secret-test-secret-test-secret-0123",
        "game.live.allowed-origins=" + LiveSocketTestSupport.ORIGIN})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(LiveSocketTestSupport.Config.class)
abstract class LiveSocketTestSupport {

    static final String ORIGIN = "http://localhost:5173";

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
        SignInTest.CapturedCodes verificationEmailSender() {
            return new SignInTest.CapturedCodes();
        }

        @Bean
        @Primary
        GameApiTest.MutableClock testClock() {
            return new GameApiTest.MutableClock(Instant.now());
        }
    }

    @LocalServerPort
    int port;

    @Autowired
    MockMvc mvc;

    @Autowired
    SignInTest.CapturedCodes codes;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JwtDecoder decoder;

    @Autowired
    GameApiTest.MutableClock clock;

    WebSocketStompClient client;
    private final List<StompSession> opened = new ArrayList<>();

    @BeforeEach
    void resetSignIns() {
        jdbc.sql("DELETE FROM pending_registrations").update();
        jdbc.sql("DELETE FROM users").update();
        codes.byEmail.clear();
        clock.set(Instant.now());
        client = new WebSocketStompClient(new StandardWebSocketClient());
    }

    @AfterEach
    void closeSockets() {
        opened.forEach(s -> {
            if (s.isConnected()) {
                s.disconnect();
            }
        });
        opened.clear();
        client.stop();
    }

    CompletableFuture<StompSession> connect(String token) {
        return connect(token, ORIGIN);
    }

    CompletableFuture<StompSession> connect(String token, String origin) {
        WebSocketHttpHeaders handshake = new WebSocketHttpHeaders();
        handshake.setOrigin(origin);
        StompHeaders connect = new StompHeaders();
        if (token != null) {
            connect.add("Authorization", "Bearer " + token);
        }
        CompletableFuture<StompSession> future = client.connectAsync(
                "ws://localhost:" + port + "/api/ws", handshake, connect, new StompSessionHandlerAdapter() {
                });
        return future.thenApply(s -> {
            opened.add(s);
            return s;
        });
    }

    static void follow(StompSession session, String destination, BlockingQueue<String> into) {
        session.subscribe(destination, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                into.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });
    }

    static void awaitClosed(StompSession session) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (session.isConnected() && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }
        assertThat(session.isConnected()).as("socket closed").isFalse();
    }

    String idOf(String token) {
        return decoder.decode(token).getSubject();
    }

    String signUp(String username, String email, String password) throws Exception {
        String started = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}"
                                .formatted(username, email, password)))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(started, "$.id");
        String verified = mvc.perform(post("/api/auth/register/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"registrationId\":\"%s\",\"code\":\"%s\"}".formatted(id, codes.byEmail.get(email))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(verified, "$.accessToken");
    }
}
