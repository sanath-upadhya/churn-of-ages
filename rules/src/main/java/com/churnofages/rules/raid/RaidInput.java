package com.churnofages.rules.raid;

import com.churnofages.rules.model.UnitType;

/**
 * Something the raider does during a live raid. {@code tick} is the battle step it happens at;
 * the server sets it from its own clock, never the browser. A raid's seed and its inputs, in
 * order, are enough to play the whole battle again exactly.
 */
public sealed interface RaidInput {

    long tick();

    /** Puts a few troops down at a point in the drop zone. */
    record DropTroops(long tick, UnitType unit, int count, double x, double y) implements RaidInput {
    }

    /** Puts the champion down at a point in the drop zone. Once per raid. */
    record DropChampion(long tick, double x, double y) implements RaidInput {
    }

    /** Fires the champion's astra at a point on the map. Once per raid, while the champion stands. */
    record FireAstra(long tick, double x, double y) implements RaidInput {
    }

    /** Ends the raid now. Troops not yet dropped come home unhurt. */
    record Retreat(long tick) implements RaidInput {
    }
}
