package com.churnofages.server.api;

import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnEvent;
import com.churnofages.rules.churn.ChurnEvent.MeterStopped;
import com.churnofages.rules.churn.ChurnEvent.ShiftEnded;
import com.churnofages.rules.churn.ChurnEvent.ShiftStarted;
import com.churnofages.rules.churn.ChurnEvent.TreasureRose;
import com.churnofages.rules.churn.ChurnResult;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.churn.RisenTreasure;
import com.churnofages.rules.churn.Shift;
import com.churnofages.rules.churn.SidePull;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;

import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The JSON shapes for the rope post and the churn meter. */
public final class ChurnViews {

    private ChurnViews() {
    }

    /** GET /api/churn and every churn command: the meter and the camp at the same moment. */
    public record ChurnStateView(Instant serverTime, ChurnView churn, Views.StateView state) {
    }

    /**
     * The meter, in points (100 points = 1%). {@code playerSide} is the side the player pulls
     * for; the other side is the computer-run rival.
     */
    public record ChurnView(
            Faction playerSide,
            double progress,
            double limit,
            long meterFull,
            Instant asOf,
            Map<Faction, SideView> sides,
            List<TreasureView> treasures,
            RopePostView ropePost,
            List<ChurnEventView> events) {

        static ChurnView of(ChurnResult result, Camp camp, ChurnRules rules, Instant now) {
            var churn = result.churn();
            Map<Faction, SideView> sides = new EnumMap<>(Faction.class);
            for (Faction faction : Faction.values()) {
                sides.put(faction, SideView.of(churn.side(faction), now));
            }
            List<TreasureView> treasures = Arrays.stream(Treasure.values())
                    .map(t -> TreasureView.of(t, churn.risen().stream().filter(r -> r.treasure() == t).findFirst()))
                    .toList();
            return new ChurnView(camp.faction(), churn.progress(), churn.limit(), ChurnCatalog.METER_FULL,
                    churn.asOf(), sides, treasures, RopePostView.of(camp, rules),
                    result.events().stream().map(ChurnEventView::of).toList());
        }
    }

    /** {@code workers} and the shift times are null when nobody is at the rope post. */
    public record SideView(Integer workers, double pullPerHour, Instant shiftStartedAt, Instant shiftEndsAt,
                           double pullSinceLastTreasure, double totalPull) {
        static SideView of(SidePull side, Instant now) {
            Shift shift = side.shift();
            double perHour = shift != null && shift.isPullingAt(now) ? shift.pullPerHour() : 0;
            return new SideView(shift == null ? null : shift.workers(), perHour,
                    shift == null ? null : shift.startedAt(), shift == null ? null : shift.endsAt(),
                    side.pullSinceLastTreasure(), side.totalPull());
        }
    }

    /** {@code roseAt}, the pulls and {@code firstRaid} are null until it rises. */
    public record TreasureView(Treasure key, String name, long points, boolean event, Instant roseAt,
                               Double devaPull, Double asuraPull, Faction firstRaid) {
        static TreasureView of(Treasure treasure, Optional<RisenTreasure> risen) {
            return new TreasureView(treasure, treasure.displayName(), treasure.points(), treasure.isEvent(),
                    risen.map(RisenTreasure::roseAt).orElse(null),
                    risen.map(RisenTreasure::devaPull).orElse(null),
                    risen.map(RisenTreasure::asuraPull).orElse(null),
                    risen.map(RisenTreasure::firstRaid).orElse(null));
        }
    }

    /**
     * The player's rope post. {@code level} is 0 when it isn't built yet (or its first
     * build hasn't finished); {@code built} says whether there is one on the map at all.
     */
    public record RopePostView(boolean built, int level, int workerSlots, long grainPerWorker,
                               double pullPerWorkerPerHour, long shiftSeconds) {
        static RopePostView of(Camp camp, ChurnRules rules) {
            ChurnCatalog catalog = rules.catalog();
            int level = camp.buildings().stream()
                    .filter(b -> b.type() == BuildingType.ROPE_POST)
                    .mapToInt(Building::level)
                    .max().orElse(0);
            return new RopePostView(camp.count(BuildingType.ROPE_POST) > 0, level, rules.workerSlots(camp),
                    catalog.grainPerWorker(), catalog.pullPerWorkerPerHour(camp.faction()),
                    catalog.shiftLength().toSeconds());
        }
    }

    /** One line for the log. Fields that don't apply to the event's type are null. */
    public record ChurnEventView(String type, Instant at, Faction side, Integer workers, Instant endsAt,
                                 Boolean recalled, Treasure treasure, Faction firstRaid, Double progress) {
        static ChurnEventView of(ChurnEvent event) {
            return switch (event) {
                case ShiftStarted e -> new ChurnEventView("SHIFT_STARTED", e.at(), e.side(), e.workers(), e.endsAt(),
                        null, null, null, null);
                case ShiftEnded e -> new ChurnEventView("SHIFT_ENDED", e.at(), e.side(), e.workers(), null,
                        e.recalled(), null, null, null);
                case TreasureRose e -> new ChurnEventView("TREASURE_ROSE", e.at(), null, null, null, null,
                        e.risen().treasure(), e.risen().firstRaid(), null);
                case MeterStopped e -> new ChurnEventView("METER_STOPPED", e.at(), null, null, null, null,
                        null, null, e.progress());
            };
        }
    }
}
