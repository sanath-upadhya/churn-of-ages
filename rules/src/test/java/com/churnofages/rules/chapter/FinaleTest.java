package com.churnofages.rules.chapter;

import com.churnofages.rules.RuleViolation;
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
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidSetup;
import com.churnofages.rules.rival.Difficulty;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The finale's countdown: one fixed clock from the amrita rising, whoever holds it at the end keeps it. */
class FinaleTest {

    private static final Instant T0 = Instant.parse("2026-12-22T00:00:00Z");
    private static final Instant ROSE = T0.plus(Duration.ofHours(3));
    private static final Instant ENDS = ROSE.plus(Duration.ofMinutes(60));
    private static final long SEED = 7;

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChapterSpec seven = Chapters.standard().chapter(7);
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());

    private Churn churnRisen(Faction firstRaid) {
        Churn c = churnRules.newChurn(T0);
        return new Churn(ChurnCatalog.METER_FULL, ChurnCatalog.METER_FULL, c.asOf(), c.sides(),
                List.of(new RisenTreasure(Treasure.AMRITA, ROSE, 900, 600, firstRaid)));
    }

    private Camp player(int guardians) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        return rules.settle(camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, guardians))), T0).camp();
    }

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    private Advance advance(TreasureState s, Faction firstRaid, Camp rival, Camp player, Instant now, boolean raidUnderWay) {
        return chapter.advance(seven, s, churnRisen(firstRaid), rival, SEED, player, now, raidUnderWay);
    }

    @Test
    void theFinaleHasASixtyMinuteCountdown() {
        assertTrue(seven.settings().hasCountdown());
        assertEquals(Duration.ofMinutes(60), seven.settings().countdown());
        assertFalse(Chapters.standard().chapter(6).settings().hasCountdown());
    }

    @Test
    void claimingTheAmritaHoldsItToTheCountdownsEndNotForAFreshHour() {
        TreasureState risen = advance(TreasureState.NOT_RISEN, Faction.DEVA, rival(0), player(0), ROSE, false).state();
        assertEquals(ENDS, risen.countdownEndsAt(seven.settings()));
        TreasureState early = chapter.claim(seven, risen, true, ROSE.plus(Duration.ofMinutes(4)));
        assertEquals(ENDS, early.holdEndsAt());
        assertEquals(ROSE.plus(Duration.ofMinutes(9)), early.nextRivalRaidAt());
    }

    @Test
    void holdingTheAmritaWhenTheCountdownEndsWinsTheCampaign() {
        TreasureState risen = advance(TreasureState.NOT_RISEN, Faction.DEVA, rival(0), player(0), ROSE, false).state();
        TreasureState held = chapter.claim(seven, risen, true, ROSE.plus(Duration.ofMinutes(10)));
        Advance before = advance(held, Faction.DEVA, rival(0), player(0), ENDS.minusSeconds(1), false);
        assertFalse(before.state().won());
        Advance after = advance(held, Faction.DEVA, rival(0), player(0), ENDS.plusSeconds(1), false);
        assertTrue(after.state().won());
        assertTrue(after.state().playerHolds());
        assertEquals(ENDS, after.state().wonAt());
    }

    @Test
    void theRivalHoldingTheAmritaWhenTheCountdownEndsWinsIt() {
        TreasureState rivalHas = advance(TreasureState.NOT_RISEN, Faction.ASURA, rival(4), player(0), ROSE, false).state();
        assertEquals(Holder.RIVAL, rivalHas.holder());
        Advance before = advance(rivalHas, Faction.ASURA, rival(4), player(0), ENDS.minusSeconds(1), false);
        assertFalse(before.state().won());
        Advance after = advance(rivalHas, Faction.ASURA, rival(4), player(0), ENDS.plusSeconds(1), false);
        assertTrue(after.state().won());
        assertTrue(after.state().rivalHolds());
        assertEquals(ENDS, after.state().wonAt());
        assertTrue(after.rivalCamp().holds(Treasure.AMRITA));
    }

    @Test
    void aRaidUnderWayAtZeroPlaysOutFirstAndCanStillWinIt() {
        TreasureState rivalHas = advance(TreasureState.NOT_RISEN, Faction.ASURA, rival(4), player(0), ROSE, false).state();
        Advance during = advance(rivalHas, Faction.ASURA, rival(4), player(0), ENDS.plusSeconds(30), true);
        assertFalse(during.state().won(), "the countdown waits for the player's raid");
        Instant landed = ENDS.plusSeconds(90);
        TreasureState taken = chapter.claim(seven, during.state(), false, landed);
        assertTrue(taken.playerHolds());
        Advance after = advance(taken, Faction.ASURA, rival(0), player(0), landed.plusSeconds(5), false);
        assertTrue(after.state().won());
        assertTrue(after.state().playerHolds());
        assertEquals(landed, after.state().wonAt());
    }

    @Test
    void theRivalRaidsForItEveryEightMinutes() {
        TreasureState risen = advance(TreasureState.NOT_RISEN, Faction.DEVA, rival(0), player(0), ROSE, false).state();
        Instant claimed = ROSE.plus(Duration.ofMinutes(2));
        TreasureState held = chapter.claim(seven, risen, true, claimed);
        // A weak rival raids once (its first raid always goes), loses, and waits 8 minutes to weigh the next.
        Advance a = advance(held, Faction.DEVA, rival(2), player(15), claimed.plus(Duration.ofMinutes(6)), false);
        assertEquals(1, a.raids().size());
        assertFalse(a.raids().getFirst().tookTreasure());
        assertEquals(claimed.plus(Duration.ofMinutes(13)), a.state().nextRivalRaidAt());
    }

    @Test
    void lootRaidsStopOnceTheAmritaRises() {
        TreasureState risen = advance(TreasureState.NOT_RISEN, Faction.ASURA, rival(20), player(0), ROSE, false).state();
        ChapterProgress progress = new ChapterProgress(7, Map.of(Treasure.AMRITA, risen), ROSE.minusSeconds(60), 0, null);
        ChapterRules.LootRaids loot = chapter.lootRaids(seven, progress, rival(20), SEED, player(0),
                ROSE.plus(Duration.ofMinutes(55)));
        // The raid due a minute before it rose still goes; none after.
        assertEquals(1, loot.raids().size());
        assertEquals(ROSE.minusSeconds(60), loot.raids().getFirst().at());
        assertNull(chapter.raidWarning(seven, loot.progress(), rival(20), player(0), ROSE.plus(Duration.ofMinutes(55))));
    }

    @Test
    void theAmritaWaitsOnAWardedAltarInsideTheStockadeGuardedByDurjaya() {
        Camp map = chapter.altarCamp(seven, Treasure.AMRITA, rival(10), T0);
        Building altar = map.buildings().stream().filter(b -> b.type() == BuildingType.AMRITA_ALTAR).findFirst().orElseThrow();
        assertEquals("amrita-altar", altar.id());
        assertEquals(19, map.buildings().stream().filter(b -> b.type() == BuildingType.STOCKADE).count());
        assertEquals(1, map.buildings().stream().filter(b -> b.type() == BuildingType.STOCKADE_GATE).count());
        // 60% of the rival's army guards it.
        assertEquals(6, map.army().count(UnitType.DANAVA_WARRIOR));
        assertEquals(2_000, raidRules.settings().hitpoints(BuildingType.AMRITA_ALTAR, 1), 1e-9);

        Battle battle = raidRules.start(new RaidSetup(3, map, Map.of(UnitType.GUARDIAN, 5), 0, true));
        assertTrue(battle.fighters().stream().anyMatch(f -> f.id().equals(Battle.GUARD_CHAMPION_ID)),
                "Durjaya stands guard at the altar");
    }

    private Camp withTower(Camp camp, int level) {
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.add(new Building("tower", BuildingType.WATCHTOWER, 2, 2, level, null));
        return camp.withBuildings(buildings);
    }

    private TreasureState heldFrom(Instant claimed) {
        TreasureState risen = advance(TreasureState.NOT_RISEN, Faction.DEVA, rival(0), player(0), ROSE, false).state();
        return chapter.claim(seven, risen, true, claimed);
    }

    private Advance withDifficulty(TreasureState s, Camp player, Instant now, Difficulty difficulty) {
        return chapter.advance(seven, s, churnRisen(Faction.DEVA), rival(0), SEED, player, now, false, false, difficulty);
    }

    @Test
    void svarbhanuComesWithFifteenMinutesLeftAndANormalWatchtowerAtLevelTwoCatchesHim() {
        TreasureState held = heldFrom(ROSE.plus(Duration.ofMinutes(5)));
        Instant comes = ENDS.minus(Duration.ofMinutes(15));
        assertEquals(comes, held.disguiseDueAt(seven.settings()));
        Advance before = withDifficulty(held, withTower(player(0), 2), comes.minusSeconds(1), Difficulty.NORMAL);
        assertEquals(FinaleMoves.Disguise.NOT_YET, before.state().finale().disguise());
        Advance caught = withDifficulty(held, withTower(player(0), 2), comes.plusSeconds(1), Difficulty.NORMAL);
        assertEquals(FinaleMoves.Disguise.CAUGHT, caught.state().finale().disguise());
        assertEquals(comes, caught.state().finale().disguiseAt());
        assertTrue(caught.state().playerHolds());
        // He comes only once.
        assertNull(caught.state().disguiseDueAt(seven.settings()));
        Advance later = withDifficulty(caught.state(), player(0), ENDS.plusSeconds(1), Difficulty.NORMAL);
        assertTrue(later.state().won());
        assertTrue(later.state().playerHolds());
    }

    @Test
    void aWatchtowerTooLowForTheDifficultyLetsHimWalkOffWithTheAmrita() {
        TreasureState held = heldFrom(ROSE.plus(Duration.ofMinutes(5)));
        Instant comes = ENDS.minus(Duration.ofMinutes(15));
        Advance missed = withDifficulty(held, withTower(player(0), 2), comes.plusSeconds(1), Difficulty.HARD);
        assertEquals(FinaleMoves.Disguise.MISSED, missed.state().finale().disguise());
        assertEquals(Holder.RIVAL, missed.state().holder());
        assertEquals(comes, missed.state().heldSince());
        assertTrue(missed.raids().isEmpty(), "no battle");
        assertTrue(missed.rivalCamp().holds(Treasure.AMRITA));
        // With no tower at all he gets past on easy too.
        Advance none = withDifficulty(held, player(0), comes.plusSeconds(1), Difficulty.EASY);
        assertEquals(FinaleMoves.Disguise.MISSED, none.state().finale().disguise());
        // Taking it back keeps the record that he came.
        TreasureState back = chapter.claim(seven, missed.state(), false, comes.plus(Duration.ofMinutes(3)));
        assertTrue(back.playerHolds());
        assertEquals(FinaleMoves.Disguise.MISSED, back.finale().disguise());
        assertNull(back.disguiseDueAt(seven.settings()));
    }

    @Test
    void takingTheAmritaLateBringsHimAtOnceAndOnlyInTheFinale() {
        Instant claimed = ENDS.minus(Duration.ofMinutes(5));
        TreasureState held = heldFrom(claimed);
        assertEquals(claimed, held.disguiseDueAt(seven.settings()));
        assertEquals(1, FinaleMoves.disguiseStrength(Difficulty.EASY));
        assertEquals(2, FinaleMoves.disguiseStrength(Difficulty.NORMAL));
        assertEquals(3, FinaleMoves.disguiseStrength(Difficulty.HARD));
        // Without a difficulty (other callers) he never comes.
        Advance plain = advance(held, Faction.DEVA, rival(0), player(0), claimed.plusSeconds(10), false);
        assertEquals(FinaleMoves.Disguise.NOT_YET, plain.state().finale().disguise());
    }

    @Test
    void mohiniCanBeCalledOnceWhileTheRivalHoldsTheAmritaAndHerSpellLastsTenMinutes() {
        TreasureState rivalHas = advance(TreasureState.NOT_RISEN, Faction.ASURA, rival(4), player(0), ROSE, false).state();
        Instant called = ROSE.plus(Duration.ofMinutes(20));
        TreasureState spell = chapter.callMohini(seven, rivalHas, called);
        assertEquals(called, spell.finale().mohiniAt());
        assertTrue(spell.spellOn(called.plus(Duration.ofMinutes(9))));
        assertFalse(spell.spellOn(called.plus(Duration.ofMinutes(10))));
        RuleViolation twice = assertThrows(RuleViolation.class, () -> chapter.callMohini(seven, spell, called.plusSeconds(5)));
        assertEquals(RuleViolation.Reason.MOHINI_USED, twice.reason());
        // Taking the amrita back ends the spell early.
        TreasureState taken = chapter.claim(seven, spell, false, called.plus(Duration.ofMinutes(3)));
        assertFalse(taken.spellOn(called.plus(Duration.ofMinutes(4))));
        assertEquals(called, taken.finale().mohiniAt());
    }

    @Test
    void mohiniIsOnlyForTheFinaleWhileTheAsurasHoldThePot() {
        TreasureState held = heldFrom(ROSE.plus(Duration.ofMinutes(5)));
        RuleViolation mine = assertThrows(RuleViolation.class, () -> chapter.callMohini(seven, held, ROSE.plus(Duration.ofMinutes(6))));
        assertEquals(RuleViolation.Reason.NO_MOHINI, mine.reason());
        assertThrows(RuleViolation.class, () -> chapter.callMohini(Chapters.standard().chapter(6), held, ROSE));
    }

    @Test
    void underTheSpellHalfOfEachKindOfTroopSitsOut() {
        Camp camp = rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(
                Map.of(UnitType.DANAVA_WARRIOR, 9, UnitType.DAITYA_SLINGER, 4)));
        Camp awake = chapter.spellbound(camp);
        assertEquals(5, awake.army().count(UnitType.DANAVA_WARRIOR));
        assertEquals(2, awake.army().count(UnitType.DAITYA_SLINGER));
    }

    private Churn churnWithKalpavriksha() {
        Churn c = churnRisen(Faction.ASURA);
        List<RisenTreasure> risen = new ArrayList<>();
        risen.add(new RisenTreasure(Treasure.KALPAVRIKSHA, T0, 900, 600, Faction.DEVA));
        risen.addAll(c.risen());
        return new Churn(c.progress(), c.limit(), c.asOf(), c.sides(), risen);
    }

    @Test
    void tryingTheFinaleAgainPutsTheMeterBackAndKeepsTheCamps() {
        Advance won = advance(advance(TreasureState.NOT_RISEN, Faction.ASURA, rival(4), player(0), ROSE, false).state(),
                Faction.ASURA, rival(4), player(0), ENDS.plusSeconds(1), false);
        TreasureState lost = won.state().svarbhanu(true, ENDS.minusSeconds(60));
        ChapterProgress progress = new ChapterProgress(7, Map.of(Treasure.AMRITA, lost));
        Instant now = ENDS.plus(Duration.ofMinutes(5));

        ChapterRules.Retry retry = chapter.retryFinale(seven, progress, churnWithKalpavriksha(), won.rivalCamp(), now);

        assertEquals(TreasureState.NOT_RISEN, retry.progress().state(Treasure.AMRITA));
        assertEquals(Treasure.KALPAVRIKSHA.points(), retry.churn().progress());
        assertFalse(retry.churn().hasRisen(Treasure.AMRITA));
        assertTrue(retry.churn().hasRisen(Treasure.KALPAVRIKSHA));
        assertEquals(now, retry.churn().asOf());
        assertFalse(retry.rivalCamp().holds(Treasure.AMRITA));
        assertEquals(won.rivalCamp().army(), retry.rivalCamp().army());
    }

    @Test
    void theFinaleCanBeTriedAgainOnlyOnceTheAsurasWonIt() {
        TreasureState rivalHas = advance(TreasureState.NOT_RISEN, Faction.ASURA, rival(4), player(0), ROSE, false).state();
        ChapterProgress running = new ChapterProgress(7, Map.of(Treasure.AMRITA, rivalHas));
        RuleViolation e = assertThrows(RuleViolation.class,
                () -> chapter.retryFinale(seven, running, churnWithKalpavriksha(), rival(4), ROSE.plusSeconds(60)));
        assertEquals(RuleViolation.Reason.NO_RETRY, e.reason());
        TreasureState risen = advance(TreasureState.NOT_RISEN, Faction.DEVA, rival(0), player(0), ROSE, false).state();
        TreasureState youHold = chapter.claim(seven, risen, true, ROSE.plus(Duration.ofMinutes(10)));
        TreasureState over = advance(youHold, Faction.DEVA, rival(0), player(0), ENDS.plusSeconds(1), false).state();
        assertTrue(over.won() && over.playerHolds());
        ChapterProgress won = new ChapterProgress(7, Map.of(Treasure.AMRITA, over));
        assertThrows(RuleViolation.class,
                () -> chapter.retryFinale(seven, won, churnWithKalpavriksha(), rival(0), ENDS.plusSeconds(60)));
    }
}
