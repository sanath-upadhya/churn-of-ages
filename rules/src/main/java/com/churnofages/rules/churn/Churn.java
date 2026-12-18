package com.churnofages.rules.churn;

import com.churnofages.rules.model.Faction;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The shared churn meter for one campaign. Immutable: every rule returns a new churn.
 * Nothing ticks: the meter stores where it was at {@code asOf} and the shifts pulling it,
 * and {@link ChurnRules#settle} works out where it is at any later moment.
 *
 * @param progress meter points, from 0 to {@link ChurnCatalog#METER_FULL} (100 points = 1%)
 * @param limit    the meter stops here until the chapter moves on; in the first playable
 *                 version that is Kamadhenu's point
 * @param sides    the devas' and the asuras' pull. The asura side is the computer-run rival
 *                 in single player; its shifts come from the rival director.
 */
public record Churn(double progress, double limit, Instant asOf, Map<Faction, SidePull> sides,
                    List<RisenTreasure> risen) {

    public Churn {
        Map<Faction, SidePull> all = new EnumMap<>(Faction.class);
        for (Faction faction : Faction.values()) {
            all.put(faction, sides.getOrDefault(faction, SidePull.NONE));
        }
        sides = Map.copyOf(all);
        risen = List.copyOf(risen);
    }

    public SidePull side(Faction faction) {
        return sides.get(faction);
    }

    public boolean atLimit() {
        return progress >= limit;
    }

    public boolean hasRisen(Treasure treasure) {
        return risen.stream().anyMatch(r -> r.treasure() == treasure);
    }

    public Optional<RisenTreasure> latestRisen() {
        return risen.isEmpty() ? Optional.empty() : Optional.of(risen.getLast());
    }

    /** Meter points per hour that every shift pulling at {@code at} adds together. */
    public double pullPerHourAt(Instant at) {
        double total = 0;
        for (SidePull side : sides.values()) {
            if (side.shift() != null && side.shift().isPullingAt(at)) {
                total += side.shift().pullPerHour();
            }
        }
        return total;
    }

    public Churn withSide(Faction faction, SidePull side) {
        Map<Faction, SidePull> updated = new EnumMap<>(sides);
        updated.put(faction, side);
        return new Churn(progress, limit, asOf, updated, risen);
    }

    public Churn withLimit(double newLimit) {
        return new Churn(progress, newLimit, asOf, sides, risen);
    }
}
