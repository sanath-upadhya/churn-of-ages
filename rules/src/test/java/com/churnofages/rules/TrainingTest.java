package com.churnofages.rules;

import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.command.CancelTraining;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.command.UpgradeBuilding;
import com.churnofages.rules.event.TrainingCancelled;
import com.churnofages.rules.event.TrainingStarted;
import com.churnofages.rules.event.UnitsTrained;
import com.churnofages.rules.event.UpgradeFinished;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.TrainingBatch;
import com.churnofages.rules.model.UnitType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");
    /** When the barracks placed at T0 finishes (its level 1 takes 2 minutes). */
    private static final Instant BUILT = T0.plusSeconds(120);

    private final Rules rules = new Rules(BuildingCatalog.standard());

    @Test
    void youNeedAFinishedBarracksToTrain() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        assertRefused(Reason.NO_BARRACKS, camp, new TrainUnits(UnitType.GUARDIAN, 1), T0);

        Camp building = rules.apply(rich(camp, T0), new PlaceBuilding(BuildingType.BARRACKS, 2, 2), T0).camp();
        assertRefused(Reason.NO_BARRACKS, building, new TrainUnits(UnitType.GUARDIAN, 1), T0.plusSeconds(60));
    }

    @Test
    void trainingSpendsTheWholeBatchCostAndSetsItsTimer() {
        Camp camp = barracks();
        double grainBefore = rules.settle(camp, BUILT).camp().stock(Resource.GRAIN).amount();

        CommandResult result = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 5), BUILT);

        TrainingBatch batch = result.camp().army().queue().getFirst();
        assertEquals("t1", batch.id());
        assertEquals(5, batch.count());
        assertEquals(BUILT, batch.startsAt());
        assertEquals(BUILT.plusSeconds(100), batch.finishesAt());
        assertEquals(grainBefore - 200, result.camp().stock(Resource.GRAIN).amount(), 1e-9);
        TrainingStarted started = assertInstanceOf(TrainingStarted.class, result.events().getLast());
        assertEquals(5, started.count());
    }

    @Test
    void unitsJoinTheArmyOneAtATimeAsTheirTimersFinish() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 3), BUILT).camp();

        CommandResult early = rules.settle(camp, BUILT.plusSeconds(19));
        assertEquals(0, early.camp().army().count(UnitType.GUARDIAN));
        assertTrue(early.events().isEmpty());

        CommandResult two = rules.settle(camp, BUILT.plusSeconds(45));
        assertEquals(2, two.camp().army().count(UnitType.GUARDIAN));
        UnitsTrained event = assertInstanceOf(UnitsTrained.class, two.events().getFirst());
        assertEquals(2, event.count());
        assertEquals(BUILT.plusSeconds(40), event.at());
        assertFalse(event.batchDone());
        assertEquals(2, two.camp().army().queue().getFirst().delivered());

        // Settling again later delivers only the unit not yet delivered.
        CommandResult rest = rules.settle(two.camp(), BUILT.plusSeconds(60));
        assertEquals(3, rest.camp().army().count(UnitType.GUARDIAN));
        UnitsTrained last = assertInstanceOf(UnitsTrained.class, rest.events().getFirst());
        assertEquals(1, last.count());
        assertTrue(last.batchDone());
        assertTrue(rest.camp().army().queue().isEmpty());
    }

    @Test
    void batchesTrainOneAfterAnother() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 2), BUILT).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 1), BUILT.plusSeconds(10)).camp();

        TrainingBatch second = camp.army().queue().get(1);
        assertEquals(BUILT.plusSeconds(40), second.startsAt());
        assertEquals(BUILT.plusSeconds(60), second.finishesAt());

        // Long after both finished, a single settle delivers all of them, in order.
        CommandResult settled = rules.settle(camp, BUILT.plusSeconds(3_600));
        assertEquals(3, settled.camp().army().count(UnitType.GUARDIAN));
        assertEquals(2, settled.events().size());
        assertEquals("t1", ((UnitsTrained) settled.events().get(0)).batchId());
        assertEquals("t2", ((UnitsTrained) settled.events().get(1)).batchId());
    }

    @Test
    void aBatchQueuedAfterTheQueueRanDryStartsNow() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 1), BUILT).camp();
        Instant later = BUILT.plusSeconds(600);

        Camp next = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 1), later).camp();

        assertEquals(1, next.army().count(UnitType.GUARDIAN));
        assertEquals(later, next.army().queue().getFirst().startsAt());
    }

    @Test
    void skyArchersNeedABarracksAtLevelTwo() {
        Camp camp = barracks();
        assertRefused(Reason.UNIT_LOCKED, camp, new TrainUnits(UnitType.SKY_ARCHER, 1), BUILT);

        Camp upgraded = levelTwoBarracks();
        assertEquals(2, upgraded.building("b2").orElseThrow().level());
        CommandResult result = rules.apply(upgraded, new TrainUnits(UnitType.SKY_ARCHER, 2), at(upgraded));
        TrainingBatch batch = result.camp().army().queue().getFirst();
        assertEquals(UnitType.SKY_ARCHER, batch.type());
        assertEquals(at(upgraded).plusSeconds(60), batch.finishesAt());
        // Level 2 gives 35 spaces and 4 queue slots.
        assertEquals(35, rules.trainingStatus(result.camp()).armySpace());
        assertEquals(4, rules.trainingStatus(result.camp()).queueSlots());
    }

    @Test
    void trainedAndQueuedUnitsBothCountAgainstArmySpace() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 15), BUILT).camp();
        // 15 of 20 spaces are spoken for while they train.
        assertEquals(15, rules.trainingStatus(camp).armyUsed());

        RuleViolation tooMany = assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 6), BUILT));
        assertEquals(Reason.ARMY_FULL, tooMany.reason());
        assertTrue(tooMany.getMessage().contains("Only 5 more"));

        // Once trained they still take space.
        Camp trained = rules.settle(camp, BUILT.plusSeconds(3_600)).camp();
        assertEquals(15, rules.trainingStatus(trained).armyUsed());
        assertRefused(Reason.ARMY_FULL, trained, new TrainUnits(UnitType.GUARDIAN, 6), BUILT.plusSeconds(3_600));
        rules.apply(trained, new TrainUnits(UnitType.GUARDIAN, 5), BUILT.plusSeconds(3_600));
    }

    @Test
    void theQueueHoldsThreeBatchesAtBarracksLevelOne() {
        Camp camp = barracks();
        for (int i = 0; i < 3; i++) {
            camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 1), BUILT).camp();
        }
        assertRefused(Reason.QUEUE_FULL, camp, new TrainUnits(UnitType.GUARDIAN, 1), BUILT);
    }

    @Test
    void trainingCostsMustBeAffordable() {
        Camp camp = withGrain(barracks(), 100, BUILT);
        assertRefused(Reason.NOT_ENOUGH_RESOURCES, camp, new TrainUnits(UnitType.GUARDIAN, 3), BUILT);
        rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 2), BUILT);
    }

    @Test
    void zeroOrNegativeCountsAreRefused() {
        assertRefused(Reason.BAD_COUNT, barracks(), new TrainUnits(UnitType.GUARDIAN, 0), BUILT);
        assertRefused(Reason.BAD_COUNT, barracks(), new TrainUnits(UnitType.GUARDIAN, -3), BUILT);
    }

    @Test
    void cancellingRefundsUntrainedUnitsAndMovesLaterBatchesUp() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 4), BUILT).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 2), BUILT).camp();
        Instant at = BUILT.plusSeconds(30);
        double grainBefore = rules.settle(camp, at).camp().stock(Resource.GRAIN).amount();

        // One guardian of t1 has trained by now; three are refunded.
        CommandResult result = rules.apply(camp, new CancelTraining("t1"), at);

        assertEquals(1, result.camp().army().count(UnitType.GUARDIAN));
        assertEquals(grainBefore + 120, result.camp().stock(Resource.GRAIN).amount(), 1e-9);
        TrainingBatch moved = result.camp().army().queue().getFirst();
        assertEquals("t2", moved.id());
        assertEquals(at, moved.startsAt());
        assertEquals(at.plusSeconds(40), moved.finishesAt());
        TrainingCancelled cancelled = assertInstanceOf(TrainingCancelled.class, result.events().getLast());
        assertEquals(3, cancelled.count());
    }

    @Test
    void cancellingAWaitingBatchLeavesTheOneInTrainingAlone() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 2), BUILT).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 1), BUILT).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 1), BUILT).camp();

        Camp result = rules.apply(camp, new CancelTraining("t2"), BUILT.plusSeconds(5)).camp();

        List<TrainingBatch> queue = result.army().queue();
        assertEquals(List.of("t1", "t3"), queue.stream().map(TrainingBatch::id).toList());
        assertEquals(BUILT, queue.get(0).startsAt());
        assertEquals(BUILT.plusSeconds(40), queue.get(1).startsAt());
    }

    @Test
    void cancellingAnUnknownBatchIsRefused() {
        assertRefused(Reason.UNKNOWN_BATCH, barracks(), new CancelTraining("t9"), BUILT);
    }

    @Test
    void buildAndTrainingEventsComeBackInTimeOrder() {
        Camp camp = rules.apply(barracks(), new TrainUnits(UnitType.GUARDIAN, 1), BUILT).camp();
        // Fields finish 30 seconds after this, guardian 20 seconds after BUILT.
        camp = rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 8, 2), BUILT.plusSeconds(1)).camp();

        CommandResult settled = rules.settle(camp, BUILT.plusSeconds(120));

        assertInstanceOf(UnitsTrained.class, settled.events().get(0));
        assertInstanceOf(UpgradeFinished.class, settled.events().get(1));
    }

    @Test
    void trainingCarriesOnWhileTheBarracksIsUpgraded() {
        Camp camp = sabhaTwo(barracks());
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 2), at(camp)).camp();
        camp = rules.apply(camp, new UpgradeBuilding("b2"), at(camp)).camp();

        Camp later = rules.settle(camp, at(camp).plusSeconds(40)).camp();
        assertEquals(2, later.army().count(UnitType.GUARDIAN));
        // Still level 1 until the upgrade finishes: 20 spaces.
        assertEquals(20, rules.trainingStatus(later).armySpace());
    }

    // ---- helpers ----

    /** A rich camp with a finished level 1 barracks (b2), settled to BUILT. */
    private Camp barracks() {
        Camp camp = rich(rules.newCamp(Faction.DEVA, T0), T0);
        camp = rules.apply(camp, new PlaceBuilding(BuildingType.BARRACKS, 2, 2), T0).camp();
        return rules.settle(camp, BUILT).camp();
    }

    /** A camp with a level 2 Sabha, settled to just after it finished. */
    private Camp sabhaTwo(Camp camp) {
        Camp upgrading = rules.apply(camp, new UpgradeBuilding("b1"), at(camp)).camp();
        Instant done = upgrading.sabha().upgradeFinishesAt();
        return rules.settle(upgrading, done).camp();
    }

    /** A camp whose barracks has reached level 2, settled to an hour after BUILT. */
    private Camp levelTwoBarracks() {
        Camp camp = sabhaTwo(barracks());
        camp = rules.apply(camp, new UpgradeBuilding("b2"), at(camp)).camp();
        return rules.settle(camp, BUILT.plusSeconds(3_600)).camp();
    }

    /** The time a settled camp was settled to. */
    private static Instant at(Camp camp) {
        return camp.stock(Resource.GRAIN).asOf();
    }

    private static Camp rich(Camp camp, Instant asOf) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            resources.put(resource, new ResourceStock(5_000, camp.stock(resource).ratePerHour(), asOf));
        }
        return camp.withResources(resources);
    }

    private static Camp withGrain(Camp camp, double grain, Instant asOf) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(camp.resources());
        resources.put(Resource.GRAIN, new ResourceStock(grain, 0, asOf));
        return camp.withResources(resources);
    }

    private void assertRefused(Reason reason, Camp camp, com.churnofages.rules.command.Command command, Instant now) {
        RuleViolation violation = assertThrows(RuleViolation.class, () -> rules.apply(camp, command, now));
        assertEquals(reason, violation.reason());
    }

    // ---------------------------------------------------------------- the stable

    /** A camp with a level 2 Sabha, a barracks and a finished stable, settled to when the stable finished. */
    private Camp stable() {
        Camp camp = sabhaTwo(barracks());
        Instant now = at(camp);
        camp = rules.apply(camp, new PlaceBuilding(BuildingType.STABLE, 16, 2), now).camp();
        Instant built = camp.buildings().stream().filter(b -> b.type() == BuildingType.STABLE).findFirst()
                .orElseThrow().upgradeFinishesAt();
        return rules.settle(camp, built).camp();
    }

    @Test
    void theStableNeedsALevelTwoSabha() {
        Camp camp = barracks();
        assertRefused(Reason.LIMIT_REACHED, camp, new PlaceBuilding(BuildingType.STABLE, 16, 2), BUILT);
    }

    @Test
    void ridersNeedAFinishedStable() {
        assertRefused(Reason.NO_STABLE, barracks(), new TrainUnits(UnitType.GANDHARVA_RIDER, 1), BUILT);
    }

    @Test
    void theStableTrainsRidersBesideTheBarracksQueue() {
        Camp camp = stable();
        Instant now = at(camp);
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 2), now).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GANDHARVA_RIDER, 2), now).camp();

        TrainingBatch riders = camp.army().queue().getLast();
        assertEquals(UnitType.GANDHARVA_RIDER, riders.type());
        assertEquals(now, riders.startsAt(), "riders start at once, not after the guardians");
        TrainingStatus status = rules.trainingStatus(camp);
        assertEquals(1, status.queueUsed());
        assertEquals(1, status.stableUsed());
        assertEquals(2, status.ridersUsed());
        // Two army spaces each.
        assertEquals(2 + 2 * 2, status.armyUsed());
    }

    @Test
    void aLevelOneStableHoldsFourRiders() {
        Camp camp = stable();
        Instant now = at(camp);
        camp = rules.apply(camp, new TrainUnits(UnitType.GANDHARVA_RIDER, 3), now).camp();
        assertRefused(Reason.STABLE_FULL, camp, new TrainUnits(UnitType.GANDHARVA_RIDER, 2), now);
        assertEquals(4, rules.trainingStatus(rules.apply(camp, new TrainUnits(UnitType.GANDHARVA_RIDER, 1), now).camp())
                .ridersUsed());
    }

    @Test
    void cancellingARiderBatchLeavesTheBarracksQueueAlone() {
        Camp camp = stable();
        Instant now = at(camp);
        camp = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 2), now).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GANDHARVA_RIDER, 1), now).camp();
        camp = rules.apply(camp, new TrainUnits(UnitType.GANDHARVA_RIDER, 1), now).camp();
        TrainingBatch guardians = camp.army().queue().getFirst();
        String firstRiders = camp.army().queue().get(1).id();

        Camp after = rules.apply(camp, new CancelTraining(firstRiders), now).camp();

        assertEquals(guardians, after.army().queue().getFirst());
        assertEquals(now, after.army().queue().getLast().startsAt(), "the second rider batch moves up to now");
    }
}
