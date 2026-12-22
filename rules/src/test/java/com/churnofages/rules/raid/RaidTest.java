package com.churnofages.rules.raid;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitSpec;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle.ChampionState;
import com.churnofages.rules.raid.Battle.EndReason;
import com.churnofages.rules.raid.RaidInput.DropChampion;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidInput.FireAstra;
import com.churnofages.rules.raid.RaidInput.Retreat;
import com.churnofages.rules.raid.RaidViolation.Reason;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaidTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");
    private static final long SEED = 7;

    private final Rules rules = new Rules(BuildingCatalog.standard());
    private final RaidSettings settings = RaidSettings.standard();
    private final RaidRules raids = new RaidRules(rules, settings);

    /** An asura camp: the Sabha in the middle (x 10-14, y 6-10), plus whatever buildings and troops a test adds. */
    private Camp asuraCamp(List<Building> extra, Map<UnitType, Integer> troops) {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.addAll(extra);
        return camp.withBuildings(buildings).withArmy(Army.EMPTY.withUnits(troops));
    }

    private Camp emptyAsuraCamp() {
        return asuraCamp(List.of(), Map.of());
    }

    private Camp devaCamp(int guardians, int archers) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        return camp.withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, guardians, UnitType.SKY_ARCHER, archers)));
    }

    private RaidSetup setup(Camp defender, int guardians, int archers) {
        return new RaidSetup(SEED, defender, Map.of(UnitType.GUARDIAN, guardians, UnitType.SKY_ARCHER, archers));
    }

    // ---------------------------------------------------------------- starting

    @Test
    void aRaidNeedsAtLeastOneTrainedTroopOfYourOwnSide() {
        Camp raider = devaCamp(3, 0);

        assertEquals(Reason.NO_TROOPS, assertThrows(RaidViolation.class,
                () -> raids.checkStart(raider, Map.of(UnitType.GUARDIAN, 0))).reason());
        assertEquals(Reason.NOT_ENOUGH_TROOPS, assertThrows(RaidViolation.class,
                () -> raids.checkStart(raider, Map.of(UnitType.GUARDIAN, 4))).reason());
        assertEquals(Reason.WRONG_SIDE, assertThrows(RaidViolation.class,
                () -> raids.checkStart(raider, Map.of(UnitType.DANAVA_WARRIOR, 1))).reason());
        raids.checkStart(raider, Map.of(UnitType.GUARDIAN, 3));
    }

    @Test
    void aNewBattleHasEveryBuildingStandingAndTheTroopsWaitingToBeDropped() {
        Battle battle = raids.start(setup(emptyAsuraCamp(), 4, 2));

        assertEquals(0, battle.tick());
        assertFalse(battle.ended());
        assertEquals(0, battle.destructionPercent());
        assertEquals(1, battle.structures().size());
        assertEquals(4, battle.remaining().get(UnitType.GUARDIAN));
        assertEquals(2, battle.remaining().get(UnitType.SKY_ARCHER));
        assertEquals(ChampionState.READY, battle.championState());
        assertTrue(battle.fighters().isEmpty());
    }

    @Test
    void defendersStandRoundTheirBarracksAndTheSeedFixesWhere() {
        Building barracks = new Building("b2", BuildingType.BARRACKS, 3, 2, 1, null);
        Camp camp = asuraCamp(List.of(barracks), Map.of(UnitType.DANAVA_WARRIOR, 4, UnitType.DAITYA_SLINGER, 2));

        List<Battle.FighterView> first = raids.start(setup(camp, 1, 0)).fighters();
        List<Battle.FighterView> again = raids.start(setup(camp, 1, 0)).fighters();
        List<Battle.FighterView> otherSeed = raids.start(new RaidSetup(SEED + 1, camp, Map.of(UnitType.GUARDIAN, 1))).fighters();

        assertEquals(6, first.size());
        assertEquals(first, again);
        assertFalse(first.equals(otherSeed));
        for (Battle.FighterView f : first) {
            assertEquals(Battle.Side.DEFENDER, f.side());
            double cx = 4.5;
            double cy = 3.5;
            assertTrue(Math.hypot(f.x() - cx, f.y() - cy) < 4, "defender near the barracks: " + f);
        }
    }

    // ---------------------------------------------------------------- inputs

    @Test
    void troopsDropOnlyNearTheEdgeAndAFewAtATime() {
        Battle battle = raids.start(setup(emptyAsuraCamp(), 5, 0));

        assertEquals(Reason.OUTSIDE_DROP_ZONE, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 8, 8))).reason());
        assertEquals(Reason.OUTSIDE_DROP_ZONE, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, -1, 8))).reason());
        assertEquals(Reason.BAD_COUNT, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropTroops(0, UnitType.GUARDIAN, settings.maxDropPerInput() + 1, 0.5, 8))).reason());
        assertEquals(Reason.WRONG_SIDE, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropTroops(0, UnitType.DANAVA_WARRIOR, 1, 0.5, 8))).reason());
        assertEquals(Reason.NONE_LEFT, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropTroops(0, UnitType.SKY_ARCHER, 1, 0.5, 8))).reason());

        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 8));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 2, 23.5, 1));

        assertEquals(0, battle.remaining().get(UnitType.GUARDIAN));
        assertEquals(5, battle.fighters().size());
        assertEquals(Reason.NONE_LEFT, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 8))).reason());
    }

    @Test
    void theAstraNeedsTheChampionOnTheFieldAndFiresOnce() {
        Battle battle = raids.start(setup(emptyAsuraCamp(), 1, 0));

        assertEquals(Reason.CHAMPION_NOT_ON_FIELD, assertThrows(RaidViolation.class,
                () -> battle.apply(new FireAstra(0, 12, 8))).reason());

        battle.apply(new DropChampion(0, 0.5, 8));
        assertEquals(ChampionState.ON_FIELD, battle.championState());
        assertEquals(Reason.CHAMPION_ALREADY_DROPPED, assertThrows(RaidViolation.class,
                () -> battle.apply(new DropChampion(0, 0.5, 9))).reason());

        battle.apply(new FireAstra(0, 12, 8));
        Battle.StructureView sabha = battle.structures().getFirst();
        assertEquals(settings.hitpoints(BuildingType.SABHA, 1) - settings.astra().buildingDamage(), sabha.hp(), 1e-9);
        assertEquals(0, battle.astraBlast().tick());

        assertEquals(Reason.ASTRA_USED, assertThrows(RaidViolation.class,
                () -> battle.apply(new FireAstra(0, 12, 8))).reason());
    }

    @Test
    void theAstraHurtsDefendersInItsBlast() {
        Building barracks = new Building("b2", BuildingType.BARRACKS, 3, 2, 1, null);
        Camp camp = asuraCamp(List.of(barracks), Map.of(UnitType.DAITYA_SLINGER, 3));
        Battle battle = raids.start(setup(camp, 1, 0));

        battle.apply(new DropChampion(0, 23.5, 15.5));
        battle.apply(new FireAstra(0, 4.5, 3.5));

        // Daitya slingers have 55 hitpoints and the astra does 200 to troops, so every one in the blast falls.
        long defendersLeft = battle.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER).count();
        assertTrue(defendersLeft < 3, "some slingers fell, " + defendersLeft + " left");
    }

    // ---------------------------------------------------------------- battles

    @Test
    void anUndefendedCampFallsAndTheRaiderTakesAShareOfItsStores() {
        Camp camp = emptyAsuraCamp();
        Battle battle = raids.start(setup(camp, 3, 0));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 8));
        battle.apply(new DropChampion(0, 0.5, 9));

        battle.runTo(settings.durationTicks());

        RaidResult result = battle.result();
        assertEquals(EndReason.ALL_DESTROYED, result.reason());
        assertTrue(result.endTick() < settings.durationTicks());
        assertEquals(100, result.destructionPercent());
        assertTrue(result.sabhaDestroyed());
        assertTrue(result.victory());
        long expectedGrain = (long) Math.floor(camp.stock(Resource.GRAIN).amount() * settings.lootShare());
        assertEquals(expectedGrain, result.lootGrain());
        assertTrue(result.attackerLosses().isEmpty());
        assertFalse(result.championFell());
    }

    @Test
    void aLoneGuardianFallsToTheDefendersAndTheRaidRunsOutOfTime() {
        Building barracks = new Building("b2", BuildingType.BARRACKS, 3, 2, 1, null);
        Camp camp = asuraCamp(List.of(barracks), Map.of(UnitType.DANAVA_WARRIOR, 6));
        Battle battle = raids.start(setup(camp, 1, 0));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 3));

        battle.runTo(settings.durationTicks());

        RaidResult result = battle.result();
        // The champion was never dropped, so the raid isn't over until time runs out.
        assertEquals(EndReason.TIME_UP, result.reason());
        assertEquals(settings.durationTicks(), result.endTick());
        assertEquals(1, result.attackerLosses().get(UnitType.GUARDIAN));
        assertFalse(result.victory());
        assertEquals(0, result.lootGrain());
    }

    @Test
    void theRaidEndsWhenEveryRaiderHasFallenAndNoneAreLeftToDrop() {
        Building barracks = new Building("b2", BuildingType.BARRACKS, 3, 2, 1, null);
        Camp camp = asuraCamp(List.of(barracks), Map.of(UnitType.DANAVA_WARRIOR, 8, UnitType.DAITYA_SLINGER, 6));
        Battle battle = raids.start(setup(camp, 1, 0));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 3));
        battle.apply(new DropChampion(0, 0.5, 2));

        battle.runTo(settings.durationTicks());

        RaidResult result = battle.result();
        assertEquals(EndReason.RAIDERS_GONE, result.reason());
        assertTrue(result.championFell());
        assertEquals(ChampionState.FALLEN, battle.championState());
    }

    @Test
    void raidersBreakThroughAWallInTheirWay() {
        Building wall = new Building("b2", BuildingType.WALL, 5, 8, 1, null);
        Battle battle = raids.start(setup(asuraCamp(List.of(wall), Map.of()), 1, 0));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 8.5));

        battle.runTo(600);

        Battle.StructureView wallView = battle.structures().stream()
                .filter(s -> s.type() == BuildingType.WALL).findFirst().orElseThrow();
        assertTrue(wallView.destroyed());
    }

    @Test
    void retreatingEndsTheRaidWithWhatHasBeenTakenSoFar() {
        Battle battle = raids.start(setup(emptyAsuraCamp(), 1, 0));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 8));
        battle.runTo(50);
        battle.apply(new Retreat(50));

        assertTrue(battle.ended());
        assertEquals(EndReason.RETREAT, battle.result().reason());
        assertEquals(50, battle.result().endTick());
        assertEquals(Reason.RAID_OVER, assertThrows(RaidViolation.class,
                () -> battle.apply(new Retreat(50))).reason());
    }

    @Test
    void replayingTheSameSeedAndInputsGivesTheSameBattle() {
        Building barracks = new Building("b2", BuildingType.BARRACKS, 17, 2, 1, null);
        Camp camp = asuraCamp(List.of(barracks), Map.of(UnitType.DANAVA_WARRIOR, 3, UnitType.DAITYA_SLINGER, 2));
        RaidSetup setup = setup(camp, 6, 3);
        List<RaidInput> inputs = List.of(
                new DropTroops(0, UnitType.GUARDIAN, 3, 23.5, 3),
                new DropTroops(20, UnitType.SKY_ARCHER, 3, 23.5, 4),
                new DropChampion(45, 0.5, 8),
                new DropTroops(60, UnitType.GUARDIAN, 3, 12, 15.5),
                new FireAstra(120, 18.5, 3.5));

        Battle live = raids.start(setup);
        for (RaidInput input : inputs) {
            live.runTo(input.tick());
            live.apply(input);
        }
        live.runTo(900);
        Battle replayed = raids.replay(setup, inputs, 900);

        assertEquals(live.tick(), replayed.tick());
        assertEquals(live.fighters(), replayed.fighters());
        assertEquals(live.structures(), replayed.structures());
        assertEquals(live.result(), replayed.result());
    }

    @Test
    void replayIgnoresInputsAfterTheRaidEnded() {
        RaidSetup setup = setup(emptyAsuraCamp(), 1, 0);
        List<RaidInput> inputs = List.of(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 8), new Retreat(10),
                new DropChampion(20, 0.5, 9));

        Battle battle = raids.replay(setup, inputs, 100);

        assertEquals(EndReason.RETREAT, battle.result().reason());
        assertEquals(ChampionState.READY, battle.championState());
    }

    @Test
    void theRaidsTickFollowsTheClockAndStopsAtItsLength() {
        assertEquals(0, raids.tickAt(T0, T0));
        assertEquals(25, raids.tickAt(T0, T0.plusMillis(2_550)));
        assertEquals(settings.durationTicks(), raids.tickAt(T0, T0.plusSeconds(3600)));
        assertEquals(0, raids.tickAt(T0, T0.minusSeconds(5)));
        assertEquals(T0.plusSeconds(180), raids.endsAt(T0));
    }

    // ---------------------------------------------------------------- after the raid

    @Test
    void afterARaidFallenTroopsAreGoneAndTheLootMoves() {
        Camp raider = devaCamp(5, 2);
        Camp defender = asuraCamp(List.of(), Map.of(UnitType.DANAVA_WARRIOR, 4));
        RaidResult result = new RaidResult(EndReason.TIME_UP, 1800, 50, false, true, 100, 60,
                Map.of(UnitType.GUARDIAN, 2), Map.of(UnitType.DANAVA_WARRIOR, 3), false);
        Instant end = T0.plusSeconds(180);

        Camp raiderAfter = raids.applyToRaider(raider, result, end);
        Camp defenderAfter = raids.applyToDefender(defender, result, end);

        assertEquals(3, raiderAfter.army().count(UnitType.GUARDIAN));
        assertEquals(2, raiderAfter.army().count(UnitType.SKY_ARCHER));
        double cap = rules.storageCap(raider);
        assertEquals(Math.min(cap, raider.stock(Resource.GRAIN).amount() + 100), raiderAfter.stock(Resource.GRAIN).amount(), 1e-9);
        assertEquals(1, defenderAfter.army().count(UnitType.DANAVA_WARRIOR));
        assertEquals(defender.stock(Resource.GRAIN).amount() - 100, defenderAfter.stock(Resource.GRAIN).amount(), 1e-9);
        assertEquals(defender.stock(Resource.TIMBER).amount() - 60, defenderAfter.stock(Resource.TIMBER).amount(), 1e-9);
        assertEquals(end, defenderAfter.stock(Resource.GRAIN).asOf());
    }

    @Test
    void tapasTakenGoesOnlyAsFarAsTheRaidersRitualGroundsStore() {
        Camp raider = devaCamp(1, 0);
        Camp defender = emptyAsuraCamp();
        Map<Resource, ResourceStock> stores = new EnumMap<>(defender.resources());
        stores.put(Resource.TAPAS, new ResourceStock(200, 0, T0));
        defender = defender.withResources(stores);
        RaidResult result = new RaidResult(EndReason.TIME_UP, 1800, 50, false, true, 0, 0, 40,
                Map.of(), Map.of(), false);
        Instant end = T0.plusSeconds(180);

        assertEquals(160, raids.applyToDefender(defender, result, end).stock(Resource.TAPAS).amount(), 1e-9);
        // With no ritual ground the raider has nowhere to keep it.
        assertEquals(0, raids.applyToRaider(raider, result, end).stock(Resource.TAPAS).amount(), 1e-9);
        Camp withGround = raider.withBuildings(new java.util.ArrayList<>(raider.buildings()) {{
            add(new com.churnofages.rules.model.Building("rg", com.churnofages.rules.model.BuildingType.RITUAL_GROUND, 1, 1, 1, null));
        }});
        assertEquals(40, raids.applyToRaider(withGround, result, end).stock(Resource.TAPAS).amount(), 1e-9);
    }

    @Test
    void oreIsTakenLikeGrainAndKeptUpToTheRaidersSabhaCap() {
        Camp raider = devaCamp(1, 0);
        Camp defender = emptyAsuraCamp();
        Map<Resource, ResourceStock> stores = new EnumMap<>(defender.resources());
        stores.put(Resource.ORE, new ResourceStock(300, 0, T0));
        defender = defender.withResources(stores);
        RaidResult result = new RaidResult(EndReason.TIME_UP, 1800, 50, false, true, 0, 0, 0,
                Map.of(), Map.of(), false, java.util.List.of(), 0, Map.of(), Map.of(), 75);
        Instant end = T0.plusSeconds(180);

        assertEquals(225, raids.applyToDefender(defender, result, end).stock(Resource.ORE).amount(), 1e-9);
        assertEquals(75, raids.applyToRaider(raider, result, end).stock(Resource.ORE).amount(), 1e-9);
    }

    @Test
    void aBattleTakesAShareOfTheDefendersOre() {
        Camp defender = emptyAsuraCamp();
        Map<Resource, ResourceStock> stores = new EnumMap<>(defender.resources());
        stores.put(Resource.ORE, new ResourceStock(1_000, 0, T0));
        stores.put(Resource.GRAIN, new ResourceStock(1_000, 0, T0));
        defender = defender.withResources(stores);
        Battle battle = raids.start(setup(defender, 3, 0));
        battle.apply(new DropTroops(0, UnitType.GUARDIAN, 3, 0.5, 8));
        battle.runTo(settings.durationTicks());
        RaidResult result = battle.result();
        assertEquals((long) Math.floor(1_000 * settings.lootShare() * result.destructionPercent() / 100.0), result.lootOre());
        assertEquals(result.lootGrain(), result.lootOre(), "the same share as grain");
    }

    @Test
    void lootNeverPushesTheRaiderPastTheirStorageCapOrTheDefenderBelowZero() {
        Camp raider = devaCamp(1, 0);
        long cap = rules.storageCap(raider);
        Map<Resource, ResourceStock> full = new EnumMap<>(raider.resources());
        full.put(Resource.GRAIN, new ResourceStock(cap - 10, 0, T0));
        raider = raider.withResources(full);
        Camp defender = emptyAsuraCamp();
        RaidResult result = new RaidResult(EndReason.ALL_DESTROYED, 300, 100, true, true, 1_000_000, 0,
                Map.of(), Map.of(), false);

        assertEquals(cap, raids.applyToRaider(raider, result, T0).stock(Resource.GRAIN).amount(), 1e-9);
        assertEquals(0, raids.applyToDefender(defender, result, T0).stock(Resource.GRAIN).amount(), 1e-9);
    }

    @Test
    void anUnfinishedRaidHasNoResult() {
        Battle battle = raids.start(setup(emptyAsuraCamp(), 1, 0));
        battle.runTo(10);
        assertNull(battle.result());
    }

    // ---------------------------------------------------------------- the horse's speed

    @Test
    void holdingTheHorseMakesRaidersAndTheChampionFaster() {
        Camp defender = emptyAsuraCamp();
        Battle usual = raids.start(new RaidSetup(SEED, defender, Map.of(UnitType.GUARDIAN, 1)));
        Battle fast = raids.start(new RaidSetup(SEED, defender, Map.of(UnitType.GUARDIAN, 1), 20));
        for (Battle b : List.of(usual, fast)) {
            b.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 8));
            b.apply(new com.churnofages.rules.raid.RaidInput.DropChampion(0, 0.5, 10));
            b.runTo(10);
        }
        for (String id : List.of("r1", Battle.CHAMPION_ID)) {
            double moved = fighter(usual, id).x() - 0.5;
            double movedFast = fighter(fast, id).x() - 0.5;
            assertEquals(moved * 1.2, movedFast, 1e-6);
        }
    }

    @Test
    void theHorseGivesItsHolderTwentyPercent() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        assertEquals(0, raids.speedPercent(camp));
        Camp holding = rules.withTreasures(camp, java.util.Set.of(com.churnofages.rules.churn.Treasure.UCHCHAIHSHRAVAS), T0);
        assertEquals(20, raids.speedPercent(holding));
        Camp cow = rules.withTreasures(camp, java.util.Set.of(com.churnofages.rules.churn.Treasure.KAMADHENU), T0);
        assertEquals(0, raids.speedPercent(cow));
    }

    private static Battle.FighterView fighter(Battle battle, String id) {
        return battle.fighters().stream().filter(f -> f.id().equals(id)).findFirst().orElseThrow();
    }

    // ---------------------------------------------------------------- riders

    private Battle riderRaid(Camp defender) {
        Camp raider = rules.newCamp(Faction.DEVA, T0)
                .withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GANDHARVA_RIDER, 1)));
        Battle battle = raids.start(new RaidSetup(SEED, defender, Map.of(UnitType.GANDHARVA_RIDER, 1)));
        battle.apply(new DropTroops(0, UnitType.GANDHARVA_RIDER, 1, 0.5, 8));
        return battle;
    }

    private static Battle.StructureView structure(Battle battle, String id) {
        return battle.structures().stream().filter(st -> st.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void ridersGoForFieldsBeforeTheNearerSabha() {
        Building fields = new Building("b2", BuildingType.FIELDS, 18, 12, 1, null);
        Battle battle = riderRaid(asuraCamp(List.of(fields), Map.of()));

        while (!battle.ended() && !structure(battle, "b2").destroyed()) {
            battle.step();
        }

        assertTrue(structure(battle, "b2").destroyed());
        Battle.StructureView sabha = battle.structures().stream()
                .filter(st -> st.type() == BuildingType.SABHA).findFirst().orElseThrow();
        assertEquals(sabha.maxHp(), sabha.hp(), 1e-9);
    }

    @Test
    void aRidersFirstBlowAfterAGallopIsACharge() {
        Building fields = new Building("b2", BuildingType.FIELDS, 4, 7, 1, null);
        Battle battle = riderRaid(asuraCamp(List.of(fields), Map.of()));
        UnitSpec rider = rules.unitCatalog().spec(UnitType.GANDHARVA_RIDER);
        double charge = rider.damagePerSecond() * settings.chargeBlowSeconds();

        double before = structure(battle, "b2").hp();
        double after = before;
        while (!battle.ended() && after == before) {
            battle.step();
            after = structure(battle, "b2").hp();
        }

        assertEquals(charge, before - after, 1e-6);
        // The next blow is an ordinary one.
        battle.step();
        assertEquals(rider.damagePerSecond() * settings.tickSeconds(), after - structure(battle, "b2").hp(), 1e-6);
    }

    @Test
    void ridersRidePastDefendersOutOfReach() {
        Building barracks = new Building("b2", BuildingType.BARRACKS, 3, 2, 1, null);
        Building fields = new Building("b3", BuildingType.FIELDS, 18, 12, 1, null);
        Battle battle = riderRaid(asuraCamp(List.of(barracks, fields), Map.of(UnitType.DANAVA_WARRIOR, 1)));

        battle.runTo(5);
        Battle.FighterView rider = battle.fighters().stream()
                .filter(fv -> fv.unit() == UnitType.GANDHARVA_RIDER).findFirst().orElseThrow();
        // Five steps in, it has kept riding (a guardian would have stopped to fight).
        assertTrue(rider.x() > 0.5 + 0.5, "rider moved on to " + rider.x());
    }

    // ---------------------------------------------------------------- the poison

    @Test
    void troopsOnHalahalaLoseThreeHitpointsASecond() {
        java.util.Set<com.churnofages.rules.model.Tile> band = new java.util.HashSet<>();
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 28; y++) {
                band.add(new com.churnofages.rules.model.Tile(x, y));
            }
        }
        Camp poisoned = emptyAsuraCamp().withPoisoned(band);
        Battle onPoison = raids.start(setup(poisoned, 1, 0));
        Battle clean = raids.start(setup(emptyAsuraCamp(), 1, 0));
        for (Battle b : List.of(onPoison, clean)) {
            b.apply(new DropTroops(0, UnitType.GUARDIAN, 1, 0.5, 16));
            b.runTo(20);
        }
        double full = clean.fighters().getFirst().hp();
        assertEquals(full - 2 * settings.poisonDamagePerSecond(), onPoison.fighters().getFirst().hp(), 1e-6);
        assertEquals(band.size(), onPoison.poisoned().size());
        assertTrue(onPoison.onPoison(0.5, 16));
        assertFalse(onPoison.onPoison(9.5, 16));
        assertTrue(clean.poisoned().isEmpty());
    }

    // ---------------------------------------------------------------- Durjaya

    private static java.util.Optional<Battle.FighterView> findFighter(Battle battle, String id) {
        return battle.fighters().stream().filter(f -> f.id().equals(id)).findFirst();
    }

    @Test
    void asuraRaidersHaveNoChampionUntilDurjayaJoins() {
        Map<UnitType, Integer> warriors = Map.of(UnitType.DANAVA_WARRIOR, 3);
        Battle without = raids.start(new RaidSetup(SEED, devaCamp(4, 0), warriors));
        assertFalse(without.hasChampion());
        Battle with = raids.start(new RaidSetup(SEED, devaCamp(4, 0), warriors, 0, true));
        assertTrue(with.hasChampion());
        assertEquals("Durjaya", with.champion().name());
        assertEquals("Vayavyastra", with.astra().name());
        assertEquals("Vira", raids.start(setup(emptyAsuraCamp(), 1, 0)).champion().name());
    }

    @Test
    void theVayavyastraHitsTheDefendersInItsCircleAndThrowsThemBack() {
        // A softer gust than the standard one, so the guardians it hits live to be thrown back.
        RaidSettings s0 = settings;
        RaidSettings.AstraSpec gust = new RaidSettings.AstraSpec("Vayavyastra", "test", 2.5, 50, 80, 1.0);
        RaidSettings soft = new RaidSettings(s0.tickMillis(), s0.durationTicks(), s0.maxDropPerInput(), s0.dropZoneDepth(),
                s0.attackerSight(), s0.defenderSight(), s0.meleeReach(), s0.speed(), s0.champion(), s0.astra(),
                s0.buildingHitpoints(), s0.hitpointsPerLevel(), s0.lootShare(), s0.victoryPercent(), s0.riders(),
                s0.chargeDistance(), s0.chargeBlowSeconds(), s0.lootBonus(), s0.poisonDamagePerSecond(),
                s0.asuraChampion(), gust);
        Battle battle = new RaidRules(rules, soft)
                .start(new RaidSetup(SEED, devaCamp(4, 0), Map.of(UnitType.DANAVA_WARRIOR, 3), 0, true));
        battle.apply(new DropChampion(0, 0.5, 14));
        Battle.FighterView target = battle.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER)
                .findFirst().orElseThrow();
        double cx = target.x() + 0.4;
        double cy = target.y();
        List<Battle.FighterView> before = battle.fighters().stream()
                .filter(f -> f.side() == Battle.Side.DEFENDER && Math.hypot(f.x() - cx, f.y() - cy) <= gust.radius())
                .toList();
        battle.apply(new FireAstra(0, cx, cy));
        assertEquals(cx, battle.astraBlast().x(), 1e-9);
        for (Battle.FighterView b : before) {
            Battle.FighterView after = findFighter(battle, b.id()).orElseThrow();
            assertEquals(b.hp() - gust.unitDamage(), after.hp(), 1e-9);
            double was = Math.hypot(b.x() - cx, b.y() - cy);
            double now = Math.hypot(after.x() - cx, after.y() - cy);
            assertTrue(now >= was - 1e-9 && now <= was + gust.push() + 1e-9, b.id());
        }
        Battle.FighterView thrown = findFighter(battle, target.id()).orElseThrow();
        assertTrue(Math.hypot(thrown.x() - target.x(), thrown.y() - target.y()) > 0.5, "the nearest is thrown back");

        // Since chapter five's tuning a guardian at full health lives through one standard gust.
        assertTrue(settings.asuraAstra().unitDamage() < rules.unitCatalog().spec(UnitType.GUARDIAN).hitpoints());
    }

    @Test
    void durjayaGuardsTheAsuraSabhaWhenHeIsInTheRaid() {
        assertTrue(findFighter(raids.start(setup(emptyAsuraCamp(), 1, 0)), Battle.GUARD_CHAMPION_ID).isEmpty());
        Battle battle = raids.start(new RaidSetup(SEED, emptyAsuraCamp(), Map.of(UnitType.GUARDIAN, 1), 0, true));
        Battle.FighterView guard = findFighter(battle, Battle.GUARD_CHAMPION_ID).orElseThrow();
        assertEquals(Battle.Side.DEFENDER, guard.side());
        assertTrue(guard.champion());
        assertEquals(settings.asuraChampion().hitpoints(), guard.hp(), 1e-9);
        // He stands by the Sabha (x 10-14, y 6-10).
        assertTrue(guard.x() > 7 && guard.x() < 17 && guard.y() > 3 && guard.y() < 13);
        // Vira is still the raiders' champion, and still waits to be dropped.
        assertEquals(Battle.ChampionState.READY, battle.championState());
    }
}
