package com.churnofages.server.settings;

import java.util.List;

/**
 * The art styles a player may choose, by the ids the web client uses (web/src/game/artStyles.ts).
 * The server only checks that a choice is one of these; which styles are finished enough to show
 * in the picker is the client's business, since that depends on the drawings it ships with. So a
 * style can be listed here before its art exists (comic and thangka are, for now): the client
 * shows it as "coming soon" and draws a saved choice of it in Pattachitra until it is ready.
 */
public final class ArtStyles {

    /** The game's own style, and every new player's. */
    public static final String DEFAULT = "pattachitra";

    public static final List<String> ALL = List.of(
            "pattachitra", "warli", "gond", "mysore", "comic", "thangka");

    private ArtStyles() {
    }

    public static boolean isKnown(String style) {
        return style != null && ALL.contains(style);
    }
}
