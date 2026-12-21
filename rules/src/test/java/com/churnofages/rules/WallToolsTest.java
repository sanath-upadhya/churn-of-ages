package com.churnofages.rules;

import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.command.MoveBuilding;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.PlaceWallRun;
import com.churnofages.rules.command.RaiseWalls;
import com.churnofages.rules.event.BuildingMoved;
import com.churnofages.rules.event.WallsPlaced;
import com.churnofages.rules.event.WallsRaised;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Laying a run of walls, raising every wall at once, and moving a building. */
class WallToolsTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard());

    private Camp rich(Camp camp) {
        Map<Resource, ResourceStock> stores = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            stores.put(r, new ResourceStock(1_400, 0, T0));
        }
        return camp.withResources(stores);
    }

    private List<Building> walls(Camp camp) {
        return camp.buildings().stream().filter(b -> b.type() == BuildingType.WALL).toList();
    }

    @Test
    void aRunOfWallsIsOneBuildForOneBuilderAndCostsEachWall() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);

        CommandResult result = rules.apply(camp, new PlaceWallRun(2, 3, 2, 9), T0);

        List<Building> walls = walls(result.camp());
        assertEquals(7, walls.size());
        assertEquals(500 - 7 * 25, result.camp().stock(Resource.TIMBER).amount());
        assertTrue(walls.stream().allMatch(w -> w.upgradeFinishesAt().equals(T0.plusSeconds(70))));
        assertEquals(1, result.camp().buildersBusy(), "one builder lays the whole run");
        WallsPlaced placed = assertInstanceOf(WallsPlaced.class, result.events().getFirst());
        assertEquals(7, placed.count());
        assertEquals(List.of(3, 4, 5, 6, 7, 8, 9), walls.stream().map(Building::y).toList());

        Camp done = rules.settle(result.camp(), T0.plusSeconds(70)).camp();
        assertTrue(walls(done).stream().allMatch(w -> w.level() == 1 && w.job() == null));
        assertEquals(0, done.buildersBusy());
    }

    @Test
    void aRunCanBeDrawnEitherWayAlongARow() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0), new PlaceWallRun(9, 2, 5, 2), T0).camp();
        assertEquals(List.of(9, 8, 7, 6, 5), walls(camp).stream().map(Building::x).toList());
    }

    @Test
    void aRunMustBeStraightFitAndStayWithinTheWallsLeft() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        assertEquals(Reason.NOT_STRAIGHT,
                assertThrows(RuleViolation.class, () -> rules.apply(camp, new PlaceWallRun(1, 1, 3, 3), T0)).reason());
        // Twelve walls at Sabha level 1.
        assertEquals(Reason.LIMIT_REACHED,
                assertThrows(RuleViolation.class, () -> rules.apply(camp, new PlaceWallRun(0, 0, 12, 0), T0)).reason());
        // Across the Sabha, which stands on x 10 to 13.
        assertEquals(Reason.OVERLAPS,
                assertThrows(RuleViolation.class, () -> rules.apply(camp, new PlaceWallRun(8, 7, 15, 7), T0)).reason());
        assertEquals(Reason.OUT_OF_BOUNDS,
                assertThrows(RuleViolation.class, () -> rules.apply(camp, new PlaceWallRun(0, 14, 0, 17), T0)).reason());
    }

    @Test
    void aRunNeedsAFreeBuilderAndKeepsTheSecondBuilderFree() {
        Camp camp = rules.apply(rich(rules.newCamp(Faction.DEVA, T0)), new PlaceWallRun(0, 0, 4, 0), T0).camp();
        assertEquals(Reason.BUILDER_BUSY,
                assertThrows(RuleViolation.class, () -> rules.apply(camp, new PlaceBuilding(BuildingType.WALL, 0, 3), T0)).reason());
        Camp two = camp.withBuilders(2);
        Camp more = rules.apply(two, new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();
        assertEquals(2, more.buildersBusy());
    }

    @Test
    void raisingEveryWallIsOneBuildThatTakesAQuarterOfTheirTimes() {
        Camp camp = rules.apply(rich(rules.newCamp(Faction.DEVA, T0)), new PlaceWallRun(0, 0, 7, 0), T0).camp();
        camp = rules.settle(camp, T0.plusSeconds(80)).camp();
        Building sabha = camp.sabha();
        camp = Settler.replace(camp, new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 2, null));
        double timber = camp.stock(Resource.TIMBER).amount();

        CommandResult result = rules.apply(camp, new RaiseWalls(1), T0.plusSeconds(80));

        List<Building> walls = walls(result.camp());
        assertTrue(walls.stream().allMatch(w -> w.targetLevel() == 2));
        // Eight walls at a minute each: a quarter is two minutes.
        assertTrue(walls.stream().allMatch(w -> w.upgradeFinishesAt().equals(T0.plusSeconds(80 + 120))));
        assertEquals(timber - 8 * 80, result.camp().stock(Resource.TIMBER).amount());
        assertEquals(1, result.camp().buildersBusy());
        assertEquals(8, assertInstanceOf(WallsRaised.class, result.events().getFirst()).count());
    }

    @Test
    void raisingWallsNeedsWallsAtThatLevelAndTheSabha() {
        Camp camp = rules.apply(rich(rules.newCamp(Faction.DEVA, T0)), new PlaceWallRun(0, 0, 2, 0), T0).camp();
        Camp built = rules.settle(camp, T0.plusSeconds(30)).camp();
        assertEquals(Reason.NOTHING_TO_RAISE,
                assertThrows(RuleViolation.class, () -> rules.apply(built, new RaiseWalls(2), T0.plusSeconds(30))).reason());
        assertEquals(Reason.CAPPED_BY_SABHA,
                assertThrows(RuleViolation.class, () -> rules.apply(built, new RaiseWalls(1), T0.plusSeconds(30))).reason());
    }

    @Test
    void oneWallStillTakesItsOwnTime() {
        assertEquals(Duration.ofMinutes(1), Rules.raiseAllTime(Duration.ofMinutes(1), 2));
        assertEquals(Duration.ofMinutes(6), Rules.raiseAllTime(Duration.ofMinutes(1), 24));
    }

    @Test
    void aFinishedBuildingMovesForFreeToFreeGround() {
        Camp camp = rules.apply(rules.newCamp(Faction.DEVA, T0), new PlaceBuilding(BuildingType.FIELDS, 2, 2), T0).camp();
        assertEquals(Reason.BUILDING_BUSY,
                assertThrows(RuleViolation.class, () -> rules.apply(camp, new MoveBuilding("b2", 5, 2), T0)).reason());
        Camp built = rules.settle(camp, T0.plusSeconds(30)).camp();
        double timber = built.stock(Resource.TIMBER).amount();

        // One tile along overlaps its own old footprint, which is fine.
        CommandResult result = rules.apply(built, new MoveBuilding("b2", 3, 2), T0.plusSeconds(30));

        Building fields = result.camp().building("b2").orElseThrow();
        assertEquals(3, fields.x());
        assertEquals(1, fields.level());
        assertEquals(timber, result.camp().stock(Resource.TIMBER).amount());
        assertInstanceOf(BuildingMoved.class, result.events().getFirst());
        assertEquals(Reason.OVERLAPS, assertThrows(RuleViolation.class,
                () -> rules.apply(result.camp(), new MoveBuilding("b2", 9, 6), T0.plusSeconds(30))).reason());
        assertEquals(Reason.UNKNOWN_BUILDING, assertThrows(RuleViolation.class,
                () -> rules.apply(result.camp(), new MoveBuilding("b99", 0, 0), T0.plusSeconds(30))).reason());
        assertEquals(3, rules.apply(result.camp(), new MoveBuilding("b2", 3, 2), T0.plusSeconds(30)).camp().building("b2").orElseThrow().x());
    }
}
