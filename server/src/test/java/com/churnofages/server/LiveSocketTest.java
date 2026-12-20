package com.churnofages.server;

import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.live.LivePublisher;
import com.churnofages.server.live.LiveSessions;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The live socket at /api/ws, over a real port with a real STOMP client: who may connect, what
 * they may follow, and that updates reach the right player. Skipped without Docker.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "auth.jwt-secret=test-secret-test-secret-test-secret-0123",
        "game.live.allowed-origins=" + LiveSocketTest.ORIGIN})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@Import(LiveSocketTest.Config.class)
class LiveSocketTest {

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

        /** Starts at the real time (sign-in tokens are checked against it) and is moved on by hand. */
        @Bean
        @Primary
        GameApiTest.MutableClock testClock() {
            return new GameApiTest.MutableClock(Instant.now());
        }
    }

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SignInTest.CapturedCodes codes;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CampRepository camps;

    @Autowired
    private JwtDecoder decoder;

    @Autowired
    private LivePublisher publisher;

    @Autowired
    private LiveSessions sessions;

    @Autowired
    private GameApiTest.MutableClock clock;

    private WebSocketStompClient client;
    private final List<StompSession> opened = new ArrayList<>();

    @BeforeEach
    void reset() {
        camps.deleteAll();
        jdbc.sql("DELETE FROM pending_registrations").update();
        jdbc.sql("DELETE FROM users").update();
        codes.byEmail.clear();
        clock.set(Instant.now());
        client = new WebSocketStompClient(new StandardWebSocketClient());
    }

    @AfterEach
    void close() {
        opened.forEach(s -> {
            if (s.isConnected()) {
                s.disconnect();
            }
        });
        client.stop();
    }

    @Test
    void aSignedInPlayerGetsTheirOwnUpdates() throws Exception {
        String arjuna = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        String bhima = signUp("bhima", "bhima@example.com", "mace-of-wind-7");
        BlockingQueue<String> arjunaGot = new LinkedBlockingQueue<>();
        BlockingQueue<String> bhimaGot = new LinkedBlockingQueue<>();
        follow(connect(arjuna, ORIGIN).get(5, TimeUnit.SECONDS), "/user/queue/test", arjunaGot);
        follow(connect(bhima, ORIGIN).get(5, TimeUnit.SECONDS), "/user/queue/test", bhimaGot);

        String update = sendUntilReceived(idOf(arjuna), Map.of("hello", "arjuna"), arjunaGot);

        assertThat(update).contains("\"hello\":\"arjuna\"");
        assertThat(bhimaGot.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void connectingWithoutATokenIsRefused() {
        assertThatThrownBy(() -> connect(null, ORIGIN).get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void aForgedTokenIsRefused() {
        assertThatThrownBy(() -> connect("not.a.token", ORIGIN).get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void anotherSitesPageCantOpenTheSocket() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        assertThatThrownBy(() -> connect(token, "https://evil.example").get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void followingAnythingButYourOwnQueuesClosesTheSocket() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession session = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);

        follow(session, "/topic/seasons/1/meter", new LinkedBlockingQueue<>());

        awaitClosed(session);
    }

    @Test
    void sendingOverTheSocketIsRefused() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession session = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);

        session.send("/app/raids", "{}".getBytes(StandardCharsets.UTF_8));

        awaitClosed(session);
    }

    @Test
    void theSocketClosesWhenTheSignInRunsOut() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession session = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);

        clock.set(decoder.decode(token).getExpiresAt().plusSeconds(1));
        sessions.closeExpired();

        awaitClosed(session);
    }

    @Test
    void aFourthTabClosesTheOldest() throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession first = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);
        clock.advance(Duration.ofSeconds(1));
        StompSession second = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);
        clock.advance(Duration.ofSeconds(1));
        StompSession third = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);
        clock.advance(Duration.ofSeconds(1));
        StompSession fourth = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);

        awaitClosed(first);
        assertThat(List.of(second, third, fourth)).allMatch(StompSession::isConnected);
    }

    private CompletableFuture<StompSession> connect(String token, String origin) {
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

    private static void follow(StompSession session, String destination, BlockingQueue<String> into) {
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

    /** The broker records a subscription a moment after it's sent, so publish until the first one lands. */
    private String sendUntilReceived(String playerId, Object update, BlockingQueue<String> into)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            publisher.toPlayer(playerId, "test", update);
            String got = into.poll(100, TimeUnit.MILLISECONDS);
            if (got != null) {
                return got;
            }
        }
        throw new AssertionError("No update arrived");
    }

    private static void awaitClosed(StompSession session) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (session.isConnected() && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }
        assertThat(session.isConnected()).as("socket closed").isFalse();
    }

    private String idOf(String token) {
        return decoder.decode(token).getSubject();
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
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(verified, "$.accessToken");
    }
}
