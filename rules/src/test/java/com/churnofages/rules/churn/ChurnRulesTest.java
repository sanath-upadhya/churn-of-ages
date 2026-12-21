package com.churnofages.rules.churn;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.churn.ChurnCommand.RecallWorkers;
import com.churnofages.rules.churn.ChurnCommand.StartShift;
import com.churnofages.rules.churn.ChurnEvent.MeterStopped;
import com.churnofages.rules.churn.ChurnEvent.ShiftEnded;
import com.churnofages.rules.churn.ChurnEvent.ShiftStarted;
import com.churnofages.rules.churn.ChurnEvent.TreasureRose;
import com.churnofages.rules.churn.ChurnViolation.Reason;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChurnRulesTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");
    private static final double DELTA = 1e-6;

    private final Rules rules = new Rules(BuildingCatalog.standard());
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());

    @Test
    void aNewMeterStartsAtZeroAndStopsAtKamadhenu() {
        Churn churn = churnRules.newChurn(T0);

        assertEquals(0, churn.progress());
        assertEquals(1_500, churn.limit());
        assertNull(churn.side(Faction.DEVA).shift());
        assertNull(churn.side(Faction.ASURA).shift());
        assertEquals(Treasure.KAMADHENU, churnRules.nextTreasure(churn).orElseThrow());
    }

    @Test
    void startingAShiftPaysGrainAndPullsTheMeterOverTime() {
        Camp camp = campWithRopePost(Faction.DEVA);
        double grainBefore = camp.stock(Resource.GRAIN).amount();
        Instant now = camp.stock(Resource.GRAIN).asOf();

        ChurnResult started = churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.DEVA, 3), now);

        assertEquals(grainBefore - 90, started.camp().stock(Resource.GRAIN).amount(), DELTA);
        Shift shift = started.churn().side(Faction.DEVA).shift();
        assertEquals(3, shift.workers());
        assertEquals(150, shift.pullPerHour(), DELTA);
        assertEquals(now.plus(Duration.ofHours(2)), shift.endsAt());
        assertInstanceOf(ShiftStarted.class, started.events().getFirst());

        ChurnResult hourLater = churnRules.settle(started.churn(), now.plus(Duration.ofHours(1)));
        assertEquals(150, hourLater.churn().progress(), DELTA);
        assertEquals(150, hourLater.churn().side(Faction.DEVA).pullSinceLastTreasure(), DELTA);
        assertTrue(hourLater.events().isEmpty());
    }

    @Test
    void theShiftEndsOnTimeAndTheMeterStopsMovingWithIt() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();
        Churn churn = churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.DEVA, 2), now).churn();

        ChurnResult later = churnRules.settle(churn, now.plus(Duration.ofHours(5)));

        assertEquals(200, later.churn().progress(), DELTA);
        assertNull(later.churn().side(Faction.DEVA).shift());
        ShiftEnded ended = assertInstanceOf(ShiftEnded.class, later.events().getFirst());
        assertEquals(now.plus(Duration.ofHours(2)), ended.at());
        assertFalse(ended.recalled());
        assertEquals(now.plus(Duration.ofHours(5)), later.churn().asOf());
    }

    @Test
    void settlingInStepsGivesTheSameMeterAsSettlingAtOnce() {
        Churn churn = withShifts(0, 3, 2);

        Churn stepped = churn;
        for (int minutes = 7; minutes <= 300; minutes += 7) {
            stepped = churnRules.settle(stepped, T0.plus(Duration.ofMinutes(minutes))).churn();
        }
        stepped = churnRules.settle(stepped, T0.plus(Duration.ofMinutes(300))).churn();
        Churn atOnce = churnRules.settle(churn, T0.plus(Duration.ofMinutes(300))).churn();

        assertEquals(atOnce.progress(), stepped.progress(), 1e-3);
        assertEquals(atOnce.side(Faction.DEVA).totalPull(), stepped.side(Faction.DEVA).totalPull(), 1e-3);
        assertEquals(atOnce.side(Faction.ASURA).totalPull(), stepped.side(Faction.ASURA).totalPull(), 1e-3);
    }

    @Test
    void bothSidesPullTheSameMeter() {
        // Devas 3 workers (150 an hour), asuras 2 workers (130 an hour).
        Churn churn = withShifts(1_000, 3, 2);

        ChurnResult result = churnRules.settle(churn, T0.plus(Duration.ofHours(1)));

        assertEquals(1_280, result.churn().progress(), DELTA);
        assertEquals(150, result.churn().side(Faction.DEVA).pullSinceLastTreasure(), DELTA);
        assertEquals(130, result.churn().side(Faction.ASURA).pullSinceLastTreasure(), DELTA);
    }

    @Test
    void kamadhenuRisesAtFifteenPercentAndTheBiggerPullGetsTheFirstRaid() {
        // 1,400 points already; 100 to go at 280 an hour: about 21 minutes 26 seconds.
        Churn churn = withShifts(1_400, 3, 2);

        ChurnResult result = churnRules.settle(churn, T0.plus(Duration.ofHours(1)));

        assertEquals(1_500, result.churn().progress(), DELTA);
        assertTrue(result.churn().atLimit());
        TreasureRose rose = assertInstanceOf(TreasureRose.class, result.events().get(0));
        assertEquals(Treasure.KAMADHENU, rose.risen().treasure());
        Instant expected = T0.plusMillis((long) Math.ceil(100 / 280.0 * 3_600_000));
        assertEquals(expected, rose.at());
        assertEquals(Faction.DEVA, rose.risen().firstRaid());
        assertEquals(100 * 150 / 280.0, rose.risen().devaPull(), 1e-3);
        assertEquals(100 * 130 / 280.0, rose.risen().asuraPull(), 1e-3);
        MeterStopped stopped = assertInstanceOf(MeterStopped.class, result.events().get(1));
        assertEquals(expected, stopped.at());

        // Pull since the last treasure starts again from zero, and nothing more is added.
        assertEquals(0, result.churn().side(Faction.DEVA).pullSinceLastTreasure(), DELTA);
        assertEquals(0, result.churn().side(Faction.ASURA).pullSinceLastTreasure(), DELTA);
        assertTrue(result.churn().hasRisen(Treasure.KAMADHENU));
        assertEquals(Treasure.UCHCHAIHSHRAVAS, churnRules.nextTreasure(result.churn()).orElseThrow());
    }

    @Test
    void theAsuraSideGetsTheFirstRaidWhenItPulledMore() {
        Churn churn = withShifts(1_400, 1, 3);

        RisenTreasure risen = churnRules.settle(churn, T0.plus(Duration.ofHours(1))).churn().risen().getFirst();

        assertEquals(Faction.ASURA, risen.firstRaid());
    }

    @Test
    void aTreasureBelowTheLimitRisesAndTheMeterKeepsGoing() {
        Churn churn = withShifts(1_400, 3, 0).withLimit(3_000);

        ChurnResult result = churnRules.settle(churn, T0.plus(Duration.ofHours(2)));

        assertEquals(1_700, result.churn().progress(), DELTA);
        assertEquals(1, result.events().stream().filter(TreasureRose.class::isInstance).count());
        assertEquals(Faction.DEVA, result.churn().risen().getFirst().firstRaid());
        // Pull after Kamadhenu counts toward the next treasure.
        assertEquals(200, result.churn().side(Faction.DEVA).pullSinceLastTreasure(), 1e-3);
    }

    @Test
    void workersCanBeCalledHomeEarly() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();
        Churn churn = churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.DEVA, 3), now).churn();

        ChurnResult recalled = churnRules.apply(churn, camp, new RecallWorkers(Faction.DEVA), now.plus(Duration.ofMinutes(30)));

        assertEquals(75, recalled.churn().progress(), DELTA);
        assertNull(recalled.churn().side(Faction.DEVA).shift());
        ShiftEnded ended = assertInstanceOf(ShiftEnded.class, recalled.events().getLast());
        assertTrue(ended.recalled());
        assertSame(camp, recalled.camp());
        assertEquals(75, churnRules.settle(recalled.churn(), now.plus(Duration.ofHours(3))).churn().progress(), DELTA);
    }

    @Test
    void theRulesRefuseAShiftWithoutAFinishedRopePost() {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        ChurnViolation none = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(T0), camp, new StartShift(Faction.DEVA, 1), T0));
        assertEquals(Reason.NO_ROPE_POST, none.reason());

        Camp building = rules.apply(camp, new PlaceBuilding(BuildingType.ROPE_POST, 2, 2), T0).camp();
        ChurnViolation unfinished = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(T0), building, new StartShift(Faction.DEVA, 1), T0));
        assertEquals(Reason.NO_ROPE_POST, unfinished.reason());
        assertEquals("Your rope post is still being built.", unfinished.getMessage());
    }

    @Test
    void theRopePostLevelSetsHowManyWorkersFit() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();

        ChurnViolation tooMany = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.DEVA, 4), now));
        assertEquals(Reason.BAD_WORKER_COUNT, tooMany.reason());
        ChurnViolation zero = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.DEVA, 0), now));
        assertEquals(Reason.BAD_WORKER_COUNT, zero.reason());
        assertEquals(3, churnRules.workerSlots(camp));

        // Level 2 holds five.
        com.churnofages.rules.model.Building post = ropePost(camp);
        Camp upgraded = camp.withBuildings(camp.buildings().stream()
                .map(b -> b.id().equals(post.id()) ? b.finishUpgrade() : b)
                .toList());
        assertEquals(2, ropePost(upgraded).level());
        assertEquals(5, churnRules.workerSlots(upgraded));
        churnRules.apply(churnRules.newChurn(now), upgraded, new StartShift(Faction.DEVA, 5), now);
    }

    @Test
    void theRulesRefuseASecondShiftWhileOneIsRunning() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();
        ChurnResult started = churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.DEVA, 1), now);

        ChurnViolation running = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(started.churn(), started.camp(), new StartShift(Faction.DEVA, 1), now.plusSeconds(60)));
        assertEquals(Reason.SHIFT_RUNNING, running.reason());

        // Once it ends, a new one can start.
        Instant after = now.plus(Duration.ofHours(2));
        churnRules.apply(started.churn(), started.camp(), new StartShift(Faction.DEVA, 1), after);
    }

    @Test
    void theRulesRefuseAShiftTheCampCantFeed() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();
        Camp hungry = camp.withResources(java.util.Map.of(
                Resource.GRAIN, new com.churnofages.rules.model.ResourceStock(89.9, 0, now),
                Resource.TIMBER, camp.stock(Resource.TIMBER)));

        ChurnViolation violation = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(now), hungry, new StartShift(Faction.DEVA, 3), now));
        assertEquals(Reason.NOT_ENOUGH_GRAIN, violation.reason());
    }

    @Test
    void theRulesRefuseAShiftOnceTheMeterHasStopped() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();
        Churn full = new Churn(1_500, 1_500, now, java.util.Map.of(), List.of());

        ChurnViolation violation = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(full, camp, new StartShift(Faction.DEVA, 1), now));
        assertEquals(Reason.METER_AT_LIMIT, violation.reason());
    }

    @Test
    void aCampCanOnlyPullForItsOwnSide() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();

        ChurnViolation violation = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(now), camp, new StartShift(Faction.ASURA, 1), now));
        assertEquals(Reason.WRONG_SIDE, violation.reason());
    }

    @Test
    void recallingWithNoWorkersOutIsRefused() {
        Camp camp = campWithRopePost(Faction.DEVA);
        Instant now = camp.stock(Resource.GRAIN).asOf();

        ChurnViolation violation = assertThrows(ChurnViolation.class,
                () -> churnRules.apply(churnRules.newChurn(now), camp, new RecallWorkers(Faction.DEVA), now));
        assertEquals(Reason.NO_SHIFT, violation.reason());
    }

    @Test
    void asuraWorkersPullHarder() {
        Camp asuraCamp = campWithRopePost(Faction.ASURA);
        Instant now = asuraCamp.stock(Resource.GRAIN).asOf();

        ChurnResult started = churnRules.apply(churnRules.newChurn(now), asuraCamp, new StartShift(Faction.ASURA, 3), now);

        assertEquals(195, started.churn().side(Faction.ASURA).shift().pullPerHour(), DELTA);
    }

    /** A camp with a finished level 1 rope post, settled to the moment it finished. */
    private Camp campWithRopePost(Faction faction) {
        Camp camp = rules.newCamp(faction, T0);
        camp = rules.apply(camp, new PlaceBuilding(BuildingType.ROPE_POST, 2, 2), T0).camp();
        Instant done = T0.plus(Duration.ofMinutes(2));
        return rules.settle(camp, done).camp();
    }

    private static com.churnofages.rules.model.Building ropePost(Camp camp) {
        return camp.buildings().stream().filter(b -> b.type() == BuildingType.ROPE_POST).findFirst().orElseThrow();
    }

    /** A meter at {@code progress} with both sides pulling from T0 for two hours. */
    private Churn withShifts(double progress, int devaWorkers, int asuraWorkers) {
        ChurnCatalog catalog = churnRules.catalog();
        Churn churn = new Churn(progress, catalog.chapterLimit(), T0, java.util.Map.of(), List.of());
        Instant ends = T0.plus(catalog.shiftLength());
        if (devaWorkers > 0) {
            churn = churn.withSide(Faction.DEVA, SidePull.NONE.withShift(
                    new Shift(devaWorkers, devaWorkers * catalog.devaPullPerWorkerPerHour(), T0, ends)));
        }
        if (asuraWorkers > 0) {
            churn = churn.withSide(Faction.ASURA, SidePull.NONE.withShift(
                    new Shift(asuraWorkers, asuraWorkers * catalog.asuraPullPerWorkerPerHour(), T0, ends)));
        }
        return churn;
    }

    @Test
    void neelakanthasBlessingMakesTheHoldersWorkersPullHarder() {
        Camp camp = rules.newCamp(com.churnofages.rules.model.Faction.DEVA, T0);
        double plain = churnRules.pullPerWorker(camp);
        Camp blessed = camp.withTreasures(java.util.Set.of(com.churnofages.rules.churn.Treasure.HALAHALA));
        assertEquals(plain * 1.15, churnRules.pullPerWorker(blessed), 1e-9);
    }
}
