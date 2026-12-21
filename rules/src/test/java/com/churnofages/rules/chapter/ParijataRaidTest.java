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
import com.churnofages.rules.raid.AstraPower;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.Battle.EndReason;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import com.churnofages.rules.raid.TreeReturn;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Parijata tree's raid in chapter five: the thorn hedge round its altar, and troops coming back. */
class ParijataRaidTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChapterSpec five = Chapters.standard().chapter(5);

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    @Test
    void theTreeGrowsOnItsAltarInsideAClosedThornHedgeWithOneGate() {
        Camp map = chapter.altarCamp(five, Treasure.PARIJATA, rival(4), T0);
        Building altar = map.buildings().getFirst();
        assertEquals(BuildingType.TREE_ALTAR, altar.type());
        List<Building> hedge = map.buildings().stream().filter(b -> b.type() == BuildingType.THORN_HEDGE).toList();
        List<Building> gates = map.buildings().stream().filter(b -> b.type() == BuildingType.THORN_GATE).toList();
        assertEquals(19, hedge.size());
        assertEquals(1, gates.size());
        assertEquals(altar.y() + 3, gates.getFirst().y(), "the gate is on the south side");
        Set<String> ring = new HashSet<>();
        hedge.forEach(b -> ring.add(b.x() + "," + b.y()));
        gates.forEach(b -> ring.add(b.x() + "," + b.y()));
        for (int x = altar.x() - 2; x <= altar.x() + 3; x++) {
            for (int y = altar.y() - 2; y <= altar.y() + 3; y++) {
                boolean border = x == altar.x() - 2 || x == altar.x() + 3 || y == altar.y() - 2 || y == altar.y() + 3;
                assertEquals(border, ring.contains(x + "," + y), x + "," + y);
            }
        }
        assertTrue(map.buildings().stream().noneMatch(b -> b.type() == BuildingType.STOCKADE));
    }

    @Test
    void theHedgeIsLighterThanAiravatasStockade() {
        RaidSettings s = RaidSettings.standard();
        assertTrue(s.hitpoints(BuildingType.THORN_HEDGE, 1) < s.hitpoints(BuildingType.STOCKADE, 1));
        assertTrue(s.hitpoints(BuildingType.THORN_GATE, 1) < s.hitpoints(BuildingType.STOCKADE_GATE, 1));
    }

    @Test
    void ramsBreakThroughTheHedgeAndTheWardFallsBehindThem() {
        Camp map = chapter.altarCamp(five, Treasure.PARIJATA, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GAJA_RAM, 2, UnitType.GUARDIAN, 6)));
        double y = map.mapHeight() / 2.0;
        battle.apply(new DropTroops(0, UnitType.GAJA_RAM, 2, 0.5, y));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, y + 1));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, y - 1));

        battle.runTo(RaidSettings.standard().durationTicks());

        assertEquals(EndReason.ALL_DESTROYED, battle.result().reason());
        assertTrue(battle.result().victory());
        assertEquals(100, battle.result().destructionPercent(), "only the altar's ward counts");
        assertTrue(battle.structures().stream().anyMatch(s -> s.type() == BuildingType.THORN_HEDGE && s.destroyed()));
        assertTrue(battle.result().wallsBroken().isEmpty(), "the hedge isn't camp walls");
    }

    @Test
    void theGuardsWaitInsideTheHedge() {
        Camp map = chapter.altarCamp(five, Treasure.PARIJATA, rival(12), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 1)));
        Building altar = map.buildings().getFirst();
        for (Battle.FighterView g : battle.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER).toList()) {
            assertTrue(g.x() > altar.x() - 1 && g.x() < altar.x() + 3 && g.y() > altar.y() - 1 && g.y() < altar.y() + 3,
                    "guard at " + g.x() + "," + g.y());
        }
    }

    @Test
    void aThirdOfEachTypeOfFallenTroopsComesBackRoundedDown() {
        assertEquals(Map.of(UnitType.GUARDIAN, 2, UnitType.SKY_ARCHER, 1),
                TreeReturn.of(Map.of(UnitType.GUARDIAN, 7, UnitType.SKY_ARCHER, 3, UnitType.GAJA_RAM, 2)));
        assertEquals(Map.of(), TreeReturn.of(Map.of(UnitType.GUARDIAN, 2)));
    }

    @Test
    void theDefendersTreeBringsBackAThirdOfItsFallenAndTheRaiderLosesTheRest() {
        // The rival holds the tree; the player's raid on its camp kills its guards.
        Camp rival = rules.withTreasures(rival(9), EnumSet.of(Treasure.PARIJATA), T0);
        Battle battle = raidRules.start(new RaidSetup(3, rival, Map.of(UnitType.GUARDIAN, 9)));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 7));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 8));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 9));
        battle.runTo(RaidSettings.standard().durationTicks());
        RaidResult result = battle.result();

        int fell = result.defenderLosses().getOrDefault(UnitType.DANAVA_WARRIOR, 0);
        assertTrue(fell >= 3, "enough fell to test: " + fell);
        assertEquals(fell / 3, result.defenderReturned().getOrDefault(UnitType.DANAVA_WARRIOR, 0));
        assertTrue(result.attackerReturned().isEmpty(), "the raider doesn't hold the tree");
        Camp after = raidRules.applyToDefender(rival, result, T0);
        assertEquals(9 - fell + fell / 3, after.army().count(UnitType.DANAVA_WARRIOR));
    }

    @Test
    void theRaidersTreeBringsBackAThirdOfItsFallen() {
        // Six guardians against a crowd of warriors: many fall.
        Camp target = rival(40);
        Camp raider = rules.withTreasures(rules.newCamp(Faction.DEVA, T0)
                .withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 6))), EnumSet.of(Treasure.PARIJATA), T0);
        Battle battle = raidRules.start(new RaidSetup(3, target, Map.of(UnitType.GUARDIAN, 6), 0, false,
                AstraPower.ONE, raider.holds(Treasure.PARIJATA)));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 7));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 9));
        battle.runTo(RaidSettings.standard().durationTicks());
        RaidResult result = battle.result();

        int fell = result.attackerLosses().getOrDefault(UnitType.GUARDIAN, 0);
        assertTrue(fell >= 3, "enough fell to test: " + fell);
        assertEquals(fell / 3, result.attackerReturned().getOrDefault(UnitType.GUARDIAN, 0));
        Camp after = raidRules.applyToRaider(raider, result, T0);
        assertEquals(6 - fell + fell / 3, after.army().count(UnitType.GUARDIAN));
    }
}
