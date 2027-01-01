package com.churnofages.server.live;

import com.churnofages.server.logging.LogContext;
import com.churnofages.server.logging.LogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.handler.WebSocketHandlerDecoratorFactory;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The open live sockets and who signed in on each. It closes a socket when its sign-in token runs
 * out (the browser reconnects with a fresh token, or signs out), and keeps each player to a few
 * tabs, closing the oldest past that.
 */
@Component
public class LiveSessions implements WebSocketHandlerDecoratorFactory {

    /** Most tabs one player can have connected at once. */
    static final int MAX_SESSIONS_PER_PLAYER = 3;

    /** Close code the browser reads as "sign in again", from the range set aside for applications. */
    public static final CloseStatus SIGN_IN_EXPIRED = new CloseStatus(4401, "Sign-in expired");

    /** Close code for a tab closed because the player opened too many others. */
    public static final CloseStatus TOO_MANY_TABS = new CloseStatus(4409, "Too many open tabs");

    private static final Logger log = LoggerFactory.getLogger(LiveSessions.class);

    private record SignedIn(String playerId, Instant expiresAt, Instant since) {
    }

    private final Clock clock;
    private final Map<String, WebSocketSession> open = new ConcurrentHashMap<>();
    private final Map<String, SignedIn> signedIn = new ConcurrentHashMap<>();

    public LiveSessions(Clock clock) {
        this.clock = clock;
    }

    @Override
    public WebSocketHandler decorate(WebSocketHandler handler) {
        return new WebSocketHandlerDecorator(handler) {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                open.put(session.getId(), session);
                super.afterConnectionEstablished(session);
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
                open.remove(session.getId());
                SignedIn who = signedIn.remove(session.getId());
                if (who != null) {
                    logClosed(who, status);
                }
                super.afterConnectionClosed(session, status);
            }
        };
    }

    /** Records a CONNECT that passed sign-in, and closes the player's oldest tab if they now have too many. */
    void signedIn(String sessionId, String playerId, Instant expiresAt) {
        signedIn.put(sessionId, new SignedIn(playerId, expiresAt, clock.instant()));
        List<String> theirs = signedIn.entrySet().stream()
                .filter(e -> e.getValue().playerId().equals(playerId))
                .sorted(Comparator.comparing((Map.Entry<String, SignedIn> e) -> e.getValue().since())
                        .thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getKey)
                .toList();
        try (var ignored = LogContext.player(playerId)) {
            LogEvent.SOCKET_OPENED.on(log).addKeyValue("tabs", theirs.size()).log("A live socket signed in");
        }
        for (int i = 0; i < theirs.size() - MAX_SESSIONS_PER_PLAYER; i++) {
            close(theirs.get(i), TOO_MANY_TABS);
        }
    }

    /** True while the session is signed in with a token that hasn't run out. */
    boolean isCurrent(String sessionId) {
        SignedIn who = sessionId == null ? null : signedIn.get(sessionId);
        return who != null && clock.instant().isBefore(who.expiresAt());
    }

    /** How many players have at least one live socket. */
    public long connectedPlayers() {
        return signedIn.values().stream().map(SignedIn::playerId).distinct().count();
    }

    /** Closes every socket whose sign-in has run out. */
    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void closeExpired() {
        Instant now = clock.instant();
        signedIn.forEach((sessionId, who) -> {
            if (!now.isBefore(who.expiresAt())) {
                close(sessionId, SIGN_IN_EXPIRED);
            }
        });
    }

    private void logClosed(SignedIn who, CloseStatus status) {
        try (var ignored = LogContext.player(who.playerId())) {
            LogEvent.SOCKET_CLOSED.on(log)
                    .addKeyValue("code", status.getCode())
                    .addKeyValue("open_seconds", Duration.between(who.since(), clock.instant()).toSeconds())
                    .log("A live socket closed");
        }
    }

    private void close(String sessionId, CloseStatus status) {
        SignedIn who = signedIn.remove(sessionId);
        if (who != null) {
            logClosed(who, status);
        }
        WebSocketSession session = open.get(sessionId);
        if (session == null) {
            return;
        }
        try {
            session.close(status);
        } catch (IOException e) {
            log.debug("Live socket {} was already gone: {}", sessionId, e.getMessage());
        }
    }
}
