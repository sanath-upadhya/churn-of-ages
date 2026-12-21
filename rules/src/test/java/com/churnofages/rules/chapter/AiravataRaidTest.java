package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.Battle.EndReason;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Airavata's raid: the stockade round the altar, and the wall bonus he gives whoever holds him. */
class AiravataRaidTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChapterSpec four = Chapters.standard().chapter(4);

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    @Test
    void airavataWaitsOnTheAltarInsideAClosedStockadeWithOneGate() {
        Camp map = chapter.altarCamp(four, rival(4), T0);
        Building altar = map.buildings().stream().filter(b -> b.type() == BuildingType.ALTAR).findFirst().orElseThrow();
        List<Building> stakes = map.buildings().stream().filter(b -> b.type() == BuildingType.STOCKADE).toList();
        List<Building> gates = map.buildings().stream().filter(b -> b.type() == BuildingType.STOCKADE_GATE).toList();

        assertEquals(19, stakes.size());
        assertEquals(1, gates.size());
        // Every tile of the border one tile out from the altar is closed.
        Set<String> ring = new HashSet<>();
        stakes.forEach(b -> ring.add(b.x() + "," + b.y()));
        gates.forEach(b -> ring.add(b.x() + "," + b.y()));
        for (int x = altar.x() - 2; x <= altar.x() + 3; x++) {
            for (int y = altar.y() - 2; y <= altar.y() + 3; y++) {
                boolean border = x == altar.x() - 2 || x == altar.x() + 3 || y == altar.y() - 2 || y == altar.y() + 3;
                assertEquals(border, ring.contains(x + "," + y), x + "," + y);
            }
        }
        assertEquals(altar.y() + 3, gates.getFirst().y(), "the gate is on the south side");
        // Chapter one's altar has no stockade.
        Camp one = chapter.altarCamp(Chapters.standard().chapter(1), rival(4), T0);
        assertEquals(1, one.buildings().size());
    }

    @Test
    void theGuardsWaitInsideTheStockade() {
        Camp map = chapter.altarCamp(four, rival(12), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 1)));
        Building altar = map.buildings().stream().filter(b -> b.type() == BuildingType.ALTAR).findFirst().orElseThrow();
        List<Battle.FighterView> guards = battle.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER).toList();

        assertEquals(6, guards.size());
        for (Battle.FighterView g : guards) {
            assertTrue(g.x() > altar.x() - 1 && g.x() < altar.x() + 3 && g.y() > altar.y() - 1 && g.y() < altar.y() + 3,
                    "guard at " + g.x() + "," + g.y());
        }
    }

    @Test
    void ramsBreakInAndTheWardFallsBehindThem() {
        Camp map = chapter.altarCamp(four, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GAJA_RAM, 2, UnitType.GUARDIAN, 6)));
        double y = map.mapHeight() / 2.0;
        battle.apply(new DropTroops(0, UnitType.GAJA_RAM, 2, 0.5, y));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, y + 1));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, y - 1));

        battle.runTo(RaidSettings.standard().durationTicks());

        assertEquals(EndReason.ALL_DESTROYED, battle.result().reason());
        assertTrue(battle.result().victory());
        assertEquals(100, battle.result().destructionPercent(), "only the altar's ward counts");
        assertTrue(battle.structures().stream().anyMatch(s -> s.type() == BuildingType.STOCKADE && s.destroyed()));
        assertTrue(battle.result().wallsBroken().isEmpty(), "stakes aren't camp walls");
    }

    @Test
    void troopsWithoutRamsHaveToHackThroughFirst() {
        Camp map = chapter.altarCamp(four, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 3)));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, map.mapHeight() / 2.0));

        // Until the ward is first hit, step on; by then a stake or the gate must have fallen.
        while (!battle.ended() && ward(battle).hp() >= ward(battle).maxHp()) {
            battle.step();
        }

        assertTrue(battle.structures().stream()
                .anyMatch(s -> (s.type() == BuildingType.STOCKADE || s.type() == BuildingType.STOCKADE_GATE) && s.destroyed()),
                "the ward was hit with the whole stockade standing");
    }

    private static Battle.StructureView ward(Battle battle) {
        return battle.structures().stream().filter(s -> s.type() == BuildingType.ALTAR).findFirst().orElseThrow();
    }

    @Test
    void noOneSlipsThroughTheSeamBetweenTwoStakes() {
        // Troops walking straight along the line where two stakes meet stop at the stockade.
        Camp map = chapter.altarCamp(four, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 3)));
        Building altar = map.buildings().stream().filter(b -> b.type() == BuildingType.ALTAR).findFirst().orElseThrow();
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, altar.y() + 1.0));
        boolean breached = false;
        while (!battle.ended() && !breached) {
            battle.step();
            breached = battle.structures().stream()
                    .anyMatch(s -> (s.type() == BuildingType.STOCKADE || s.type() == BuildingType.STOCKADE_GATE) && s.destroyed());
            if (!breached) {
                for (Battle.FighterView f : battle.fighters()) {
                    assertTrue(f.x() <= altar.x() - 2 + 1e-9, "a guardian got in at " + f.x() + "," + f.y());
                }
            }
        }
    }

    @Test
    void holdingAiravataGivesYourWallsFortyPercentMoreHitPoints() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.add(new Building("w1", BuildingType.WALL, 2, 2, 1, null));
        camp = camp.withBuildings(buildings);
        Camp blessed = rules.withTreasures(camp, Set.of(Treasure.AIRAVATA), T0);

        double plain = wallHp(camp);
        double withAiravata = wallHp(blessed);

        assertEquals(300, plain, 1e-9);
        assertEquals(420, withAiravata, 1e-9);
        assertFalse(Treasure.AIRAVATA.wallBonusPercent() == 0);
    }

    private double wallHp(Camp camp) {
        Battle battle = raidRules.start(new RaidSetup(7, camp, Map.of(UnitType.DANAVA_WARRIOR, 1)));
        return battle.structures().stream().filter(s -> s.id().equals("w1")).findFirst().orElseThrow().maxHp();
    }
}
