package com.churnofages.server.settings;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * A player's own choices about how the game looks, as stored in the {@code player_settings}
 * collection, one document per player. Kept apart from the camp, since none of it is part of
 * the game's state.
 */
@Document("player_settings")
public class PlayerSettingsDocument {

    /** The player's account id, the subject of their sign-in token. */
    @Id
    private String ownerId;

    /** Which art style the game draws in, by id (see {@link ArtStyles}). */
    private String artStyle;

    private Instant updatedAt;

    public PlayerSettingsDocument() {
    }

    public PlayerSettingsDocument(String ownerId, String artStyle, Instant updatedAt) {
        this.ownerId = ownerId;
        this.artStyle = artStyle;
        this.updatedAt = updatedAt;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getArtStyle() {
        return artStyle;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
