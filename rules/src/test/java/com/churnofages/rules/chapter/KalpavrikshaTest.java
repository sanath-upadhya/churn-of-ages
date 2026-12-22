package com.churnofages.rules.chapter;

import com.churnofages.rules.CommandResult;
import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.command.ForgeUpgrade;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.RaiseWalls;
import com.churnofages.rules.command.UpgradeBuilding;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.ForgeLine;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.Tile;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chapter six's treasure: its raid map with the asura fire braziers, and its holder's shorter builds. */
class KalpavrikshaTest {

    private static final Instant T0 = Instant.parse("2026-12-22T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChapterSpec six = Chapters.standard().chapter(6);

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    @Test
    void theTreeGrowsFromAWardedAltarRingedByFourFireBraziers() {
        Camp map = chapter.altarCamp(six, Treasure.KALPAVRIKSHA, rival(20), T0);
        List<Building> altars = map.buildings().stream().filter(b -> b.type() == BuildingType.KALPA_ALTAR).toList();
        assertEquals(1, altars.size());
        assertEquals(4, map.buildings().stream().filter(b -> b.type() == BuildingType.FIRE_BRAZIER).count());
        assertTrue(map.buildings().stream().noneMatch(b -> b.type() == BuildingType.STOCKADE
                || b.type() == BuildingType.THORN_HEDGE), "no ring of stakes or thorns round this tree");
        assertEquals(1_500, RaidSettings.standard().hitpoints(BuildingType.KALPA_ALTAR, 1), 1e-9);
        assertEquals(500, RaidSettings.standard().hitpoints(BuildingType.FIRE_BRAZIER, 1), 1e-9);
    }

    @Test
    void whileABrazierBurnsTheGuardsHeal() {
        Camp map = chapter.altarCamp(six, Treasure.KALPAVRIKSHA, rival(20), T0);
        Set<Tile> everywhere = new HashSet<>();
        for (int x = 0; x < map.mapWidth(); x++) {
            for (int y = 0; y < map.mapHeight(); y++) {
                everywhere.add(new Tile(x, y));
            }
        }
        // The poison wears the guards down; the braziers put back what they can.
        Camp poisoned = map.withPoisoned(everywhere);
        Camp cold = poisoned.withBuildings(poisoned.buildings().stream()
                .filter(b -> b.type() != BuildingType.FIRE_BRAZIER).toList());
        Battle fed = raidRules.start(new RaidSetup(5, poisoned, Map.of(UnitType.GUARDIAN, 1)));
        Battle unfed = raidRules.start(new RaidSetup(5, cold, Map.of(UnitType.GUARDIAN, 1)));
        assertTrue(fed.braziersBurning());
        assertFalse(unfed.braziersBurning());
        for (int i = 0; i < 50; i++) {
            fed.step();
            unfed.step();
        }
        double seconds = 50 * RaidSettings.standard().tickSeconds();
        double fedHp = guardHp(fed);
        double unfedHp = guardHp(unfed);
        double poison = RaidSettings.standard().poisonDamagePerSecond();
        long guards = fed.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER).count();
        assertEquals(10, guards, "half the rival's 20 warriors guard the tree");
        assertEquals(guards * Math.min(Battle.BRAZIER_HEAL_PER_SECOND, poison) * seconds, fedHp - unfedHp, 1e-6,
                "each guard gets back up to 8 hitpoints a second while a brazier burns");
    }

