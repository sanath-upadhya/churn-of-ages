package com.churnofages.server.live;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

import java.util.List;

/**
 * The live socket: one STOMP-over-WebSocket connection per browser tab at {@code /api/ws}, on
 * Spring's in-memory broker. The server pushes what it has already decided to each player's own
 * queues ({@code /user/queue/raid} and so on, through {@link LivePublisher}); commands still go
 * over REST.
 *
 * <p>The handshake itself needs no sign-in, because browsers can't put a header on it and a
 * token in the address would end up in logs. The STOMP CONNECT frame carries the token instead,
 * and {@link StompSignIn} checks it before anything else is allowed.
 */
@Configuration
@EnableWebSocketMessageBroker
public class LiveConfig implements WebSocketMessageBrokerConfigurer {

    /** Heartbeats both ways, in ms: dead connections drop, and proxies keep the line open. */
    static final long HEARTBEAT_MS = 10_000;

    private final List<String> allowedOrigins;
    private final StompSignIn signIn;
    private final LiveSessions sessions;
    private final TaskScheduler heartbeats;

    public LiveConfig(@Value("${game.live.allowed-origins}") List<String> allowedOrigins,
                      StompSignIn signIn,
                      LiveSessions sessions,
                      @Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler heartbeats) {
        this.allowedOrigins = allowedOrigins;
        this.signIn = signIn;
        this.sessions = sessions;
        this.heartbeats = heartbeats;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Only pages served from the game's own address may open a socket (no cross-site use).
        registry.addEndpoint("/api/ws").setAllowedOrigins(allowedOrigins.toArray(String[]::new));
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue", "/topic")
                .setHeartbeatValue(new long[]{HEARTBEAT_MS, HEARTBEAT_MS})
                .setTaskScheduler(heartbeats);
        // Nothing listens here yet: StompSignIn refuses every SEND for now.
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(signIn);
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        // Limits so one misbehaving client can't grow the server's memory (768 MB cap in production).
        registration.setMessageSizeLimit(64 * 1024)
                .setSendBufferSizeLimit(256 * 1024)
                .setSendTimeLimit(10_000)
                .addDecoratorFactory(sessions);
    }
}
