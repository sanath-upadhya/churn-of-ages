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
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.Battle.EndReason;
import com.churnofages.rules.raid.RaidInput.DropChampion;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChapterRulesTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");
    private static final Instant ROSE = T0.plus(Duration.ofHours(3));
    private static final long SEED = 42;

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterSettings settings = ChapterSettings.standard();
    private final ChapterSpec one = new ChapterSpec(1, "The wish-granting cow", Treasure.KAMADHENU, 1, settings);
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());

    private Churn churnBefore() {
        return churnRules.newChurn(T0);
    }

    private Churn churnRisen(Faction firstRaid) {
        Churn c = churnRules.newChurn(T0);
        return new Churn(c.progress(), c.limit(), c.asOf(), c.sides(),
                List.of(new RisenTreasure(Treasure.KAMADHENU, ROSE, 900, 600, firstRaid)));
    }

    private Camp player(int guardians) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        return rules.settle(camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, guardians))), T0).camp();
    }

    private Camp rival(int warriors) {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        return camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    private Advance advance(TreasureState state, Churn churn, Camp rival, Camp player, Instant now) {
        return chapter.advance(one, state, churn, rival, SEED, player, now, false);
    }

    private TreasureState risenForPlayer() {
        return advance(TreasureState.NOT_RISEN, churnRisen(Faction.DEVA), rival(0), player(0), ROSE).state();
    }

    // ---------------------------------------------------------------- rising

    @Test
    void nothingHappensUntilTheMeterReachesKamadhenu() {
        Advance a = advance(TreasureState.NOT_RISEN, churnBefore(), rival(4), player(0), ROSE);

        assertEquals(TreasureState.NOT_RISEN, a.state());
        assertFalse(a.changed());
        assertTrue(a.raids().isEmpty());
    }

    @Test
    void whenThePlayerPulledMoreTheAltarIsTheirsToRaidForFifteenMinutes() {
        TreasureState s = risenForPlayer();

        assertEquals(ROSE, s.roseAt());
        assertEquals(Holder.ALTAR, s.holder());
        assertTrue(s.playerWindow());
        assertEquals(ROSE.plus(Duration.ofMinutes(15)), s.windowEndsAt());
        assertTrue(s.altarOpen(ROSE.plus(Duration.ofMinutes(14))));
        assertFalse(s.altarOpen(ROSE.plus(Duration.ofMinutes(15))));
    }

    @Test
    void aTieInPullGivesThePlayerTheWindow() {
        TreasureState s = advance(TreasureState.NOT_RISEN, churnRisen(null), rival(0), player(0), ROSE).state();

        assertEquals(Holder.ALTAR, s.holder());
        assertTrue(s.playerWindow());
    }

    @Test
    void whenTheRivalPulledMoreItTakesKamadhenuHomeAtOnce() {
        Advance a = advance(TreasureState.NOT_RISEN, churnRisen(Faction.ASURA), rival(4), player(0),
                ROSE.plusSeconds(1));

        assertEquals(Holder.RIVAL, a.state().holder());
        assertEquals(ROSE, a.state().heldSince());
        assertFalse(a.state().altarOpen(ROSE));
        assertTrue(a.rivalCamp().holds(Treasure.KAMADHENU));
    }

    // ---------------------------------------------------------------- the altar window

    @Test
    void ifThePlayersWindowClosesUnclaimedTheRivalTakesIt() {
        TreasureState s = risenForPlayer();
        Instant closed = s.windowEndsAt();

        Advance before = advance(s, churnRisen(Faction.DEVA), rival(4), player(0), closed.minusSeconds(1));
        assertEquals(Holder.ALTAR, before.state().holder());
        assertFalse(before.changed());

        Advance after = advance(s, churnRisen(Faction.DEVA), rival(4), player(0), closed.plusSeconds(30));
        assertEquals(Holder.RIVAL, after.state().holder());
        assertEquals(closed, after.state().heldSince());
        assertTrue(after.rivalCamp().holds(Treasure.KAMADHENU));
    }

    @Test
    void anAltarRaidUnderWayKeepsTheWindowOpenUntilItEnds() {
        TreasureState s = risenForPlayer();

        Advance a = chapter.advance(one, s, churnRisen(Faction.DEVA), rival(4), SEED, player(0),
                s.windowEndsAt().plusSeconds(60), true);

        assertEquals(Holder.ALTAR, a.state().holder());
    }

    // ---------------------------------------------------------------- claiming

    @Test
    void winningTheAltarRaidClaimsItAndStartsTheHoldTimer() {
        TreasureState s = risenForPlayer();
        Instant at = ROSE.plus(Duration.ofMinutes(6));

        TreasureState held = chapter.claim(one, s, true, at);

        assertEquals(Holder.PLAYER, held.holder());
        assertEquals(at, held.heldSince());
        assertEquals(at.plus(Duration.ofMinutes(30)), held.holdEndsAt());
        assertEquals(at.plus(Duration.ofMinutes(5)), held.nextRivalRaidAt());
        // A raid on the rival's camp doesn't claim a treasure still at the altar.
        assertSame(s, chapter.claim(one, s, false, at));
    }

    @Test
    void winningARaidOnTheRivalsCampStealsItBack() {
        TreasureState rivalHas = advance(TreasureState.NOT_RISEN, churnRisen(Faction.ASURA), rival(0), player(0),
                ROSE).state();
        Instant at = ROSE.plus(Duration.ofMinutes(20));

        TreasureState held = chapter.claim(one, rivalHas, false, at);

        assertEquals(Holder.PLAYER, held.holder());
        assertEquals(at.plus(Duration.ofMinutes(30)), held.holdEndsAt());
        assertSame(rivalHas, chapter.claim(one, rivalHas, true, at));
    }

    // ---------------------------------------------------------------- holding

    @Test
    void holdingItToTheEndOfTheTimerWinsTheChapter() {
        Instant claimed = ROSE.plus(Duration.ofMinutes(5));
        TreasureState held = chapter.claim(one, risenForPlayer(), true, claimed);

        // The rival has no troops, so it never raids.
        Advance a = advance(held, churnRisen(Faction.DEVA), rival(0), player(0), claimed.plus(Duration.ofHours(2)));

        assertTrue(a.state().won());
        assertEquals(claimed.plus(Duration.ofMinutes(30)), a.state().wonAt());
        assertTrue(a.state().playerHolds());
        assertTrue(a.raids().isEmpty());
        assertFalse(a.rivalCamp().holds(Treasure.KAMADHENU));

        // Once won, nothing more happens, even with an army at the rival's camp.
        Advance later = advance(a.state(), churnRisen(Faction.DEVA), rival(20), player(0),
                claimed.plus(Duration.ofHours(5)));
        assertFalse(later.changed());
        assertTrue(later.raids().isEmpty());
    }

    @Test
    void theRivalRaidsSoonAfterTheClaimAndTakesItFromAnUndefendedCamp() {
        Instant claimed = ROSE.plus(Duration.ofMinutes(5));
        TreasureState held = chapter.claim(one, risenForPlayer(), true, claimed);
        Instant now = claimed.plus(Duration.ofMinutes(6));

        Advance a = advance(held, churnRisen(Faction.DEVA), rival(10), player(0), now);

        assertEquals(1, a.raids().size());
        ChapterRules.RivalRaid raid = a.raids().getFirst();
        assertEquals(claimed.plus(Duration.ofMinutes(5)), raid.at());
        assertTrue(raid.tookTreasure());
        // It brought 70% of its warriors, rounded up.
        assertEquals(7, raid.planned().setup().brought(UnitType.DANAVA_WARRIOR));
        assertEquals(Holder.RIVAL, a.state().holder());
        assertTrue(a.rivalCamp().holds(Treasure.KAMADHENU));
        assertEquals(1, a.state().rivalRaidsLaunched());
    }

    @Test
    void aStrongDefenceHoldsAndTheRivalOnlyComesBackWhenItIsStrongEnough() {
        Instant claimed = ROSE.plus(Duration.ofMinutes(5));
        TreasureState held = chapter.claim(one, risenForPlayer(), true, claimed);

        Advance a = advance(held, churnRisen(Faction.DEVA), rival(3), player(15), claimed.plus(Duration.ofHours(1)));

        // The first raid goes ahead and fails; after that the rival is too weak to try again.
        assertEquals(1, a.raids().size());
        assertFalse(a.raids().getFirst().tookTreasure());
        assertTrue(a.state().won());
        assertTrue(a.rivalCamp().army().count(UnitType.DANAVA_WARRIOR) < 3);
    }

    @Test
    void theRivalsRaidsReplayTheSameFromTheirSeed() {
        Instant claimed = ROSE.plus(Duration.ofMinutes(5));
        TreasureState held = chapter.claim(one, risenForPlayer(), true, claimed);
        Advance a = advance(held, churnRisen(Faction.DEVA), rival(10), player(2), claimed.plus(Duration.ofMinutes(6)));
        RivalRaidPlanner.Planned planned = a.raids().getFirst().planned();

        Battle replayed = raidRules.replay(planned.setup(), planned.inputs(), RaidSettings.standard().durationTicks());

        assertEquals(planned.result(), replayed.result());
    }

    // ---------------------------------------------------------------- the altar raid

    @Test
    void theAltarMapIsTheAltarAloneGuardedByHalfTheRivalsArmy() {
        Camp altar = chapter.altarCamp(one, rival(5), T0);

        assertEquals(1, altar.buildings().size());
        Building b = altar.buildings().getFirst();
        assertEquals(BuildingType.ALTAR, b.type());
        assertEquals(Faction.ASURA, altar.faction());
        assertEquals(3, altar.army().count(UnitType.DANAVA_WARRIOR));
        assertEquals(0, altar.stock(Resource.GRAIN).amount());
    }

    @Test
    void breakingTheAltarsWardWinsTheRaidWithNoLoot() {
        Camp altar = chapter.altarCamp(one, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, altar, Map.of(UnitType.GUARDIAN, 6)));
        double y = altar.mapHeight() / 2.0;
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, y));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, y + 1));
        battle.apply(new DropChampion(0, 0.5, y - 1));

        battle.runTo(RaidSettings.standard().durationTicks());

        assertTrue(battle.ended());
        assertEquals(EndReason.ALL_DESTROYED, battle.result().reason());
        assertTrue(battle.result().victory());
        assertEquals(0, battle.result().lootGrain());
    }

    @Test
    void theHorsesMapIsTheDaisWithThreeSnaresRoundIt() {
        Camp map = chapter.altarCamp(two, rival(4), T0);

        assertEquals(4, map.buildings().size());
        Building dais = map.buildings().getFirst();
        assertEquals(BuildingType.DAIS, dais.type());
        List<Building> snares = map.buildings().stream().filter(b -> b.type() == BuildingType.SNARE).toList();
        assertEquals(3, snares.size());
        for (Building snare : snares) {
            assertTrue(snare.x() >= 0 && snare.x() < map.mapWidth() && snare.y() >= 0 && snare.y() < map.mapHeight());
            boolean onDais = snare.x() >= dais.x() && snare.x() < dais.x() + 3 && snare.y() >= dais.y() && snare.y() < dais.y() + 3;
            assertFalse(onDais);
        }
        assertEquals(2, map.army().count(UnitType.DANAVA_WARRIOR));
        assertEquals(0, map.stock(Resource.GRAIN).amount());
    }

    @Test
    void cuttingEverySnareWinsTheHorseAndLeavesTheDaisWhole() {
        Camp map = chapter.altarCamp(two, rival(0), T0);
        Battle battle = raidRules.start(new RaidSetup(7, map, Map.of(UnitType.GUARDIAN, 9)));
        // One party from each side, as the server's test does, and no champion.
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 8));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, map.mapWidth() - 0.5, 8));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, map.mapWidth() / 2.0, map.mapHeight() - 0.5));

        battle.runTo(RaidSettings.standard().durationTicks());

        assertTrue(battle.ended());
        assertEquals(EndReason.ALL_DESTROYED, battle.result().reason());
        assertTrue(battle.result().victory());
        assertEquals(100, battle.result().destructionPercent());
        Battle.StructureView dais = battle.structures().stream()
                .filter(st -> st.type() == BuildingType.DAIS).findFirst().orElseThrow();
        assertFalse(dais.destroyed());
    }

    @Test
    void cuttingTwoSnaresOfThreeIsNotEnough() {
        Camp map = chapter.altarCamp(two, rival(0), T0);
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
    void chapterOneStillHasTheWardedAltar() {
        assertEquals(0, ChapterSettings.standard().snares());
        assertEquals(BuildingType.ALTAR, chapter.altarCamp(one, rival(0), T0).buildings().getFirst().type());
    }

    @Test
    void guardsStandRoundTheAltar() {
        Camp altar = chapter.altarCamp(one, rival(4), T0);
        Battle battle = raidRules.start(new RaidSetup(7, altar, Map.of(UnitType.GUARDIAN, 1)));

        assertEquals(2, battle.fighters().size());
        Building b = altar.buildings().getFirst();
        for (Battle.FighterView f : battle.fighters()) {
            assertTrue(Math.hypot(f.x() - (b.x() + 1), f.y() - (b.y() + 1)) < 4);
        }
    }

    @Test
    void anAsuraRaidWithNoChampionEndsWhenItsLastTroopFalls() {
        Camp defender = player(12);
        Battle battle = raidRules.start(new RaidSetup(7, defender, Map.of(UnitType.DANAVA_WARRIOR, 2)));
        assertFalse(battle.hasChampion());
        battle.apply(new DropTroops(0, UnitType.DANAVA_WARRIOR, 2, 0.5, 8));

        battle.runTo(RaidSettings.standard().durationTicks());

        assertEquals(EndReason.RAIDERS_GONE, battle.result().reason());
        assertFalse(battle.result().championFell());
    }

    // ---------------------------------------------------------------- the grain bonus

    @Test
    void holdingKamadhenuRaisesGrainByAQuarterFromThatMomentOn() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.add(new Building("b9", BuildingType.FIELDS, 1, 1, 1, null));
        camp = rules.settle(camp.withBuildings(buildings), T0).camp();
        camp = rules.withTreasures(camp, Set.of(), T0);
        assertEquals(240, camp.stock(Resource.GRAIN).ratePerHour());
        double before = camp.stock(Resource.GRAIN).amount();

        Instant hourLater = T0.plus(Duration.ofHours(1));
        Camp holding = chapter.withTreasure(rules.settle(camp, hourLater).camp(), Treasure.KAMADHENU, true, hourLater);

        assertEquals(300, holding.stock(Resource.GRAIN).ratePerHour());
        assertEquals(before + 240, holding.stock(Resource.GRAIN).amount(), 0.001);
        Camp lost = chapter.withTreasure(holding, Treasure.KAMADHENU, false, hourLater);
        assertEquals(240, lost.stock(Resource.GRAIN).ratePerHour());
    }

    // ---------------------------------------------------------------- loot raids

    private final ChapterSpec two = Chapters.standard().chapter(2);

    @Test
    void chapterOneHasNoLootRaids() {
        ChapterProgress progress = ChapterProgress.START.withLootRaids(T0, 0);
        ChapterRules.LootRaids raids = chapter.lootRaids(one, progress, rival(30), SEED, player(0), T0.plus(Duration.ofHours(2)));
        assertTrue(raids.raids().isEmpty());
        assertEquals(progress, raids.progress());
    }

    @Test
    void inChapterTwoTheRivalRaidsForLootWhenStrongEnough() {
        ChapterProgress start = new ChapterProgress(2, Map.of());
        ChapterRules.LootRaids first = chapter.lootRaids(two, start, rival(30), SEED, player(0), T0);
        assertTrue(first.raids().isEmpty(), "the first look only starts the timer");
        assertEquals(T0.plus(Duration.ofMinutes(25)), first.progress().nextLootRaidAt());

        Instant later = T0.plus(Duration.ofMinutes(26));
        ChapterRules.LootRaids due = chapter.lootRaids(two, first.progress(), rival(30), SEED, player(0), later);
        assertEquals(1, due.raids().size());
        assertEquals(T0.plus(Duration.ofMinutes(25)), due.raids().getFirst().at());
        assertEquals(1, due.progress().lootRaidsLaunched());
        assertEquals(T0.plus(Duration.ofMinutes(50)), due.progress().nextLootRaidAt());
        assertTrue(due.playerCamp().stock(com.churnofages.rules.model.Resource.GRAIN).amount()
                < player(0).stock(com.churnofages.rules.model.Resource.GRAIN).amount());
    }

    @Test
    void theRivalSkipsLootRaidsItCantWinAndWhileYouHoldTheTreasure() {
        ChapterProgress due = new ChapterProgress(2, Map.of()).withLootRaids(T0, 0);
        assertTrue(chapter.lootRaids(two, due, rival(2), SEED, player(40), T0).raids().isEmpty());

        TreasureState held = new TreasureState(T0, TreasureState.Holder.PLAYER, true, T0, T0,
                T0.plus(Duration.ofMinutes(45)), T0.plus(Duration.ofMinutes(5)), 0, 0, null);
        ChapterProgress holding = due.with(Treasure.UCHCHAIHSHRAVAS, held);
        ChapterRules.LootRaids none = chapter.lootRaids(two, holding, rival(30), SEED, player(0), T0);
        assertTrue(none.raids().isEmpty());
        assertEquals(T0.plus(Duration.ofMinutes(25)), none.progress().nextLootRaidAt());
    }

    // ---------------------------------------------------------------- chapter three: an event

    private final ChapterSpec three = Chapters.standard().chapter(3);

    private Churn churnWithPoison() {
        Churn c = churnRules.newChurn(T0);
        return new Churn(c.progress(), c.limit(), c.asOf(), c.sides(),
                List.of(new RisenTreasure(Treasure.HALAHALA, ROSE, 900, 600, Faction.DEVA)));
    }

    @Test
    void thePoisonRisesWithNobodyHoldingItAndNoAltarWindow() {
        Advance before = chapter.advance(three, TreasureState.NOT_RISEN, churnBefore(), rival(30), SEED, player(0), ROSE, false);
        assertEquals(TreasureState.NOT_RISEN, before.state());
        assertFalse(before.changed());

        Advance risen = chapter.advance(three, TreasureState.NOT_RISEN, churnWithPoison(), rival(30), SEED, player(0),
                ROSE.plus(Duration.ofHours(2)), false);
        assertTrue(risen.changed());
        assertEquals(ROSE, risen.state().roseAt());
        assertTrue(risen.state().isEvent());
        assertFalse(risen.state().playerHolds());
        assertFalse(risen.state().rivalHolds());
        assertFalse(risen.state().altarOpen(ROSE));
        assertTrue(risen.raids().isEmpty(), "nothing to raid for");

        Advance again = chapter.advance(three, risen.state(), churnWithPoison(), rival(30), SEED, player(0),
                ROSE.plus(Duration.ofHours(5)), false);
        assertFalse(again.changed());
        assertFalse(again.state().won(), "only meeting its goal ends the poison");
    }

    @Test
    void endingTheEventWinsTheChapterAndRaidsCantClaimIt() {
        TreasureState risen = TreasureState.eventRose(ROSE);
        assertSame(risen, chapter.claim(three, risen, true, ROSE));
        assertSame(risen, chapter.claim(three, risen, false, ROSE));

        Instant end = ROSE.plus(Duration.ofHours(4));
        TreasureState ended = chapter.endEvent(three, risen, end);
        assertTrue(ended.won());
        assertEquals(end, ended.wonAt());
        assertSame(ended, chapter.endEvent(three, ended, end.plusSeconds(60)), "it ends once");
        assertSame(TreasureState.NOT_RISEN, chapter.endEvent(three, TreasureState.NOT_RISEN, end));
        TreasureState horse = risenForPlayer();
        assertSame(horse, chapter.endEvent(one, horse, end), "a treasure chapter isn't ended this way");
    }

    @Test
    void theRivalGoesOnRaidingForLootWhileThePoisonIsOutAndStopsWhenItEnds() {
        ChapterProgress due = new ChapterProgress(3, Map.of()).withLootRaids(T0, 0)
                .with(Treasure.HALAHALA, TreasureState.eventRose(T0));
        assertEquals(1, chapter.lootRaids(three, due, rival(30), SEED, player(0), T0).raids().size());

        ChapterProgress over = due.with(Treasure.HALAHALA, TreasureState.eventRose(T0).wonAt(T0));
        assertTrue(chapter.lootRaids(three, over, rival(30), SEED, player(0), T0).raids().isEmpty());
    }

    @Test
    void durjayaLeadsTheRivalsRaidsFromChapterThreeAndFiresHisAstraAtTheDefenders() {
        com.churnofages.rules.raid.RaidRules raidRules =
                new com.churnofages.rules.raid.RaidRules(rules, com.churnofages.rules.raid.RaidSettings.standard());
        RivalRaidPlanner planner = new RivalRaidPlanner(raidRules, rules.unitCatalog());
        Camp player = rules.newCamp(com.churnofages.rules.model.Faction.DEVA, Instant.parse("2026-12-21T10:00:00Z"))
                .withArmy(com.churnofages.rules.model.Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 6)));
        Map<UnitType, Integer> party = Map.of(UnitType.DANAVA_WARRIOR, 12);

        RivalRaidPlanner.Planned plain = planner.plan(11, player, party, 0);
        assertTrue(plain.inputs().stream().noneMatch(i -> i instanceof com.churnofages.rules.raid.RaidInput.DropChampion));

        RivalRaidPlanner.Planned led = planner.plan(11, player, party, 0, true);
        assertTrue(led.setup().asuraChampion());
        List<com.churnofages.rules.raid.RaidInput> inputs = led.inputs();
        int champion = -1;
        int astra = -1;
        for (int i = 0; i < inputs.size(); i++) {
            if (inputs.get(i) instanceof com.churnofages.rules.raid.RaidInput.DropChampion) champion = i;
            if (inputs.get(i) instanceof com.churnofages.rules.raid.RaidInput.FireAstra) astra = i;
        }
        assertTrue(champion > 0, "he lands partway through the drops");
        assertTrue(astra > champion, "and fires his astra after landing");
        for (int i = 1; i < inputs.size(); i++) {
            assertTrue(inputs.get(i).tick() >= inputs.get(i - 1).tick());
        }
        // The plan replays to the same result.
        com.churnofages.rules.raid.Battle replay = raidRules.replay(led.setup(), inputs, led.result().endTick());
        assertEquals(led.result(), replay.result());
    }
}
