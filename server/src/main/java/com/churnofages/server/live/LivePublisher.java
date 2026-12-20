package com.churnofages.server.live;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * The one place that turns game updates into socket messages, so the game code never deals with
 * sockets. Each player has their own streams, followed in the browser as
 * {@code /user/queue/<stream>}; a player with no socket open simply gets nothing.
 */
@Component
public class LivePublisher {

    private final SimpMessagingTemplate template;

    public LivePublisher(SimpMessagingTemplate template) {
        this.template = template;
    }

    /** Sends {@code update} (as JSON) to every socket the player has open, on their {@code stream} queue. */
    public void toPlayer(String playerId, String stream, Object update) {
        template.convertAndSendToUser(playerId, "/queue/" + stream, update);
    }
}
