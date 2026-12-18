package com.churnofages.rules.rival;

import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.UnitType;

import java.time.Instant;

/**
 * Something the rival did on one of its turns, for the panel that shows the rival's progress.
 * Fields that don't apply to the kind of move are null.
 *
 * @param level   for BUILD and UPGRADE, the level the building is going to
 * @param count   for TRAIN, how many units joined the queue
 * @param workers for ROPE_SHIFT, how many workers went to the rope post
 */
public record RivalMove(Instant at, Kind kind, BuildingType building, Integer level, UnitType unit,
                        Integer count, Integer workers) {

    public enum Kind {
        BUILD,
        UPGRADE,
        TRAIN,
        ROPE_SHIFT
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

    static RivalMove rope(Instant at, int workers) {
        return new RivalMove(at, Kind.ROPE_SHIFT, null, null, null, null, workers);
    }
}
