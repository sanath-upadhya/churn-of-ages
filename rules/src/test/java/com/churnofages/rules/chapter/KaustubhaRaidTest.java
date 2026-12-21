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
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.AstraPower;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.Battle.EndReason;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Kaustubha gem's raid in chapter five: the seal stones round its altar, and its astra bonus. */
class KaustubhaRaidTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChapterSpec five = Chapters.standard().chapter(5);

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    @Test
    void theGemFloatsOnItsAltarBoundByThreeSealStones() {
        Camp map = chapter.altarCamp(five, Treasure.KAUSTUBHA, rival(4), T0);

        Building altar = map.buildings().getFirst();
        assertEquals(BuildingType.GEM_ALTAR, altar.type());
        List<Building> seals = map.buildings().stream().filter(b -> b.type() == BuildingType.SEAL_STONE).toList();
        assertEquals(ChapterRules.SEAL_STONES, seals.size());
        assertEquals(1 + ChapterRules.SEAL_STONES, map.buildings().size(), "no stockade or snares");
        for (Building seal : seals) {
            assertTrue(seal.x() >= 0 && seal.x() < map.mapWidth() && seal.y() >= 0 && seal.y() < map.mapHeight());
            boolean onAltar = seal.x() >= altar.x() && seal.x() < altar.x() + 2 && seal.y() >= altar.y() && seal.y() < altar.y() + 2;
            assertFalse(onAltar);
        }
        assertEquals(0, map.stock(Resource.GRAIN).amount());
    }

    @Test
    void theTreesRaidInChapterFiveIsStillTheAltar() {
        Camp map = chapter.altarCamp(five, Treasure.PARIJATA, rival(4), T0);
        assertEquals(BuildingType.ALTAR, map.buildings().getFirst().type());
        assertTrue(map.buildings().stream().noneMatch(b -> b.type() == BuildingType.SEAL_STONE));
    }

    @Test
    void breakingEverySealFreesTheGemAndLeavesTheAltarWhole() {
        Camp map = chapter.altarCamp(five, Treasure.KAUSTUBHA, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 9)));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 8));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, map.mapWidth() - 0.5, 8));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, map.mapWidth() / 2.0, map.mapHeight() - 0.5));

        battle.runTo(RaidSettings.standard().durationTicks());

        assertTrue(battle.ended());
        assertEquals(EndReason.ALL_DESTROYED, battle.result().reason());
        assertTrue(battle.result().victory());
        Battle.StructureView altar = battle.structures().stream()
                .filter(s -> s.type() == BuildingType.GEM_ALTAR).findFirst().orElseThrow();
        assertFalse(altar.destroyed());
        assertEquals(altar.maxHp(), altar.hp(), 1e-9, "the gem's altar can't be harmed");
    }

    @Test
    void breakingTwoSealsOfThreeIsNotEnough() {
        Camp map = chapter.altarCamp(five, Treasure.KAUSTUBHA, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 3)));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, map.mapHeight() / 2.0));

        while (!battle.ended() && battle.destructionPercent() < 66) {
            battle.step();
        }
        battle.apply(new com.churnofages.rules.raid.RaidInput.Retreat(battle.tick()));
        battle.step();

        assertTrue(battle.ended());
        assertEquals(66, battle.result().destructionPercent());
        assertFalse(battle.result().victory());
    }

    @Test
    void wearingTheGemHalvesTheRechargeAndTheTapasForEachExtraBlast() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Camp withGem = rules.withTreasures(camp, java.util.EnumSet.of(Treasure.KAUSTUBHA), T0);

        AstraPower plain = raidRules.astraPower(camp);
        AstraPower gem = raidRules.astraPower(withGem);

        assertFalse(plain.gem());
        assertTrue(gem.gem());
        assertEquals(AstraPower.RECHARGE_TICKS / 2, gem.rechargeTicks());
        assertEquals(AstraPower.TAPAS_PER_EXTRA / 2, gem.tapasPerExtra());
        assertEquals(AstraPower.TAPAS_PER_EXTRA / 2, AstraPower.forTapas(AstraPower.TAPAS_PER_EXTRA / 2, true).tapasFor(2));
        assertEquals(2, AstraPower.forTapas(AstraPower.TAPAS_PER_EXTRA / 2, true).blasts(),
                "half the tapas buys an extra blast with the gem");
        assertEquals(1, AstraPower.forTapas(AstraPower.TAPAS_PER_EXTRA / 2, false).blasts());
    }
}
