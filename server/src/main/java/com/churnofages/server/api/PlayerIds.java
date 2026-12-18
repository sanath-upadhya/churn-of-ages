package com.churnofages.server.api;

import java.util.regex.Pattern;

/**
 * Until sign-in is reused from the poker app's users module, the browser makes up a
 * random player id, keeps it in local storage and sends it in the X-Player-Id header.
 */
final class PlayerIds {

    static final String HEADER = "X-Player-Id";
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    private PlayerIds() {
    }

    static String require(String playerId) {
        if (playerId == null || !VALID.matcher(playerId).matches()) {
            throw new BadRequest("Send an " + HEADER + " header of 8 to 64 letters, digits or dashes");
        }
        return playerId;
    }
}
