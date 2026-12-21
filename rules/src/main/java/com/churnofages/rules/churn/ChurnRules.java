package com.churnofages.rules.churn;

import com.churnofages.rules.churn.ChurnCommand.RecallWorkers;
import com.churnofages.rules.churn.ChurnCommand.StartShift;
import com.churnofages.rules.churn.ChurnEvent.MeterStopped;
import com.churnofages.rules.churn.ChurnEvent.ShiftEnded;
import com.churnofages.rules.churn.ChurnEvent.ShiftStarted;
import com.churnofages.rules.churn.ChurnEvent.TreasureRose;
import com.churnofages.rules.churn.ChurnViolation.Reason;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The rules for the rope post and the shared churn meter: a function of (churn, camp,
 * command, now) like the camp rules. Both sides go through here. The player's commands
 * come from the API; the asura rival's will come from the rival director, with its own
 * camp, through the same {@link #apply} call.
 */
public final class ChurnRules {

    private static final double MILLIS_PER_HOUR = Duration.ofHours(1).toMillis();
    private static final double EPSILON = 1e-9;

    private final ChurnCatalog catalog;

    public ChurnRules(ChurnCatalog catalog) {
        this.catalog = catalog;
    }

    public ChurnCatalog catalog() {
        return catalog;
    }

    /** A fresh meter at 0, stopping at the chapter's limit. */
    public Churn newChurn(Instant now) {
        return new Churn(0, catalog.chapterLimit(), now, Map.of(), List.of());
    }

    /** Worker slots at the camp's rope post: 0 until the post's first build finishes. */
    public int workerSlots(Camp camp) {
        return catalog.workerSlots(ropePostLevel(camp));
    }

    /** The next treasure still to rise, if any is left on the meter. */
    public Optional<Treasure> nextTreasure(Churn churn) {
        for (Treasure treasure : Treasure.values()) {
            if (!churn.hasRisen(treasure)) {
                return Optional.of(treasure);
            }
        }
        return Optional.empty();
    }

    /**
     * Brings the meter up to {@code now}. Everything due is applied in the order it fell due:
     * shifts that ended, treasures that rose, and the meter reaching its limit.
     */
    public ChurnResult settle(Churn churn, Instant now) {
        List<ChurnEvent> events = new ArrayList<>();
        Churn current = churn;
        Instant t = churn.asOf();
        boolean stopped = churn.atLimit();
        while (true) {
            current = riseDue(current, t, events);
            if (!stopped && current.atLimit()) {
                events.add(new MeterStopped(t, current.progress()));
                stopped = true;
            }
            current = endShiftsDue(current, t, events);
            if (!t.isBefore(now)) {
                break;
            }
            Instant next = nextBreak(current, t, now);
            current = pull(current, t, next);
            t = next;
        }
        Instant asOf = now.isAfter(churn.asOf()) ? now : churn.asOf();
        Churn settled = new Churn(current.progress(), current.limit(), asOf, current.sides(), current.risen());
        return new ChurnResult(settled, null, events);
    }

    /**
     * Settles the meter to {@code now}, then applies the command. {@code camp} is the camp of
     * the side giving the command, already settled to {@code now}.
     *
     * @throws ChurnViolation if the rules refuse the command
     */
    public ChurnResult apply(Churn churn, Camp camp, ChurnCommand command, Instant now) {
        if (camp.faction() != command.side()) {
            throw new ChurnViolation(Reason.WRONG_SIDE, "That camp can't pull for the " + side(command.side()));
        }
        ChurnResult settled = settle(churn, now);
        List<ChurnEvent> events = new ArrayList<>(settled.events());
        return switch (command) {
            case StartShift start -> start(settled.churn(), camp, start, now, events);
            case RecallWorkers recall -> recall(settled.churn(), camp, recall, now, events);
        };
    }

    private ChurnResult start(Churn churn, Camp camp, StartShift command, Instant now, List<ChurnEvent> events) {
        SidePull side = churn.side(command.side());
        if (side.shift() != null) {
            throw new ChurnViolation(Reason.SHIFT_RUNNING,
                    "Your workers are already at the rope post. Wait for the shift to end, or call them home.");
        }
        if (churn.atLimit()) {
            throw new ChurnViolation(Reason.METER_AT_LIMIT,
                    "The churn meter has stopped for this chapter. Pulling more won't move it.");
        }
        int level = ropePostLevel(camp);
        if (level < 1) {
            boolean building = camp.count(BuildingType.ROPE_POST) > 0;
            throw new ChurnViolation(Reason.NO_ROPE_POST, building
                    ? "Your rope post is still being built."
                    : "Build a rope post first.");
        }
        int slots = catalog.workerSlots(level);
        if (command.workers() < 1 || command.workers() > slots) {
            throw new ChurnViolation(Reason.BAD_WORKER_COUNT,
                    "Your level " + level + " rope post holds 1 to " + slots + " workers.");
        }
        long cost = command.workers() * catalog.grainPerWorker();
        ResourceStock grain = camp.stock(Resource.GRAIN);
        // Compare whole units, as the player sees them, like the camp rules do.
        if (Math.floor(grain.amount()) < cost) {
            throw new ChurnViolation(Reason.NOT_ENOUGH_GRAIN,
                    "Not enough grain: " + command.workers() + " workers eat " + cost + " for a shift.");
        }
        Map<Resource, ResourceStock> resources = new EnumMap<>(camp.resources());
        resources.put(Resource.GRAIN, new ResourceStock(grain.amount() - cost, grain.ratePerHour(), grain.asOf()));
        Camp paid = camp.withResources(resources);

        double pullPerHour = command.workers() * pullPerWorker(camp);
        Instant endsAt = now.plus(catalog.shiftLength());
        Shift shift = new Shift(command.workers(), pullPerHour, now, endsAt);
        events.add(new ShiftStarted(now, command.side(), command.workers(), endsAt));
        return new ChurnResult(churn.withSide(command.side(), side.withShift(shift)), paid, events);
    }

    /**
     * How much one of this camp's workers pulls an hour: its side's rate, raised by Neelakantha's
     * blessing if the camp holds it.
     */
    public double pullPerWorker(Camp camp) {
        int bonus = camp.treasures().stream().mapToInt(Treasure::pullBonusPercent).sum();
        return catalog.pullPerWorkerPerHour(camp.faction()) * (100 + bonus) / 100.0;
    }

    private ChurnResult recall(Churn churn, Camp camp, RecallWorkers command, Instant now, List<ChurnEvent> events) {
        SidePull side = churn.side(command.side());
        if (side.shift() == null) {
            throw new ChurnViolation(Reason.NO_SHIFT, "No workers are at the rope post.");
        }
        events.add(new ShiftEnded(now, command.side(), side.shift().workers(), true));
        return new ChurnResult(churn.withSide(command.side(), side.withShift(null)), camp, events);
    }

    /** The next moment something changes: a shift ends, a treasure rises, the meter stops, or now. */
    private Instant nextBreak(Churn churn, Instant t, Instant now) {
        Instant next = now;
        for (SidePull side : churn.sides().values()) {
            if (side.shift() != null && side.shift().endsAt().isBefore(next)) {
                next = side.shift().endsAt();
            }
        }
        double perHour = churn.pullPerHourAt(t);
        if (perHour > 0 && !churn.atLimit()) {
            double target = churn.limit();
            Optional<Treasure> treasure = nextTreasure(churn);
            if (treasure.isPresent()) {
                target = Math.min(target, treasure.get().points());
            }
            long millis = (long) Math.ceil((target - churn.progress()) / perHour * MILLIS_PER_HOUR);
            Instant reached = t.plusMillis(Math.max(1, millis));
            if (reached.isBefore(next)) {
                next = reached;
            }
        }
        return next;
    }

    /** Adds every pulling shift's pull between {@code from} and {@code to}, stopping at the limit. */
    private static Churn pull(Churn churn, Instant from, Instant to) {
        double room = churn.limit() - churn.progress();
        if (room <= 0) {
            return churn;
        }
        double hours = Duration.between(from, to).toMillis() / MILLIS_PER_HOUR;
        Map<Faction, Double> added = new EnumMap<>(Faction.class);
        double total = 0;
        for (Faction faction : Faction.values()) {
            Shift shift = churn.side(faction).shift();
            double points = shift != null && shift.isPullingAt(from) ? shift.pullPerHour() * hours : 0;
            added.put(faction, points);
            total += points;
        }
        if (total <= 0) {
            return churn;
        }
        // When the meter reaches its limit partway, each side is credited only its share of what fit.
        double scale = total > room ? room / total : 1;
        Churn result = churn;
        for (Faction faction : Faction.values()) {
            result = result.withSide(faction, result.side(faction).plusPull(added.get(faction) * scale));
        }
        double progress = Math.min(churn.limit(), churn.progress() + total * scale);
        return new Churn(progress, result.limit(), result.asOf(), result.sides(), result.risen());
    }

    private Churn riseDue(Churn churn, Instant at, List<ChurnEvent> events) {
        Churn current = churn;
        for (Treasure treasure : Treasure.values()) {
            if (current.hasRisen(treasure) || treasure.points() > current.progress() + EPSILON) {
                continue;
            }
            double deva = current.side(Faction.DEVA).pullSinceLastTreasure();
            double asura = current.side(Faction.ASURA).pullSinceLastTreasure();
            Faction first = deva > asura ? Faction.DEVA : asura > deva ? Faction.ASURA : null;
            RisenTreasure risen = new RisenTreasure(treasure, at, deva, asura, first);
            List<RisenTreasure> all = new ArrayList<>(current.risen());
            all.add(risen);
            Churn reset = current
                    .withSide(Faction.DEVA, current.side(Faction.DEVA).resetSinceTreasure())
                    .withSide(Faction.ASURA, current.side(Faction.ASURA).resetSinceTreasure());
            current = new Churn(reset.progress(), reset.limit(), reset.asOf(), reset.sides(), all);
            events.add(new TreasureRose(at, risen));
        }
        return current;
    }

    private static Churn endShiftsDue(Churn churn, Instant at, List<ChurnEvent> events) {
        Churn current = churn;
        for (Faction faction : Faction.values()) {
            Shift shift = current.side(faction).shift();
            if (shift != null && !shift.endsAt().isAfter(at)) {
                events.add(new ShiftEnded(shift.endsAt(), faction, shift.workers(), false));
                current = current.withSide(faction, current.side(faction).withShift(null));
            }
        }
        return current;
    }

    private static int ropePostLevel(Camp camp) {
        int level = 0;
        for (Building building : camp.buildings()) {
            if (building.type() == BuildingType.ROPE_POST) {
                level = Math.max(level, building.level());
            }
        }
        return level;
    }

    private static String side(Faction faction) {
        return faction == Faction.DEVA ? "devas" : "asuras";
    }
}
