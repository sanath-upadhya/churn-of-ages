package com.churnofages.server.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The art styles the server accepts, which must match the ids in web/src/game/artStyles.ts. */
class ArtStylesTest {

    @Test
    void allSixStylesAreKnown() {
        for (String style : new String[] {"pattachitra", "warli", "gond", "mysore", "comic", "thangka"}) {
            assertTrue(ArtStyles.isKnown(style), style);
        }
        assertEquals(6, ArtStyles.ALL.size());
    }

    @Test
    void anythingElseIsNot() {
        assertFalse(ArtStyles.isKnown(null));
        assertFalse(ArtStyles.isKnown(""));
        assertFalse(ArtStyles.isKnown("Comic"));
        assertFalse(ArtStyles.isKnown("cubist"));
    }

    @Test
    void newPlayersStartInPattachitra() {
        assertEquals("pattachitra", ArtStyles.DEFAULT);
        assertTrue(ArtStyles.isKnown(ArtStyles.DEFAULT));
    }
}
