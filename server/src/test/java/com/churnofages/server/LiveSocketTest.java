package com.churnofages.server;

import com.churnofages.server.camp.CampRepository;
import com.churnofages.server.live.LivePublisher;
import com.churnofages.server.live.LiveSessions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.messaging.simp.stomp.StompSession;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The live socket at /api/ws, over a real port with a real STOMP client: who may connect, what
 * they may follow, and that updates reach the right player. Skipped without Docker.
 */
class LiveSocketTest extends LiveSocketTestSupport {

    @Autowired
    private CampRepository camps;

    @Autowired
    private LivePublisher publisher;

    @Autowired
    private LiveSessions sessions;

    @BeforeEach
    void reset() {
        camps.deleteAll();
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
    @ExtendWith(OutputCaptureExtension.class)
    void sendingOverTheSocketIsRefused(CapturedOutput output) throws Exception {
        String token = signUp("arjuna", "arjuna@example.com", "gandiva-bow-42");
        StompSession session = connect(token, ORIGIN).get(5, TimeUnit.SECONDS);

        session.send("/app/raids", "{}".getBytes(StandardCharsets.UTF_8));

        awaitClosed(session);
        // Any browser can do this, so it's logged as a refusal and never as a server error.
        assertThat(output).contains("send_not_allowed").doesNotContain("ERROR");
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

}
