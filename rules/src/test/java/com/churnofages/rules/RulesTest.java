package com.churnofages.rules;

import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.UpgradeBuilding;
import com.churnofages.rules.event.BuildingPlaced;
import com.churnofages.rules.event.UpgradeFinished;
import com.churnofages.rules.event.UpgradeStarted;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RulesTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard());

    @Test
    void newCampHasALevelOneSabhaInTheMiddleAndStartingResources() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        Building sabha = camp.sabha();
        assertEquals(1, sabha.level());
        assertEquals(10, sabha.x());
        assertEquals(6, sabha.y());
        assertEquals(500, camp.stock(Resource.GRAIN).amount());
        assertEquals(500, camp.stock(Resource.TIMBER).amount());
        assertEquals(0, camp.stock(Resource.GRAIN).ratePerHour());
        assertEquals(1_500, rules.storageCap(camp));
    }

    @Test
    void placingABuildingSpendsItsCostAndStartsTheFirstBuild() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        CommandResult result = rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0);

        Building fields = result.camp().building("b2").orElseThrow();
        assertEquals(0, fields.level());
        assertEquals(T0.plusSeconds(30), fields.upgradeFinishesAt());
        assertEquals(420, result.camp().stock(Resource.TIMBER).amount());
        assertEquals(500, result.camp().stock(Resource.GRAIN).amount());
        assertInstanceOf(BuildingPlaced.class, result.events().getFirst());
    }

    @Test
    void aBuildFinishesWhenTheCampIsSettledAfterItsFinishTime() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0),
                new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();

        CommandResult before = rules.settle(camp, T0.plusSeconds(29));
        assertEquals(0, before.camp().building("b2").orElseThrow().level());
        assertTrue(before.events().isEmpty());

        CommandResult after = rules.settle(camp, T0.plusSeconds(30));
        Building fields = after.camp().building("b2").orElseThrow();
        assertEquals(1, fields.level());
        assertNull(fields.upgradeFinishesAt());
        UpgradeFinished finished = assertInstanceOf(UpgradeFinished.class, after.events().getFirst());
        assertEquals(T0.plusSeconds(30), finished.at());
    }

    @Test
    void resourcesAccrueOnlyFromTheMomentABuildFinishes() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0),
                new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();

        // Fields finish at T0+30s and produce 240 grain an hour. Settle 30 minutes after that.
        Camp settled = rules.settle(camp, T0.plusSeconds(30).plus(Duration.ofMinutes(30))).camp();

        assertEquals(620, settled.stock(Resource.GRAIN).amount(), 1e-9);
        assertEquals(240, settled.stock(Resource.GRAIN).ratePerHour());
    }

    @Test
    void settlingInStepsGivesTheSameResultAsSettlingOnce() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0),
                new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();
        Instant end = T0.plus(Duration.ofHours(2));

        Camp once = rules.settle(camp, end).camp();
        Camp stepped = camp;
        for (Instant t = T0; t.isBefore(end); t = t.plusSeconds(7)) {
            stepped = rules.settle(stepped, t).camp();
        }
        stepped = rules.settle(stepped, end).camp();

        assertEquals(once.stock(Resource.GRAIN).amount(), stepped.stock(Resource.GRAIN).amount(), 1e-6);
        assertEquals(once.buildings(), stepped.buildings());
    }

    @Test
    void resourcesStopAtTheStorageCap() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0),
                new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();

        Camp settled = rules.settle(camp, T0.plus(Duration.ofDays(3))).camp();

        assertEquals(1_500, settled.stock(Resource.GRAIN).amount(), 1e-9);
    }

    @Test
    void theOneBuilderCanOnlyWorkOnOneBuildingAtATime() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0),
                new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();

        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new PlaceBuilding(BuildingType.TIMBER_YARD, 5, 2), T0.plusSeconds(10)));
        assertEquals(Reason.BUILDER_BUSY, violation.reason());

        // Once the fields finish, the builder is free again.
        CommandResult result = rules.apply(camp, new PlaceBuilding(BuildingType.TIMBER_YARD, 5, 2), T0.plusSeconds(30));
        assertInstanceOf(UpgradeFinished.class, result.events().get(0));
        assertInstanceOf(BuildingPlaced.class, result.events().get(1));
    }

    @Test
    void buildingsCannotOverlapOrLeaveTheMap() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        assertEquals(Reason.OVERLAPS, assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 9, 5), T0)).reason());
        assertEquals(Reason.OUT_OF_BOUNDS, assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 23, 0), T0)).reason());
        assertEquals(Reason.OUT_OF_BOUNDS, assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new PlaceBuilding(BuildingType.WALL, -1, 0), T0)).reason());
    }

    @Test
    void theSabhaCannotBePlacedASecondTime() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        assertEquals(Reason.LIMIT_REACHED, assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new PlaceBuilding(BuildingType.SABHA, 0, 0), T0)).reason());
    }

    @Test
    void theSabhaCapsOtherBuildingsLevels() {
        Camp camp = finishedFields(rules.newCamp(Faction.DEVA, T0));

        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new UpgradeBuilding("b2"), T0.plusSeconds(60)));
        assertEquals(Reason.CAPPED_BY_SABHA, violation.reason());
    }

    @Test
    void upgradingTheSabhaRaisesTheCapAndUnlocksHigherLevels() {
        Camp camp = rich(finishedFields(rules.newCamp(Faction.DEVA, T0)), T0.plusSeconds(60));

        CommandResult started = rules.apply(camp, new UpgradeBuilding("b1"), T0.plusSeconds(60));
        UpgradeStarted event = assertInstanceOf(UpgradeStarted.class, started.events().getFirst());
        assertEquals(2, event.toLevel());
        assertEquals(T0.plusSeconds(60).plus(Duration.ofMinutes(8)), event.finishesAt());

        Instant later = T0.plusSeconds(60).plus(Duration.ofMinutes(8));
        CommandResult upgraded = rules.apply(started.camp(), new UpgradeBuilding("b2"), later);
        assertEquals(2, upgraded.camp().sabha().level());
        assertEquals(4_000, rules.storageCap(upgraded.camp()));
        assertEquals(2, upgraded.camp().building("b2").orElseThrow().targetLevel());
    }

    @Test
    void anUpgradeNeedsEnoughOfEveryResource() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        RuleViolation violation = assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new UpgradeBuilding("b1"), T0));
        assertEquals(Reason.NOT_ENOUGH_RESOURCES, violation.reason());
    }

    @Test
    void aBuildingAtItsHighestLevelCannotBeUpgraded() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Camp maxed = Settler.replace(camp, new Building("b1", BuildingType.SABHA, 10, 6, 3, null));

        assertEquals(Reason.MAX_LEVEL, assertThrows(RuleViolation.class,
                () -> rules.apply(rich(maxed, T0), new UpgradeBuilding("b1"), T0)).reason());
    }

    @Test
    void anUpgradingBuildingKeepsProducingAtItsCurrentLevel() {
        Camp withSabha2 = Settler.replace(rules.newCamp(Faction.DEVA, T0),
                new Building("b1", BuildingType.SABHA, 10, 6, 2, null));
        Camp camp = finishedFields(withSabha2);
        Instant start = T0.plusSeconds(30);
        Camp upgrading = rules.apply(camp, new UpgradeBuilding("b2"), start).camp();

        Camp settled = rules.settle(upgrading, start.plus(Duration.ofMinutes(3))).camp();

        // 3 minutes at level 1's 240 grain an hour = 12 grain, then the upgrade finishes.
        double grainAfterCosts = camp.stock(Resource.GRAIN).amount() - 60;
        assertEquals(grainAfterCosts + 12, settled.stock(Resource.GRAIN).amount(), 1e-6);
        assertEquals(480, settled.stock(Resource.GRAIN).ratePerHour());
    }

    @Test
    void unknownBuildingsAreRefused() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        assertEquals(Reason.UNKNOWN_BUILDING, assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new UpgradeBuilding("b99"), T0)).reason());
    }

    /** Places fields at (2, 2) and settles until they finish at T0 + 30s. */
    private Camp finishedFields(Camp camp) {
        Camp placed = rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();
        return rules.settle(placed, T0.plusSeconds(30)).camp();
    }

    /** Gives the camp plenty of every resource, for tests about something other than cost. */
    private Camp rich(Camp camp, Instant asOf) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            resources.put(resource, new ResourceStock(5_000, camp.stock(resource).ratePerHour(), asOf));
        }
        return camp.withResources(resources);
    }

    // ---------------------------------------------------------------- tapas and the ritual ground

    /** A camp with a level 2 Sabha and plenty of grain and timber. */
    private Camp sabhaTwo() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Building sabha = camp.sabha();
        Camp raised = camp.withBuildings(java.util.List.of(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 2, null)));
        Map<Resource, ResourceStock> rich = new EnumMap<>(Resource.class);
        rich.put(Resource.GRAIN, new ResourceStock(3_000, 0, T0));
        rich.put(Resource.TIMBER, new ResourceStock(3_000, 0, T0));
        rich.put(Resource.TAPAS, new ResourceStock(0, 0, T0));
        return raised.withResources(rich);
    }

    @Test
    void aNewCampStartsWithNoTapasAndCantStoreAny() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        assertEquals(0, camp.stock(Resource.TAPAS).amount());
        assertEquals(0, rules.storageCap(camp, Resource.TAPAS));
        assertEquals(1_500, rules.storageCap(camp, Resource.GRAIN));
    }

    @Test
    void aCampSavedBeforeTapasComesBackWithNone() {
        Map<Resource, ResourceStock> old = new EnumMap<>(Resource.class);
        old.put(Resource.GRAIN, new ResourceStock(200, 10, T0));
        old.put(Resource.TIMBER, new ResourceStock(300, 0, T0.plusSeconds(5)));
        Camp camp = rules.newCamp(Faction.DEVA, T0).withResources(old);
        assertEquals(new ResourceStock(0, 0, T0), camp.stock(Resource.TAPAS));
        assertEquals(200, camp.stock(Resource.GRAIN).amount());
    }

    @Test
    void theRitualGroundNeedsALevelTwoSabha() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        camp = camp.withResources(sabhaTwo().resources());
        Camp levelOne = camp;
        RuleViolation refused = assertThrows(RuleViolation.class,
                () -> rules.apply(levelOne, new PlaceBuilding(BuildingType.RITUAL_GROUND, 2, 2), T0));
        assertEquals(Reason.LIMIT_REACHED, refused.reason());

        Camp placed = rules.apply(sabhaTwo(), new PlaceBuilding(BuildingType.RITUAL_GROUND, 2, 2), T0).camp();
        assertEquals(2_500, placed.stock(Resource.GRAIN).amount());
        assertEquals(2_300, placed.stock(Resource.TIMBER).amount());
        assertThrows(RuleViolation.class,
                () -> rules.apply(placed, new PlaceBuilding(BuildingType.RITUAL_GROUND, 6, 2), T0), "one per camp");
    }

    @Test
    void theRitualGroundMakesTapasUpToWhatItStores() {
        Camp placed = rules.apply(sabhaTwo(), new PlaceBuilding(BuildingType.RITUAL_GROUND, 2, 2), T0).camp();
        Instant built = T0.plus(Duration.ofMinutes(8));
        Camp after = rules.settle(placed, built).camp();
        assertEquals(30, after.stock(Resource.TAPAS).ratePerHour());
        assertEquals(300, rules.storageCap(after, Resource.TAPAS));

        Camp hourLater = rules.settle(after, built.plus(Duration.ofHours(1))).camp();
        assertEquals(30, hourLater.stock(Resource.TAPAS).amount(), 0.001);
        Camp dayLater = rules.settle(after, built.plus(Duration.ofDays(1))).camp();
        assertEquals(300, dayLater.stock(Resource.TAPAS).amount(), 0.001, "stops at what the ground stores");
    }

    // ---------------------------------------------------------------- ore and the ore pit

    /** A camp with a level 3 Sabha (storing 10,000) and plenty of grain and timber. */
    private Camp sabhaThree() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Building sabha = camp.sabha();
        Camp raised = camp.withBuildings(java.util.List.of(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null)));
        Map<Resource, ResourceStock> rich = new EnumMap<>(Resource.class);
        rich.put(Resource.GRAIN, new ResourceStock(5_000, 0, T0));
        rich.put(Resource.TIMBER, new ResourceStock(5_000, 0, T0));
        return raised.withResources(rich);
    }

    @Test
    void aNewCampStartsWithNoOreAndTheSabhaCapsIt() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        assertEquals(0, camp.stock(Resource.ORE).amount());
        assertEquals(rules.storageCap(camp, Resource.GRAIN), rules.storageCap(camp, Resource.ORE));
    }

    @Test
    void aCampSavedBeforeOreComesBackWithNone() {
        Map<Resource, ResourceStock> old = new EnumMap<>(Resource.class);
        old.put(Resource.GRAIN, new ResourceStock(200, 10, T0));
        old.put(Resource.TIMBER, new ResourceStock(300, 0, T0));
        old.put(Resource.TAPAS, new ResourceStock(50, 0, T0));
        Camp camp = rules.newCamp(Faction.DEVA, T0).withResources(old);
        assertEquals(new ResourceStock(0, 0, T0), camp.stock(Resource.ORE));
    }

    @Test
    void theOrePitNeedsALevelThreeSabhaAndTwoAtMost() {
        RuleViolation early = assertThrows(RuleViolation.class,
                () -> rules.apply(sabhaTwo(), new PlaceBuilding(BuildingType.ORE_PIT, 2, 2), T0));
        assertEquals(Reason.LIMIT_REACHED, early.reason());

        Camp one = rules.apply(sabhaThree(), new PlaceBuilding(BuildingType.ORE_PIT, 2, 2), T0).camp();
        assertEquals(4_400, one.stock(Resource.GRAIN).amount());
        assertEquals(4_100, one.stock(Resource.TIMBER).amount());
        Camp oneBuilt = rules.settle(one, T0.plus(Duration.ofMinutes(10))).camp();
        Camp two = rules.apply(oneBuilt, new PlaceBuilding(BuildingType.ORE_PIT, 5, 2), T0.plus(Duration.ofMinutes(10))).camp();
        Camp twoBuilt = rules.settle(two, T0.plus(Duration.ofMinutes(20))).camp();
        RuleViolation third = assertThrows(RuleViolation.class,
                () -> rules.apply(twoBuilt, new PlaceBuilding(BuildingType.ORE_PIT, 2, 5), T0.plus(Duration.ofMinutes(20))));
        assertEquals(Reason.LIMIT_REACHED, third.reason());
        assertEquals(240, twoBuilt.stock(Resource.ORE).ratePerHour(), 0.001, "two level 1 pits dig 120 each");
    }

    @Test
    void theOrePitDigsOreUpToTheSabhasCap() {
        Camp placed = rules.apply(sabhaThree(), new PlaceBuilding(BuildingType.ORE_PIT, 2, 2), T0).camp();
        Instant built = T0.plus(Duration.ofMinutes(10));
        Camp after = rules.settle(placed, built).camp();
        assertEquals(120, after.stock(Resource.ORE).ratePerHour(), 0.001);
        Camp hourLater = rules.settle(after, built.plus(Duration.ofHours(1))).camp();
        assertEquals(120, hourLater.stock(Resource.ORE).amount(), 0.001);
        Camp monthLater = rules.settle(after, built.plus(Duration.ofDays(30))).camp();
        assertEquals(10_000, monthLater.stock(Resource.ORE).amount(), 0.001, "stops at the Sabha's cap");
    }

    @Test
    void costsCanBeInOre() {
        Cost cost = new Cost(10, 20, 0, 30);
        assertEquals(30, cost.of(Resource.ORE));
        assertEquals(new Cost(20, 40, 0, 60), cost.times(2));
        assertEquals(0, new Cost(10, 20).ore());
    }
}
