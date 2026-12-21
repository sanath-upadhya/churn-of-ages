package com.churnofages.rules;

import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BarracksLevelSpec;
import com.churnofages.rules.catalog.SiegeLevelSpec;
import com.churnofages.rules.catalog.StableLevelSpec;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.catalog.UnitSpec;
import com.churnofages.rules.command.CancelTraining;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.event.TrainingCancelled;
import com.churnofages.rules.event.TrainingStarted;
import com.churnofages.rules.event.UnitsTrained;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.TrainingBatch;
import com.churnofages.rules.model.UnitType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Barracks and stable training. The barracks and the stable each train their own batches one
 * after another, side by side, and the units in a batch join the army one at a time. Like build timers, nothing ticks: each batch stores
 * when it starts and finishes, and settling the camp delivers every unit that finished by then.
 *
 * <p>Every finished barracks adds army space and queue slots; the highest finished barracks
 * level decides which units can be trained. Training carries on while a barracks is being
 * upgraded, and the new space counts once the upgrade finishes.
 */
final class Training {

    private final UnitCatalog units;

    Training(UnitCatalog units) {
        this.units = units;
    }

    TrainingStatus status(Camp camp) {
        int level = 0;
        int space = 0;
        int slots = 0;
        int stableLevel = 0;
        int siegeLevel = 0;
        for (Building building : camp.buildings()) {
            if (building.type() == BuildingType.BARRACKS && building.level() > 0) {
                BarracksLevelSpec spec = units.barracksLevel(building.level());
                level = Math.max(level, building.level());
                space += spec.armySpace();
                slots += spec.queueSlots();
            } else if (building.type() == BuildingType.STABLE && building.level() > 0) {
                stableLevel = Math.max(stableLevel, building.level());
            } else if (building.type() == BuildingType.SIEGE_WORKSHOP && building.level() > 0) {
                siegeLevel = Math.max(siegeLevel, building.level());
            }
        }
        StableLevelSpec stable = units.stableLevel(stableLevel);
        SiegeLevelSpec siege = units.siegeLevel(siegeLevel);
        Army army = camp.army();
        int used = 0;
        int riders = 0;
        int siegeUnits = 0;
        for (UnitType type : UnitType.values()) {
            used += army.count(type) * units.spec(type).housing();
            if (trainedAt(type) == BuildingType.STABLE) {
                riders += army.count(type);
            } else if (trainedAt(type) == BuildingType.SIEGE_WORKSHOP) {
                siegeUnits += army.count(type);
            }
        }
        int barracksBatches = 0;
        int stableBatches = 0;
        int siegeBatches = 0;
        for (TrainingBatch batch : army.queue()) {
            used += batch.remaining() * units.spec(batch.type()).housing();
            if (trainedAt(batch.type()) == BuildingType.STABLE) {
                riders += batch.remaining();
                stableBatches++;
            } else if (trainedAt(batch.type()) == BuildingType.SIEGE_WORKSHOP) {
                siegeUnits += batch.remaining();
                siegeBatches++;
            } else {
                barracksBatches++;
            }
        }
        return new TrainingStatus(level, space, used, slots, barracksBatches, stableLevel, stable.riders(), riders,
                stable.queueSlots(), stableBatches, siegeLevel, siege.units(), siegeUnits, siege.queueSlots(), siegeBatches);
    }

    private BuildingType trainedAt(UnitType type) {
        return units.spec(type).trainedAt();
    }

    /** Delivers every unit that finished training by {@code now}. */
    CommandResult settle(Camp camp, Instant now) {
        Army army = camp.army();
        if (army.queue().isEmpty()) {
            return new CommandResult(camp, List.of());
        }
        List<GameEvent> events = new ArrayList<>();
        Map<UnitType, Integer> trained = new EnumMap<>(army.units());
        List<TrainingBatch> queue = new ArrayList<>();
        for (TrainingBatch batch : army.queue()) {
            int done = batch.finishedBy(now);
            int newlyDone = done - batch.delivered();
            if (newlyDone > 0) {
                trained.merge(batch.type(), newlyDone, Integer::sum);
                events.add(new UnitsTrained(batch.unitFinishesAt(done), batch.id(), batch.type(), newlyDone,
                        done == batch.count()));
            }
            if (done < batch.count()) {
                queue.add(newlyDone > 0 ? batch.withDelivered(done) : batch);
            }
        }
        if (events.isEmpty()) {
            return new CommandResult(camp, List.of());
        }
        return new CommandResult(camp.withArmy(army.withUnits(trained).withQueue(queue)), events);
    }

