package com.churnofages.server.live;

import com.churnofages.server.logging.LogEvent;
import com.sanathupadhya.auth.AccountJwtConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.regex.Pattern;

/**
 * Checks every frame a browser sends on the live socket.
 * <ul>
 *   <li>CONNECT must carry {@code Authorization: Bearer <token>}, checked exactly as the REST API
 *       checks it (same decoder, same account converter). The account id becomes the session's user.</li>
 *   <li>SUBSCRIBE is allowed only to the player's own queues, {@code /user/queue/<name>}.</li>
 *   <li>SEND is refused: commands go over REST.</li>
 *   <li>Anything from a session that isn't signed in, or whose token has run out, is refused.</li>
 * </ul>
 * A refusal answers with a STOMP ERROR frame, after which the server closes the socket. Refusals are
 * logged here at INFO, and Spring's own ERROR line for them is turned off in application.yml: any
 * browser can cause one, so it mustn't look like a server fault.
 */
@Component
public class StompSignIn implements ChannelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(StompSignIn.class);
    private static final Pattern OWN_QUEUE = Pattern.compile("/user/queue/[a-z][a-z-]*");

    private final JwtDecoder decoder;
    private final AccountJwtConverter accounts;
    private final LiveSessions sessions;

    public StompSignIn(JwtDecoder decoder, AccountJwtConverter accounts, LiveSessions sessions) {
        this.decoder = decoder;
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor stomp = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (stomp == null || stomp.getCommand() == null) {
            return message; // heartbeats
        }
        StompCommand command = stomp.getCommand();
        switch (command) {
            case CONNECT, STOMP -> signIn(stomp);
            case DISCONNECT -> {
                return message;
            }
            default -> {
                requireSignedIn(stomp);
                if (command == StompCommand.SUBSCRIBE) {
                    String destination = stomp.getDestination();
                    if (destination == null || !OWN_QUEUE.matcher(destination).matches()) {
                        throw refused("not_own_queue", "Only your own queues can be followed");
                    }
                } else if (command == StompCommand.SEND) {
                    throw refused("send_not_allowed", "Send commands over the REST API");
                }
            }
        }
        return message;
    }

    private void signIn(StompHeaderAccessor stomp) {
        String header = stomp.getFirstNativeHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw refused("no_token", "Sign in first");
        }
        Authentication user;
        Instant expiresAt;
        try {
            Jwt jwt = decoder.decode(header.substring(7).trim());
            user = accounts.convert(jwt);
            expiresAt = jwt.getExpiresAt();
        } catch (JwtException | AuthenticationException e) {
            throw refused("token_refused", "Your sign-in was refused");
        } catch (RuntimeException e) {
            // Not the token's fault: most likely the accounts database didn't answer.
            LogEvent.SOCKET_ERROR.on(log).setCause(e).log("Couldn't check a live socket's sign-in");
            throw new MessageDeliveryException("Your sign-in was refused");
        }
        if (user == null || expiresAt == null) {
            throw refused("token_refused", "Your sign-in was refused");
        }
        stomp.setUser(user);
        sessions.signedIn(stomp.getSessionId(), user.getName(), expiresAt);
    }

    private void requireSignedIn(StompHeaderAccessor stomp) {
        if (stomp.getUser() == null || !sessions.isCurrent(stomp.getSessionId())) {
            throw refused("not_signed_in", "Sign in first");
        }
    }

    private static MessageDeliveryException refused(String reason, String message) {
        LogEvent.SOCKET_REFUSED.on(log).addKeyValue("reason", reason).log("Refused a live socket frame: {}", reason);
        return new MessageDeliveryException(message);
    }
}
