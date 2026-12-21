package com.churnofages.rules.chapter;

import com.churnofages.rules.model.BuildingType;

import java.time.Instant;

/**
 * Something that happened while the poison was out, for the player to read back: the rival made
 * offerings or cleansed a tile, or the poison reached one of the player's fields or timber yards.
 *
 * @param count    offerings made, for {@link Kind#RIVAL_OFFERED}; 1 otherwise
 * @param building the player's building the poison reached, for {@link Kind#REACHED_YOUR_BUILDING}
 */
public record PoisonEvent(Instant at, Kind kind, int count, BuildingType building) {

    public enum Kind { RIVAL_OFFERED, RIVAL_CLEANSED, REACHED_YOUR_BUILDING }

    public static PoisonEvent rivalOffered(Instant at, int count) {
        return new PoisonEvent(at, Kind.RIVAL_OFFERED, count, null);
    }

    public static PoisonEvent rivalCleansed(Instant at) {
        return new PoisonEvent(at, Kind.RIVAL_CLEANSED, 1, null);
    }

    public static PoisonEvent reached(Instant at, BuildingType building) {
        return new PoisonEvent(at, Kind.REACHED_YOUR_BUILDING, 1, building);
    }
}
