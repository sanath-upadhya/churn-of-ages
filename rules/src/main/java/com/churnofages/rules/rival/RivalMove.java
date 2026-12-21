package com.churnofages.rules.rival;

import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.UnitType;

import java.time.Instant;

/**
 * Something the rival did on one of its turns, for the panel that shows the rival's progress.
 * Fields that don't apply to the kind of move are null.
 *
 * @param level   for BUILD and UPGRADE, the level the building is going to
 * @param count   for TRAIN, how many units joined the queue; for WALLS and RAISE_WALLS, how many
 *                walls; for REARRANGE, how many buildings moved
 * @param workers for ROPE_SHIFT, how many workers went to the rope post
 */
public record RivalMove(Instant at, Kind kind, BuildingType building, Integer level, UnitType unit,
                        Integer count, Integer workers) {

    public enum Kind {
        BUILD,
        UPGRADE,
        TRAIN,
        ROPE_SHIFT,
        /** Moved buildings once to make room for its ring of walls. */
        REARRANGE,
        /** Laid a run of walls in its ring. */
        WALLS,
        /** Raised its ring's walls together. */
        RAISE_WALLS
    }

    static RivalMove build(Instant at, BuildingType type) {
        return new RivalMove(at, Kind.BUILD, type, 1, null, null, null);
    }

    static RivalMove upgrade(Instant at, BuildingType type, int toLevel) {
        return new RivalMove(at, Kind.UPGRADE, type, toLevel, null, null, null);
    }

    static RivalMove train(Instant at, UnitType unit, int count) {
        return new RivalMove(at, Kind.TRAIN, null, null, unit, count, null);
    }

    static RivalMove rearrange(Instant at, int moved) {
        return new RivalMove(at, Kind.REARRANGE, null, null, null, moved, null);
    }

    static RivalMove walls(Instant at, int count) {
        return new RivalMove(at, Kind.WALLS, BuildingType.WALL, 1, null, count, null);
    }

    static RivalMove raiseWalls(Instant at, int count, int toLevel) {
        return new RivalMove(at, Kind.RAISE_WALLS, BuildingType.WALL, toLevel, null, count, null);
    }

    static RivalMove rope(Instant at, int workers) {
        return new RivalMove(at, Kind.ROPE_SHIFT, null, null, null, null, workers);
    }
}
