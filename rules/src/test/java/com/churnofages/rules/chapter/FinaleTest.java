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
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidSetup;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
}