    /** Expects a camp already settled to {@code now}. */
    Camp train(Camp camp, TrainUnits command, Instant now, List<GameEvent> events) {
        if (command.unitType() == null) {
            throw new RuleViolation(Reason.BAD_COUNT, "Choose a unit to train");
        }
        UnitSpec spec = units.spec(command.unitType());
        if (command.count() < 1) {
            throw new RuleViolation(Reason.BAD_COUNT, "Train at least one " + spec.name().toLowerCase());
        }
        if (spec.type().faction() != camp.faction()) {
            throw new RuleViolation(Reason.WRONG_FACTION, "Your camp can't train " + plural(spec));
        }
        TrainingStatus status = status(camp);
        int free = status.armySpace() - status.armyUsed();
        if (spec.trainedAt() == BuildingType.STABLE) {
            if (status.stableLevel() < 1) {
                throw new RuleViolation(Reason.NO_STABLE, "Build a stable before training " + plural(spec));
            }
            if (spec.barracksLevel() > status.stableLevel()) {
                throw new RuleViolation(Reason.UNIT_LOCKED,
                        "Raise the stable to level " + spec.barracksLevel() + " to train " + plural(spec));
            }
            if (status.stableUsed() >= status.stableSlots()) {
                throw new RuleViolation(Reason.QUEUE_FULL,
                        "The stable's queue is full. Wait for a batch to finish or cancel one.");
            }
            int roomInStable = status.riderCap() - status.ridersUsed();
            if (command.count() > roomInStable) {
                throw new RuleViolation(Reason.STABLE_FULL, roomInStable <= 0
                        ? "Your stable is full. Upgrade it for more riders."
                        : "Only " + roomInStable + " more " + plural(spec) + " fit in your stable");
            }
        } else if (spec.trainedAt() == BuildingType.SIEGE_WORKSHOP) {
            if (status.siegeLevel() < 1) {
                throw new RuleViolation(Reason.NO_WORKSHOP, "Build a siege workshop before building " + plural(spec));
            }
            if (spec.barracksLevel() > status.siegeLevel()) {
                throw new RuleViolation(Reason.UNIT_LOCKED,
                        "Raise the siege workshop to level " + spec.barracksLevel() + " to build " + plural(spec));
            }
            if (status.siegeQueued() >= status.siegeSlots()) {
                throw new RuleViolation(Reason.QUEUE_FULL,
                        "The siege workshop's queue is full. Wait for a batch to finish or cancel one.");
            }
            int room = status.siegeCap() - status.siegeUsed();
            if (command.count() > room) {
                throw new RuleViolation(Reason.WORKSHOP_FULL, room <= 0
                        ? "Your siege workshop is full. Upgrade it for more siege units."
                        : "Only " + room + " more " + (room == 1 ? spec.name().toLowerCase() : plural(spec))
                        + " fit in your siege workshop");
            }
        } else {
            if (status.barracksLevel() < 1) {
                throw new RuleViolation(Reason.NO_BARRACKS, "Build a barracks before training units");
            }
            if (spec.barracksLevel() > status.barracksLevel()) {
                throw new RuleViolation(Reason.UNIT_LOCKED,
                        "Raise the barracks to level " + spec.barracksLevel() + " to train " + plural(spec));
            }
            if (status.queueUsed() >= status.queueSlots()) {
                throw new RuleViolation(Reason.QUEUE_FULL,
                        "The training queue is full. Wait for a batch to finish or cancel one.");
            }
        }
        if (command.count() > free / spec.housing()) {
            throw new RuleViolation(Reason.ARMY_FULL, free <= 0
                    ? "Your army is full. Upgrade or add a barracks for more space."
                    : "Only " + (free / spec.housing()) + " more " + plural(spec) + " fit in your army");
        }
        Cost total = spec.cost().times(command.count());
        Camp paid = Rules.spend(camp, total);

        Army army = paid.army();
        // The barracks, the stable and the siege workshop each train one batch at a time, side by side.
        Instant startsAt = army.queue().stream()
                .filter(b -> trainedAt(b.type()) == spec.trainedAt())
                .reduce((first, second) -> second)
                .map(TrainingBatch::finishesAt)
                .orElse(now);
        if (startsAt.isBefore(now)) {
            startsAt = now;
        }
        Instant finishesAt = startsAt.plus(spec.trainTime().multipliedBy(command.count()));
        String id = "t" + army.nextBatchNumber();
        List<TrainingBatch> queue = new ArrayList<>(army.queue());
        queue.add(new TrainingBatch(id, spec.type(), command.count(), 0, startsAt, finishesAt));
        events.add(new TrainingStarted(now, id, spec.type(), command.count(), startsAt, finishesAt));
        return paid.withArmy(army.withQueue(queue).withNextBatchNumber(army.nextBatchNumber() + 1));
    }

    /**
     * Removes a batch and refunds its untrained units in full, even above the storage cap,
     * so cancelling never loses resources. Batches behind it move up. Expects a camp already
     * settled to {@code now}.
     */
    Camp cancel(Camp camp, CancelTraining command, Instant now, List<GameEvent> events) {
        Army army = camp.army();
        TrainingBatch cancelled = army.queue().stream()
                .filter(b -> b.id().equals(command.batchId()))
                .findFirst()
                .orElseThrow(() -> new RuleViolation(Reason.UNKNOWN_BATCH,
                        "There is no training batch " + command.batchId() + " in this camp"));

        List<TrainingBatch> queue = new ArrayList<>();
        Map<BuildingType, Instant> cursor = new EnumMap<>(BuildingType.class);
        for (TrainingBatch batch : army.queue()) {
            if (batch == cancelled) {
                continue;
            }
            // Each building's queue moves up on its own. The batch now at the front of it keeps its
            // times if it was already training; every other batch starts as soon as the one ahead
            // of it in the same building finishes.
            BuildingType where = trainedAt(batch.type());
            Instant ahead = cursor.get(where);
            boolean alreadyTraining = ahead == null && !batch.startsAt().isAfter(now);
            TrainingBatch placed = alreadyTraining ? batch : batch.movedTo(ahead == null ? now : ahead);
            queue.add(placed);
            cursor.put(where, placed.finishesAt());
        }

        UnitSpec spec = units.spec(cancelled.type());
        int refunded = cancelled.remaining();
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            ResourceStock stock = camp.stock(resource);
            long back = spec.cost().of(resource) * refunded;
            resources.put(resource, new ResourceStock(stock.amount() + back, stock.ratePerHour(), stock.asOf()));
        }
        events.add(new TrainingCancelled(now, cancelled.id(), cancelled.type(), refunded));
        return camp.withResources(resources).withArmy(army.withQueue(queue));
    }

    private static String plural(UnitSpec spec) {
        return spec.name().toLowerCase() + "s";
    }
}