    @Test
    void onlyBreakingTheWardWinsTheTree() {
        Camp map = chapter.altarCamp(six, Treasure.KALPAVRIKSHA, rival(0), T0);
        Camp bare = map.withBuildings(map.buildings().stream().filter(b -> b.type() == BuildingType.FIRE_BRAZIER).toList());
        Battle braziersOnly = raidRules.start(new RaidSetup(1, bare, Map.of(UnitType.GUARDIAN, 1)));
        assertFalse(braziersOnly.ended());

        Battle raid = raidRules.start(new RaidSetup(1, map, Map.of(UnitType.SKY_ARCHER, 40)));
        while (!raid.ended() && raid.tick() < RaidSettings.standard().durationTicks()) {
            if (raid.tick() == 0) {
                for (int i = 0; i < 13; i++) {
                    raid.apply(new com.churnofages.rules.raid.RaidInput.DropTroops(0, UnitType.SKY_ARCHER, 3, 0.5, 2 + i));
                }
            }
            raid.step();
        }
        assertTrue(raid.ended());
        boolean altarDown = raid.structures().stream()
                .anyMatch(s -> s.type() == BuildingType.KALPA_ALTAR && s.hp() == 0);
        assertEquals(altarDown, raid.result().victory(), "the raid is won exactly when the ward breaks");
        assertTrue(raid.result().victory(), "forty archers break the ward");
        assertTrue(raid.result().destructionPercent() < 100, "with braziers still standing");
    }

    private static double guardHp(Battle battle) {
        return battle.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER && !f.champion())
                .mapToDouble(Battle.FighterView::hp).sum();
    }

    // ---------------------------------------------------------------- the holder's shorter builds

    /** A deva camp with a level 3 Sabha, a forge, walls and plenty of everything, holding the tree or not. */
    private Camp camp(boolean holdsTree) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Building sabha = camp.sabha();
        List<Building> buildings = List.of(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null),
                new Building("f1", BuildingType.FORGE, 2, 2, 3, null),
                new Building("w1", BuildingType.WALL, 20, 2, 1, null),
                new Building("w2", BuildingType.WALL, 21, 2, 1, null),
                new Building("t1", BuildingType.TIMBER_YARD, 2, 12, 1, null));
        Map<Resource, ResourceStock> rich = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            rich.put(r, new ResourceStock(20_000, 0, T0));
        }
        Camp ready = camp.withBuildings(buildings).withResources(rich).withBuilders(3);
        return holdsTree ? ready.withTreasures(Set.of(Treasure.KALPAVRIKSHA)) : ready;
    }

    private Duration took(CommandResult result, String id) {
        return Duration.between(T0, result.camp().building(id).orElseThrow().upgradeFinishesAt());
    }

    @Test
    void theTreesHolderBuildsUpgradesRaisesAndForgesAQuarterFaster() {
        assertEquals(25, Treasure.KALPAVRIKSHA.buildTimeCutPercent());
        CommandResult plainUp = rules.apply(camp(false), new UpgradeBuilding("t1"), T0);
        CommandResult quickUp = rules.apply(camp(true), new UpgradeBuilding("t1"), T0);
        assertEquals(took(plainUp, "t1").multipliedBy(3).dividedBy(4), took(quickUp, "t1"));

        CommandResult plainPlace = rules.apply(camp(false), new PlaceBuilding(BuildingType.ORE_PIT, 6, 12), T0);
        CommandResult quickPlace = rules.apply(camp(true), new PlaceBuilding(BuildingType.ORE_PIT, 6, 12), T0);
        String pit = plainPlace.camp().buildings().getLast().id();
        assertEquals(Duration.ofMinutes(10), took(plainPlace, pit));
        assertEquals(Duration.ofMinutes(7).plusSeconds(30), took(quickPlace, pit));

        CommandResult plainRaise = rules.apply(camp(false), new RaiseWalls(1), T0);
        CommandResult quickRaise = rules.apply(camp(true), new RaiseWalls(1), T0);
        assertEquals(took(plainRaise, "w1").multipliedBy(3).dividedBy(4), took(quickRaise, "w1"));

        CommandResult plainForge = rules.apply(camp(false), new ForgeUpgrade(ForgeLine.ARMOR), T0);
        CommandResult quickForge = rules.apply(camp(true), new ForgeUpgrade(ForgeLine.ARMOR), T0);
        assertEquals(T0.plus(Duration.ofMinutes(10)), plainForge.camp().army().forge().jobFinishesAt());
        assertEquals(T0.plus(Duration.ofMinutes(7).plusSeconds(30)), quickForge.camp().army().forge().jobFinishesAt());
    }
}
