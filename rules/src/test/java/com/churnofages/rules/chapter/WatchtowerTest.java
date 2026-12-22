package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.catalog.Watchtower;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class WatchtowerTest {

    private static final Instant T0 = Instant.parse("2026-12-22T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final ChapterRules chapter = new ChapterRules(rules, new RaidRules(rules, RaidSettings.standard()));
    private final ChapterSpec six = Chapters.standard().chapter(6);

    private Camp player(int towerLevel, boolean building) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        if (towerLevel > 0 || building) {
            buildings.add(new Building("tower", BuildingType.WATCHTOWER, 12, 12, towerLevel,
                    building ? T0.plus(Duration.ofMinutes(10)) : null));
        }
        return camp.withBuildings(buildings).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 2)));
    }

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    private ChapterProgress lootRaidIn(Duration in) {
        return new ChapterProgress(6, Map.of()).withLootRaids(T0.plus(in), 0);
    }

    @Test
    void eachLevelOfTowerSeesFurtherAhead() {
        Watchtower tower = Watchtower.standard();
        assertEquals(Duration.ZERO, tower.warning(0));
        assertEquals(Duration.ofMinutes(2), tower.warning(1));
        assertEquals(Duration.ofMinutes(4), tower.warning(2));
        assertEquals(Duration.ofMinutes(6), tower.warning(3));
    }

    @Test
    void theWatchtowerNeedsALevelTwoSabhaAndOnlyOneStands() {
        var spec = rules.catalog().spec(BuildingType.WATCHTOWER);
        assertEquals(List.of(0, 1, 1), spec.maxCountBySabhaLevel());
        assertEquals(2, spec.width());
        assertEquals(Duration.ofMinutes(35), spec.level(3).buildTime());
    }

    @Test
    void withoutAFinishedTowerNoRaidIsSeenComing() {
        ChapterProgress soon = lootRaidIn(Duration.ofMinutes(1));
        assertNull(chapter.raidWarning(six, soon, rival(30), player(0, false), T0));
        assertNull(chapter.raidWarning(six, soon, rival(30), player(0, true), T0), "a tower still going up sees nothing");
    }

    @Test
    void aTowerWarnsOfALootRaidWithinItsReach() {
        RaidWarning seen = chapter.raidWarning(six, lootRaidIn(Duration.ofMinutes(3)), rival(30), player(2, false), T0);
        assertNotNull(seen);
        assertEquals(T0.plus(Duration.ofMinutes(3)), seen.at());
        assertEquals(RaidWarning.Kind.LOOT, seen.kind());
        assertEquals(21, seen.troops(), "the rival sends its raid share, 70% of its 30 warriors");
        assertNull(seen.treasure());

        assertNull(chapter.raidWarning(six, lootRaidIn(Duration.ofMinutes(3)), rival(30), player(1, false), T0),
                "a level 1 tower sees only two minutes ahead");
    }

    @Test
    void noWarningForARaidTheRivalIsTooWeakToMake() {
        assertNull(chapter.raidWarning(six, lootRaidIn(Duration.ofMinutes(1)), rival(0), player(3, false), T0));
    }

    @Test
    void whileYouHoldTheTreeTheTowerWarnsOfTheRaidToTakeItBack() {
        TreasureState held = new TreasureState(T0, TreasureState.Holder.PLAYER, true, T0, T0,
                T0.plus(Duration.ofMinutes(45)), T0.plus(Duration.ofMinutes(5)), 0, 0, null);
        ChapterProgress holding = lootRaidIn(Duration.ofMinutes(1)).with(Treasure.KALPAVRIKSHA, held);
        RaidWarning seen = chapter.raidWarning(six, holding, rival(4), player(3, false), T0);
        assertNotNull(seen);
        assertEquals(RaidWarning.Kind.TREASURE, seen.kind());
        assertEquals(Treasure.KALPAVRIKSHA, seen.treasure());
        assertEquals(T0.plus(Duration.ofMinutes(5)), seen.at(), "the loot raid is skipped while you hold it");
    }
}
