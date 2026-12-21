package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.chapter.ChapterRules.Advance;
import com.churnofages.rules.chapter.TreasureState.Holder;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.churn.RisenTreasure;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.rival.RivalDirector;
import com.churnofages.rules.rival.RivalPacing;
import com.churnofages.rules.rival.Difficulty;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chapter five: the Kaustubha gem rises first and locks when the Parijata tree rises. */
class ChapterFiveTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");
    private static final Instant GEM = T0.plus(Duration.ofHours(2));
    private static final Instant TREE = GEM.plus(Duration.ofHours(1));
    private static final long SEED = 7;

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());
    private final ChapterSpec five = Chapters.standard().chapter(5);

    private Churn churn(boolean treeRisen) {
        Churn c = churnRules.newChurn(T0).withLimit(Treasure.PARIJATA.points());
        List<RisenTreasure> risen = new ArrayList<>();
        risen.add(new RisenTreasure(Treasure.KAUSTUBHA, GEM, 900, 600, Faction.DEVA));
        if (treeRisen) {
            risen.add(new RisenTreasure(Treasure.PARIJATA, TREE, 900, 600, Faction.DEVA));
        }
        return new Churn(c.progress(), c.limit(), c.asOf(), c.sides(), risen);
    }

    private Camp player(int guardians) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        return rules.settle(camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, guardians))), T0).camp();
    }

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    @Test
    void chapterFiveRaisesTheGemFirstAndEndsOnTheTree() {
        assertEquals(5, five.number());
        assertEquals(Treasure.PARIJATA, five.treasure());
        assertEquals(Treasure.KAUSTUBHA, five.sideTreasure());
        assertEquals(Treasure.KAUSTUBHA, five.active(ChapterProgress.START));
        assertEquals(five, Chapters.standard().withSide(Treasure.KAUSTUBHA).orElseThrow());
        assertFalse(five.settings().stockade());
        assertTrue(five.settings().asuraChampion());
    }

    @Test
    void aSideTreasureMustRiseBeforeItsChaptersOwn() {
        ChapterSettings s = ChapterSettings.chapterFive();
        assertThrows(IllegalArgumentException.class,
                () -> new ChapterSpec(5, "x", Treasure.KAUSTUBHA, Treasure.PARIJATA, 2, s));
        assertThrows(IllegalArgumentException.class,
                () -> new ChapterSpec(5, "x", Treasure.PARIJATA, Treasure.HALAHALA, 2, s));
    }

    @Test
    void theGemWaitsAtTheAltarAndHasNoHoldTimerOnceClaimed() {
        Advance a = chapter.advanceSide(five, TreasureState.NOT_RISEN, churn(false), rival(0), SEED, player(0), GEM, false);
        assertEquals(Holder.ALTAR, a.state().holder());
        assertTrue(a.state().playerWindow());

        TreasureState claimed = chapter.claim(five, Treasure.KAUSTUBHA, a.state(), true, GEM.plusSeconds(60));
        assertEquals(Holder.PLAYER, claimed.holder());
        assertNull(claimed.holdEndsAt(), "the gem has no hold timer");

        // Hours later, with no tree yet, it is still the player's and still being fought over.
        Advance later = chapter.advanceSide(five, claimed, churn(false), rival(0), SEED, player(10), GEM.plus(Duration.ofHours(5)), false);
        assertTrue(later.state().playerHolds());
        assertFalse(later.state().won());
    }

    @Test
    void theGemLocksToItsHolderWhenTheTreeRises() {
        TreasureState rose = chapter.advanceSide(five, TreasureState.NOT_RISEN, churn(false), rival(0), SEED, player(0), GEM, false).state();
        TreasureState claimed = chapter.claim(five, Treasure.KAUSTUBHA, rose, true, GEM.plusSeconds(60));

        Advance locked = chapter.advanceSide(five, claimed, churn(true), rival(0), SEED, player(30), TREE.plusSeconds(5), false);
        assertTrue(locked.state().won());
        assertTrue(locked.state().playerHolds());
        assertEquals(TREE, locked.state().wonAt());

        ChapterProgress progress = new ChapterProgress(5, Map.of(Treasure.KAUSTUBHA, locked.state()));
        assertEquals(Treasure.PARIJATA, five.active(progress));
        // Raids can't claim a locked gem.
        assertEquals(locked.state(), chapter.claim(five, Treasure.KAUSTUBHA, locked.state(), false, TREE.plusSeconds(60)));
    }

    @Test
    void aGemStillWaitingAtTheAltarWhenTheTreeRisesGoesToTheRival() {
        TreasureState rose = chapter.advanceSide(five, TreasureState.NOT_RISEN, churn(false), rival(0), SEED, player(0), GEM, false).state();
        // The tree rises inside the player's altar window.
        Churn quick = new Churn(0, Treasure.PARIJATA.points(), T0, churnRules.newChurn(T0).sides(), List.of(
                new RisenTreasure(Treasure.KAUSTUBHA, GEM, 900, 600, Faction.DEVA),
                new RisenTreasure(Treasure.PARIJATA, GEM.plusSeconds(300), 900, 600, Faction.DEVA)));
        Advance a = chapter.advanceSide(five, rose, quick, rival(0), SEED, player(0), GEM.plusSeconds(400), false);
        assertTrue(a.state().won());
        assertTrue(a.state().rivalHolds());
        assertTrue(a.rivalCamp().holds(Treasure.KAUSTUBHA));
    }

    @Test
    void onceYouKeepTheGemTheRivalKeepsTheTreeIfItHoldsItToTheEndOfTheHold() {
        // The rival had the tree's window, so it took the tree home when it rose.
        Churn c = new Churn(0, Treasure.PARIJATA.points(), T0, churnRules.newChurn(T0).sides(), List.of(
                new RisenTreasure(Treasure.KAUSTUBHA, GEM, 900, 600, Faction.DEVA),
                new RisenTreasure(Treasure.PARIJATA, TREE, 300, 900, Faction.ASURA)));
        Advance rose = chapter.advance(five, TreasureState.NOT_RISEN, c, rival(0), SEED, player(0), TREE.plusSeconds(1), false, true);
        assertTrue(rose.state().rivalHolds());
        assertEquals(TREE.plus(Duration.ofMinutes(45)), rose.state().rivalKeepsAt(five.settings().holdToWin()));

        Advance before = chapter.advance(five, rose.state(), c, rose.rivalCamp(), SEED, player(0), TREE.plus(Duration.ofMinutes(44)), false, true);
        assertFalse(before.state().won());

        Advance kept = chapter.advance(five, rose.state(), c, rose.rivalCamp(), SEED, player(0), TREE.plus(Duration.ofMinutes(46)), false, true);
        assertTrue(kept.state().won());
        assertTrue(kept.state().rivalHolds());
        assertEquals(TREE.plus(Duration.ofMinutes(45)), kept.state().wonAt());

        // Without the gem, the rival's hold never ends the chapter: the player has to take the tree.
        Advance never = chapter.advance(five, rose.state(), c, rose.rivalCamp(), SEED, player(0), TREE.plus(Duration.ofHours(9)), false, false);
        assertFalse(never.state().won());
    }

    @Test
    void theTreeIsHeldToTheEndOfItsHoldLikeAnyChapterTreasure() {
        Churn c = churn(true);
        TreasureState rose = chapter.advance(five, TreasureState.NOT_RISEN, c, rival(0), SEED, player(0), TREE, false).state();
        TreasureState claimed = chapter.claim(five, Treasure.PARIJATA, rose, true, TREE.plusSeconds(60));
        assertEquals(TREE.plusSeconds(60).plus(Duration.ofMinutes(45)), claimed.holdEndsAt());
        Advance won = chapter.advance(five, claimed, c, rival(0), SEED, player(40), TREE.plus(Duration.ofHours(2)), false);
        assertTrue(won.state().won());
        assertTrue(won.state().playerHolds());
    }

    @Test
    void theRivalSprintsBeforeTheGemAsWellAsBeforeTheTree() {
        RivalDirector director = new RivalDirector(rules, churnRules);
        RivalPacing pacing = RivalPacing.standard(Difficulty.NORMAL).forChapter(5);
        Churn c = churnRules.newChurn(T0).withLimit(Treasure.PARIJATA.points());
        List<RisenTreasure> before = List.of(new RisenTreasure(Treasure.AIRAVATA, T0, 1, 1, Faction.DEVA));
        assertTrue(director.sprinting(new Churn(6_700, c.limit(), T0, c.sides(), before), pacing), "close to the gem at 70%");
        assertFalse(director.sprinting(new Churn(6_000, c.limit(), T0, c.sides(), before), pacing));
        List<RisenTreasure> gem = List.of(new RisenTreasure(Treasure.KAUSTUBHA, T0, 1, 1, Faction.DEVA));
        assertTrue(director.sprinting(new Churn(7_200, c.limit(), T0, c.sides(), gem), pacing), "close to the tree at 75%");
    }
}
