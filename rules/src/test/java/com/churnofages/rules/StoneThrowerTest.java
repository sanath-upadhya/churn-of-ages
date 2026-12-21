package com.churnofages.rules;

import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.chapter.RivalRaidPlanner;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The asuras' Ashma yantra, and walls that stay broken after a raid. */
class StoneThrowerTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raids = new RaidRules(rules, RaidSettings.standard());

    private Camp withStores(Camp camp) {
        Map<Resource, ResourceStock> stores = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            stores.put(r, new ResourceStock(5_000, 0, T0));
        }
        return camp.withResources(stores);
    }

    /** A deva camp with one wall standing well clear of the Sabha. */
    private Camp devaCampWithAWall() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.add(new Building("w1", BuildingType.WALL, 3, 5, 1, null));
        return withStores(camp.withBuildings(buildings).withArmy(Army.EMPTY));
    }

    @Test
    void anAsuraWorkshopBuildsStoneThrowers() {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        Building sabha = camp.sabha();
        Camp ready = withStores(camp.withBuildings(List.of(
                new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null),
                new Building("b2", BuildingType.SIEGE_WORKSHOP, 2, 2, 1, null),
                new Building("b3", BuildingType.BARRACKS, 2, 6, 1, null))).withNextBuildingNumber(4));

        Camp built = rules.settle(rules.apply(ready, new TrainUnits(UnitType.ASHMA_YANTRA, 2), T0).camp(),
                T0.plusSeconds(180)).camp();

        assertEquals(2, built.army().count(UnitType.ASHMA_YANTRA));
        assertTrue(RaidSettings.standard().isSiege(UnitType.ASHMA_YANTRA));
        assertEquals(3.0, RaidSettings.standard().structureMultiplier(UnitType.ASHMA_YANTRA), 1e-9);
    }

    @Test
    void aStoneThrowerBreaksAWallFromSixTilesAway() {
        Battle battle = raids.start(new RaidSetup(7, devaCampWithAWall(), Map.of(UnitType.ASHMA_YANTRA, 1)));
        // Dropped about 7 tiles from the wall's nearest edge: it rolls in only until the wall is in range.
        battle.apply(new DropTroops(0, UnitType.ASHMA_YANTRA, 1, 0.5, 12.5));
        double closest = Double.MAX_VALUE;
        for (int i = 0; i < 400 && !wallDown(battle); i++) {
            battle.step();
            Battle.FighterView thrower = battle.fighters().stream()
                    .filter(f -> f.unit() == UnitType.ASHMA_YANTRA).findFirst().orElseThrow();
            double dx = Math.max(3 - thrower.x(), Math.max(0, thrower.x() - 4));
            double dy = Math.max(5 - thrower.y(), Math.max(0, thrower.y() - 6));
            closest = Math.min(closest, Math.hypot(dx, dy));
        }
        assertTrue(wallDown(battle), "300 hp at 75 a second against walls falls in seconds");
        assertTrue(closest > 5.5, "it throws from range, never closer than " + closest);
    }

    private static boolean wallDown(Battle battle) {
        return battle.structures().stream().filter(s -> s.id().equals("w1")).findFirst().orElseThrow().destroyed();
    }

    @Test
    void aWallBrokenInARaidStaysBrokenInTheCamp() {
        Camp camp = devaCampWithAWall();
        Battle battle = raids.start(new RaidSetup(7, camp, Map.of(UnitType.ASHMA_YANTRA, 1)));
        battle.apply(new DropTroops(0, UnitType.ASHMA_YANTRA, 1, 0.5, 8.5));
        battle.runTo(battle.settings().durationTicks());
        RaidResult result = battle.result();

        assertEquals(List.of("w1"), result.wallsBroken());
        Camp after = raids.applyToDefender(camp, result, T0);
        assertFalse(after.buildings().stream().anyMatch(b -> b.type() == BuildingType.WALL));
        assertEquals(camp.buildings().size() - 1, after.buildings().size());
    }

    @Test
    void siegeUnitsStayOutOfTheirCampsDefence() {
        Camp camp = devaCampWithAWall().withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GAJA_RAM, 2, UnitType.GUARDIAN, 1)));
        Battle battle = raids.start(new RaidSetup(7, camp, Map.of(UnitType.DANAVA_WARRIOR, 1)));

        List<Battle.FighterView> defenders = battle.fighters().stream()
                .filter(f -> f.side() == Battle.Side.DEFENDER).toList();
        assertEquals(1, defenders.size());
        assertEquals(UnitType.GUARDIAN, defenders.getFirst().unit());
    }

    @Test
    void theRivalBringsItsStoneThrowersOnItsRaids() {
        Camp rival = rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(
                Map.of(UnitType.DANAVA_WARRIOR, 10, UnitType.ASHMA_YANTRA, 2)));
        RivalRaidPlanner planner = new RivalRaidPlanner(raids, rules.unitCatalog());

        Map<UnitType, Integer> party = planner.share(rival, 0.5);

        assertEquals(1, party.get(UnitType.ASHMA_YANTRA));
        RivalRaidPlanner.Planned planned = planner.plan(3, devaCampWithAWall(), party);
        assertTrue(planned.inputs().stream().anyMatch(i -> i instanceof DropTroops d && d.unit() == UnitType.ASHMA_YANTRA));
    }

    @Test
    void theRivalKeepsTwoStoneThrowersOnceItHasAWorkshop() {
        com.churnofages.rules.churn.ChurnRules churnRules =
                new com.churnofages.rules.churn.ChurnRules(com.churnofages.rules.churn.ChurnCatalog.standard());
        com.churnofages.rules.rival.RivalDirector director = new com.churnofages.rules.rival.RivalDirector(rules, churnRules);
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        Building sabha = camp.sabha();
        Camp ready = withStores(camp.withBuildings(List.of(
                new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null),
                new Building("b2", BuildingType.SIEGE_WORKSHOP, 2, 2, 1, null),
                new Building("b3", BuildingType.BARRACKS, 2, 6, 1, null))).withNextBuildingNumber(4));
        com.churnofages.rules.rival.RivalPacing pacing =
                com.churnofages.rules.rival.RivalPacing.standard(com.churnofages.rules.rival.Difficulty.NORMAL).forChapter(4);

        com.churnofages.rules.rival.RivalDirector.Turn turn = director.takeTurn(ready,
                churnRules.newChurn(T0).withLimit(1_000_000), pacing, T0, new java.util.SplittableRandom(1));

        assertTrue(turn.moves().stream().anyMatch(m -> m.unit() == UnitType.ASHMA_YANTRA && m.count() == 2),
                "moves: " + turn.moves());
        Camp later = rules.settle(turn.camp(), T0.plusSeconds(200)).camp();
        com.churnofages.rules.rival.RivalDirector.Turn next = director.takeTurn(later,
                churnRules.newChurn(T0).withLimit(1_000_000), pacing, T0.plusSeconds(200), new java.util.SplittableRandom(2));
        assertFalse(next.moves().stream().anyMatch(m -> m.unit() == UnitType.ASHMA_YANTRA));
    }
}
