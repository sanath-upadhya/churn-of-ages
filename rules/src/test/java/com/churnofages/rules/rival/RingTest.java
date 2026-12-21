package com.churnofages.rules.rival;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.rival.RivalMove.Kind;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RingTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard());
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());
    private final RivalDirector director = new RivalDirector(rules, churnRules);
    private final RingPlanner planner = director.ringPlanner();
    private final RivalPacing normal = RivalPacing.standard(Difficulty.NORMAL);

    /** Normal pacing with only the ring in its build order, so tests see nothing else built. */
    private RivalPacing ringOnly() {
        RivalPacing p = normal;
        return new RivalPacing(p.turnInterval(), p.turnJitter(), List.of(BuildStep.ring(1), BuildStep.ring(2)),
                p.armyFillShare(), p.minDefenseShare(), p.slingerShare(), p.maxBatch(), p.grainReserve(), p.pullMatch(),
                p.minWorkers(), p.leadCap(), p.maxCatchUpTurns(), p.raiderShare(), p.sprintWindow(), p.sprintMatch());
    }

    /** A level 3 asura camp with its buildings spread to the map's corners, as random placement can leave it. */
    private Camp spreadOutCamp() {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        List<Building> buildings = new ArrayList<>();
        Building sabha = camp.sabha();
        buildings.add(new Building(sabha.id(), BuildingType.SABHA, sabha.x(), sabha.y(), 3, null));
        buildings.add(new Building("b2", BuildingType.BARRACKS, 0, 0, 2, null));
        buildings.add(new Building("b3", BuildingType.ROPE_POST, 21, 0, 2, null));
        buildings.add(new Building("b4", BuildingType.STABLE, 0, 13, 1, null));
        buildings.add(new Building("b5", BuildingType.RITUAL_GROUND, 22, 14, 1, null));
        buildings.add(new Building("b6", BuildingType.SIEGE_WORKSHOP, 15, 7, 1, null));
        buildings.add(new Building("b7", BuildingType.FIELDS, 8, 2, 2, null));
        buildings.add(new Building("b8", BuildingType.FIELDS, 14, 3, 2, null));
        buildings.add(new Building("b9", BuildingType.TIMBER_YARD, 6, 10, 2, null));
        buildings.add(new Building("b10", BuildingType.TIMBER_YARD, 9, 12, 1, null));
        return rich(camp.withBuildings(buildings).withBuilders(2).withNextBuildingNumber(11));
    }

    private Camp rich(Camp camp) {
        Map<Resource, ResourceStock> stock = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            stock.put(r, new ResourceStock(20_000, 0, T0));
        }
        return camp.withResources(stock);
    }

    private RivalDirector.Turn turn(Camp camp, RivalPacing pacing, Instant at) {
        return director.takeTurn(camp, churnRules.newChurn(T0).withLimit(1_000_000), pacing, at, new SplittableRandom(7));
    }

    @Test
    void aSpreadOutCampMovesOnceIntoALayoutItCanRing() {
        Camp camp = spreadOutCamp();
        assertFalse(planner.ready(camp, 36));

        RivalDirector.Turn turn = turn(camp, ringOnly(), T0);

        assertTrue(turn.moves().stream().anyMatch(m -> m.kind() == Kind.REARRANGE), "moves: " + turn.moves());
        Camp after = turn.camp();
        assertTrue(planner.ready(after, 36));
        RingPlanner.Ring ring = planner.ringOf(after).orElseThrow();
        assertTrue(ring.length() <= 36, "ring of " + ring.length());
        assertEquals(camp.buildings().size(), after.buildings().size());
        assertNoOverlaps(after);
        // Fields and timber yards end up outside the ring.
        for (Building b : after.buildings()) {
            if (!RingPlanner.INSIDE.contains(b.type())) {
                BuildingSpec spec = rules.catalog().spec(b.type());
                assertFalse(ring.touches(b.x(), b.y(), spec.width(), spec.height()), b + " is inside " + ring);
            }
        }
    }

    @Test
    void itLaysTheRingRunByRunAndThenRaisesEveryWall() {
        Camp camp = spreadOutCamp();
        RivalPacing pacing = ringOnly();
        Instant t = T0;
        int rearranged = 0;
        int runs = 0;
        int raises = 0;
        for (int i = 0; i < 60 && director.nextStep(camp, pacing).isPresent(); i++) {
            camp = rules.settle(camp, t).camp();
            RivalDirector.Turn turn = turn(camp, pacing, t);
            rearranged += (int) turn.moves().stream().filter(m -> m.kind() == Kind.REARRANGE).count();
            runs += (int) turn.moves().stream().filter(m -> m.kind() == Kind.WALLS).count();
            raises += (int) turn.moves().stream().filter(m -> m.kind() == Kind.RAISE_WALLS).count();
            camp = turn.camp();
            t = t.plus(Duration.ofMinutes(10));
        }
        camp = rules.settle(camp, t.plus(Duration.ofHours(2))).camp();

        assertEquals(1, rearranged);
        assertTrue(runs >= 4 && runs <= 8, runs + " runs");
        assertEquals(1, raises);
        RingPlanner.Ring ring = planner.ringOf(camp).orElseThrow();
        Set<String> walls = new HashSet<>();
        for (Building b : camp.buildings()) {
            if (b.type() == BuildingType.WALL) {
                walls.add(b.x() + "," + b.y());
                assertEquals(2, b.level());
            }
        }
        assertEquals(ring.length(), walls.size());
        for (int[] tile : ring.tiles()) {
            assertTrue(walls.contains(tile[0] + "," + tile[1]), "no wall at " + tile[0] + "," + tile[1]);
        }
        assertNoOverlaps(camp);
    }

    @Test
    void aCampThatAlreadyFitsDoesntMoveAndStartsWithItsLongestRun() {
        Camp camp = spreadOutCamp();
        Camp tidy = turn(camp, ringOnly(), T0).camp();

        RivalDirector.Turn turn = turn(tidy, ringOnly(), T0.plus(Duration.ofMinutes(10)));

        assertFalse(turn.moves().stream().anyMatch(m -> m.kind() == Kind.REARRANGE));
        RivalMove walls = turn.moves().stream().filter(m -> m.kind() == Kind.WALLS).findFirst().orElseThrow();
        RingPlanner.Ring ring = planner.ringOf(tidy).orElseThrow();
        assertEquals(Math.max(ring.x1() - ring.x0(), ring.y1() - ring.y0()) + 1, walls.count());
        assertEquals(1, turn.camp().buildersBusy());
    }

    @Test
    void aRingThatCantFitIsSkipped() {
        // At Sabha level 2 only 24 walls are allowed: too few to go around these buildings.
        Camp camp = spreadOutCamp();
        List<Building> lower = new ArrayList<>(camp.buildings().stream()
                .filter(b -> b.type() != BuildingType.SIEGE_WORKSHOP)
                .map(b -> b.type() == BuildingType.SABHA ? new Building(b.id(), b.type(), b.x(), b.y(), 2, null) : b)
                .toList());
        camp = camp.withBuildings(lower);

        assertTrue(director.nextStep(camp, ringOnly()).isEmpty());
    }

    @Test
    void chapterFourAddsTheSiegeWorkshopThenTheRing() {
        List<BuildStep> order = normal.forChapter(4).buildOrder();
        int workshop = order.indexOf(BuildStep.build(BuildingType.SIEGE_WORKSHOP, 1));
        int ring = order.indexOf(BuildStep.ring(1));
        assertTrue(workshop >= 0 && ring == workshop + 1);
        assertEquals(BuildStep.ring(2), order.getLast());
        assertFalse(normal.forChapter(3).buildOrder().stream().anyMatch(BuildStep::isRing));
    }

    private void assertNoOverlaps(Camp camp) {
        Set<String> cells = new HashSet<>();
        for (Building b : camp.buildings()) {
            BuildingSpec spec = rules.catalog().spec(b.type());
            for (int x = b.x(); x < b.x() + spec.width(); x++) {
                for (int y = b.y(); y < b.y() + spec.height(); y++) {
                    assertTrue(x >= 0 && y >= 0 && x < camp.mapWidth() && y < camp.mapHeight(), b + " is off the map");
                    assertTrue(cells.add(x + "," + y), b + " overlaps another building at " + x + "," + y);
                }
            }
        }
    }
}
