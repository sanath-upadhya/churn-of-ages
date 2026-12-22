package com.churnofages.rules.rival;

import com.churnofages.rules.RuleViolation;
import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnCommand.StartShift;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.ForgeLine;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.rival.RivalMove.Kind;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RivalTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");
    private static final double DELTA = 1e-6;
    private static final long SEED = 42;

    private final Rules rules = new Rules(BuildingCatalog.standard());
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());
    private final RivalTurns turns = new RivalTurns(rules, churnRules, RivalPacing::standard);
    private final RivalDirector director = turns.director();
    private final RivalPacing normal = RivalPacing.standard(Difficulty.NORMAL);

    @Test
    void aNewRivalHasAnAsuraCampAndTakesItsFirstTurnAtOnce() {
        Rival rival = turns.newRival(Difficulty.NORMAL, SEED, T0);

        assertEquals(Faction.ASURA, rival.camp().faction());
        assertEquals(1, rival.camp().sabha().level());
        assertEquals(T0, rival.nextTurnAt());
        assertEquals(0, rival.turnsTaken());
    }

    @Test
    void theFirstTurnStartsTheBuildOrderWithFields() {
        Rival rival = turns.newRival(Difficulty.NORMAL, SEED, T0);

        RivalTurns.Progress progress = turns.catchUp(rival, churnRules.newChurn(T0), T0);

        assertEquals(1, progress.turnsRun());
        Camp camp = progress.rival().camp();
        assertEquals(1, camp.count(BuildingType.FIELDS));
        assertTrue(camp.building("b2").orElseThrow().isUpgrading());
        assertEquals(Kind.BUILD, progress.rival().recentMoves().getFirst().kind());
        assertEquals(BuildingType.FIELDS, progress.rival().recentMoves().getFirst().building());
        assertTrue(progress.rival().nextTurnAt().isAfter(T0));
    }

    @Test
    void theRivalBuildsTrainsAndPullsWhileThePlayerDoesNothing() {
        Rival rival = turns.newRival(Difficulty.NORMAL, SEED, T0);
        Instant later = T0.plus(Duration.ofHours(6));

        RivalTurns.Progress progress = turns.catchUp(rival, churnRules.newChurn(T0), later);

        Camp camp = progress.rival().camp();
        assertTrue(camp.count(BuildingType.ROPE_POST) == 1, "has a rope post");
        assertTrue(camp.count(BuildingType.BARRACKS) == 1, "has a barracks");
        assertTrue(camp.count(BuildingType.FIELDS) >= 2, "has two fields");
        int army = camp.army().count(UnitType.DANAVA_WARRIOR) + camp.army().count(UnitType.DAITYA_SLINGER);
        assertTrue(army > 0, "has trained asura units");
        assertEquals(0, camp.army().count(UnitType.GUARDIAN));
        assertEquals(0, camp.army().count(UnitType.SKY_ARCHER));

        Churn churn = progress.churn();
        assertTrue(churn.progress() > 0, "the meter moved");
        assertEquals(churn.progress(), churn.side(Faction.ASURA).totalPull(), DELTA);
        assertEquals(0, churn.side(Faction.DEVA).totalPull(), DELTA);
        assertEquals(later, churn.asOf());
        assertTrue(progress.rival().nextTurnAt().isAfter(later));
    }

    @Test
    void theSameSeedAndTimesAlwaysGiveTheSameRival() {
        Instant later = T0.plus(Duration.ofHours(4));
        RivalTurns.Progress a = turns.catchUp(turns.newRival(Difficulty.NORMAL, SEED, T0), churnRules.newChurn(T0), later);
        RivalTurns.Progress b = turns.catchUp(turns.newRival(Difficulty.NORMAL, SEED, T0), churnRules.newChurn(T0), later);

        assertEquals(a.rival(), b.rival());
        assertEquals(a.churn(), b.churn());
    }

    @Test
    void aDifferentSeedPlacesBuildingsDifferently() {
        Instant later = T0.plus(Duration.ofHours(4));
        Camp a = turns.catchUp(turns.newRival(Difficulty.NORMAL, 1, T0), churnRules.newChurn(T0), later).rival().camp();
        Camp b = turns.catchUp(turns.newRival(Difficulty.NORMAL, 2, T0), churnRules.newChurn(T0), later).rival().camp();

        assertNotEquals(a.buildings(), b.buildings());
    }

    @Test
    void catchingUpInStepsGivesTheSameRivalAsCatchingUpAtOnce() {
        Rival rival = turns.newRival(Difficulty.NORMAL, SEED, T0);
        Churn churn = churnRules.newChurn(T0);
        Instant mid = T0.plus(Duration.ofMinutes(97));
        Instant end = T0.plus(Duration.ofHours(5));

        RivalTurns.Progress once = turns.catchUp(rival, churn, end);
        RivalTurns.Progress first = turns.catchUp(rival, churn, mid);
        RivalTurns.Progress second = turns.catchUp(first.rival(), first.churn(), end);

        assertEquals(once.rival().turnsTaken(), second.rival().turnsTaken());
        assertEquals(once.rival().camp().buildings(), second.rival().camp().buildings());
        assertEquals(once.rival().camp().army(), second.rival().camp().army());
        assertEquals(once.churn().progress(), second.churn().progress(), DELTA);
    }

    @Test
    void itMatchesThePlayersPullWhenTheRopeIsIdle() {
        Camp rivalCamp = campWithRopePost(Faction.ASURA);
        Camp playerCamp = campWithRopePost(Faction.DEVA);
        Instant now = T0.plus(Duration.ofHours(1));
        Churn churn = churnRules.newChurn(now);

        assertEquals(1, director.workersWanted(rivalCamp, churn, normal, now), "the minimum while the player is idle");

        // Three deva workers pull 150 an hour; asura workers pull 65 each, so three match it.
        Churn playerPulling = churnRules.apply(churn, playerCamp, new StartShift(Faction.DEVA, 3), now).churn();
        assertEquals(3, director.workersWanted(rivalCamp, playerPulling, normal, now));

        RivalPacing easy = RivalPacing.standard(Difficulty.EASY);
        // 0.7 x 150 = 105 an hour: two asura workers.
        assertEquals(2, director.workersWanted(rivalCamp, playerPulling, easy, now));
    }

    @Test
    void itDropsBackToTheMinimumOnceFarEnoughAhead() {
        Camp rivalCamp = campWithRopePost(Faction.ASURA);
        Camp playerCamp = campWithRopePost(Faction.DEVA);
        Instant start = T0.plus(Duration.ofHours(1));
        // The rival pulls alone for a shift: 3 x 65 x 2h = 390 points ahead.
        Churn churn = churnRules.apply(churnRules.newChurn(start), rivalCamp, new StartShift(Faction.ASURA, 3), start).churn();
        Instant afterShift = start.plus(Duration.ofHours(2));
        churn = churnRules.settle(churn, afterShift).churn();
        churn = churnRules.apply(churn, playerCamp, new StartShift(Faction.DEVA, 3), afterShift).churn();

        assertEquals(1, director.workersWanted(rivalCamp, churn, normal, afterShift));
        assertEquals(3, director.workersWanted(rivalCamp, churn, RivalPacing.standard(Difficulty.HARD), afterShift),
                "hard lets it get further ahead");
    }

    @Test
    void itSendsNoWorkersWithoutARopePostOrWhileAShiftRuns() {
        Camp bare = rules.newCamp(Faction.ASURA, T0);
        assertEquals(0, director.workersWanted(bare, churnRules.newChurn(T0), normal, T0));

        Camp rivalCamp = campWithRopePost(Faction.ASURA);
        Instant now = T0.plus(Duration.ofHours(1));
        Churn pulling = churnRules.apply(churnRules.newChurn(now), rivalCamp, new StartShift(Faction.ASURA, 1), now).churn();
        assertEquals(0, director.workersWanted(rivalCamp, pulling, normal, now));
    }

    @Test
    void itFollowsTheBuildOrderStepByStep() {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        assertEquals(BuildStep.build(BuildingType.FIELDS, 1), director.nextStep(camp, normal).orElseThrow());

        RivalDirector.Turn turn = director.takeTurn(camp, churnRules.newChurn(T0), normal, T0, new SplittableRandom(1));
        assertEquals(BuildStep.build(BuildingType.TIMBER_YARD, 1), director.nextStep(turn.camp(), normal).orElseThrow(),
                "a building under construction counts as done");
    }

    @Test
    void itNeverBuildsOnTopOfAnotherBuilding() {
        Camp camp = turns.catchUp(turns.newRival(Difficulty.HARD, 7, T0), churnRules.newChurn(T0),
                T0.plus(Duration.ofHours(12))).rival().camp();
        BuildingCatalog catalog = rules.catalog();
        for (Building a : camp.buildings()) {
            for (Building b : camp.buildings()) {
                if (a == b) {
                    continue;
                }
                var sa = catalog.spec(a.type());
                var sb = catalog.spec(b.type());
                boolean overlaps = a.x() < b.x() + sb.width() && b.x() < a.x() + sa.width()
                        && a.y() < b.y() + sb.height() && b.y() < a.y() + sa.height();
                assertFalse(overlaps, a.id() + " overlaps " + b.id());
            }
        }
    }

    @Test
    void aLongAbsenceRunsAtMostTheCatchUpLimit() {
        Rival rival = turns.newRival(Difficulty.NORMAL, SEED, T0);
        Instant monthLater = T0.plus(Duration.ofDays(30));

        RivalTurns.Progress progress = turns.catchUp(rival, churnRules.newChurn(T0), monthLater);

        assertTrue(progress.turnsRun() <= normal.maxCatchUpTurns());
        assertTrue(progress.rival().nextTurnAt().isAfter(monthLater));
        assertTrue(progress.rival().camp().sabha().level() >= 2, "it kept building through the gap");
        assertTrue(progress.churn().atLimit(), "the meter reached Kamadhenu and stopped");
        assertNull(progress.churn().side(Faction.DEVA).shift());
    }

    @Test
    void eachSideTrainsOnlyItsOwnUnits() {
        Camp deva = campWithBarracks(Faction.DEVA);
        Camp asura = campWithBarracks(Faction.ASURA);
        Instant now = T0.plus(Duration.ofHours(1));

        RuleViolation devaRefused = assertThrows(RuleViolation.class,
                () -> rules.apply(deva, new TrainUnits(UnitType.DANAVA_WARRIOR, 1), now));
        assertEquals(RuleViolation.Reason.WRONG_FACTION, devaRefused.reason());
        RuleViolation asuraRefused = assertThrows(RuleViolation.class,
                () -> rules.apply(asura, new TrainUnits(UnitType.GUARDIAN, 1), now));
        assertEquals(RuleViolation.Reason.WRONG_FACTION, asuraRefused.reason());

        Camp trained = rules.apply(asura, new TrainUnits(UnitType.DANAVA_WARRIOR, 2), now).camp();
        assertEquals(1, trained.army().queue().size());
    }

    @Test
    void theRivalOnlyEverChangesTheAsuraSideOfTheMeter() {
        Camp playerCamp = campWithRopePost(Faction.DEVA);
        Instant now = T0.plus(Duration.ofHours(1));
        Churn churn = churnRules.apply(churnRules.newChurn(T0), playerCamp, new StartShift(Faction.DEVA, 2), now).churn();
        Rival rival = turns.newRival(Difficulty.NORMAL, SEED, T0);

        RivalTurns.Progress progress = turns.catchUp(rival, churn, now.plus(Duration.ofHours(1)));

        // The player's shift is untouched: 2 workers x 50 an hour for the hour since it started.
        assertEquals(2, progress.churn().side(Faction.DEVA).shift().workers());
        assertEquals(100, progress.churn().side(Faction.DEVA).totalPull(), DELTA);
    }

    private Camp campWithRopePost(Faction faction) {
        Camp camp = rules.newCamp(faction, T0);
        camp = rules.apply(camp, new PlaceBuilding(BuildingType.ROPE_POST, 0, 0), T0).camp();
        return rules.settle(camp, T0.plus(Duration.ofHours(1))).camp();
    }

    private Camp campWithBarracks(Faction faction) {
        Camp camp = rules.newCamp(faction, T0);
        camp = rules.apply(camp, new PlaceBuilding(BuildingType.BARRACKS, 0, 0), T0).camp();
        return rules.settle(camp, T0.plus(Duration.ofHours(1))).camp();
    }

    // ---------------------------------------------------------------- chapter two

    /** An asura camp with a level 2 Sabha, a barracks, a stable and full stores. */
    private Camp chapterTwoCamp() {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        java.util.List<Building> buildings = new java.util.ArrayList<>(camp.buildings());
        buildings.replaceAll(b -> b.type() == BuildingType.SABHA
                ? new Building(b.id(), b.type(), b.x(), b.y(), 2, null) : b);
        buildings.add(new Building("b2", BuildingType.BARRACKS, 0, 0, 1, null));
        buildings.add(new Building("b3", BuildingType.STABLE, 0, 4, 1, null));
        camp = camp.withBuildings(buildings).withBuilders(2);
        java.util.Map<com.churnofages.rules.model.Resource, com.churnofages.rules.model.ResourceStock> rich =
                new java.util.EnumMap<>(com.churnofages.rules.model.Resource.class);
        for (com.churnofages.rules.model.Resource r : com.churnofages.rules.model.Resource.values()) {
            rich.put(r, new com.churnofages.rules.model.ResourceStock(3_000, 0, T0));
        }
        return camp.withResources(rich);
    }

    @Test
    void chapterOnePacingIsUnchangedAndChapterTwoAddsTheStable() {
        assertEquals(normal, normal.forChapter(1));
        RivalPacing two = normal.forChapter(2);
        assertEquals(normal.buildOrder().size() + RivalPacing.CHAPTER_TWO_STEPS.size(), two.buildOrder().size());
        assertTrue(two.buildOrder().stream().anyMatch(st -> st.type() == BuildingType.STABLE));
        assertTrue(two.raiderShare() > 0);
        assertEquals(1.3, two.sprintMatch(), DELTA);
    }

    @Test
    void inChapterThreeTheRivalBuildsARitualGroundFirstAndDoesntSprint() {
        RivalPacing three = normal.forChapter(3);
        int afterChapterOne = normal.buildOrder().size();
        assertEquals(afterChapterOne + RivalPacing.CHAPTER_TWO_STEPS.size() + RivalPacing.CHAPTER_THREE_STEPS.size(),
                three.buildOrder().size());
        assertEquals(BuildingType.RITUAL_GROUND, three.buildOrder().get(afterChapterOne).type());
        assertEquals(new BuildStep(BuildingType.RITUAL_GROUND, 1, 2), three.buildOrder().getLast());
        assertEquals(normal.pullMatch(), three.sprintMatch(), DELTA);
    }

    @Test
    void inTheFinaleTheRivalSprintsForTheAmritaAndHardForgesArmourThree() {
        RivalPacing seven = normal.forChapter(7);
        assertEquals(normal.pullMatch() + 0.3, seven.sprintMatch(), DELTA);
        assertEquals(RivalPacing.NORMAL_FORGE, seven.forgeOrder());
        RivalPacing hard = RivalPacing.standard(Difficulty.HARD).forChapter(7);
        assertEquals(6, hard.forgeOrder().size());
        assertEquals(ForgeLine.ARMOR, hard.forgeOrder().getLast());
        assertEquals(RivalPacing.HARD_FORGE, RivalPacing.standard(Difficulty.HARD).forChapter(6).forgeOrder());
    }

    @Test
    void inChapterSixTheRivalSprintsForTheKalpavriksha() {
        RivalPacing six = normal.forChapter(6);
        assertEquals(normal.pullMatch() + 0.3, six.sprintMatch(), DELTA);
        assertTrue(six.buildOrder().stream().anyMatch(st -> st.type() == BuildingType.SIEGE_WORKSHOP));
    }

    @Test
    void inChapterFourTheRivalSprintsForAiravataAgain() {
        RivalPacing four = normal.forChapter(4);
        assertEquals(normal.pullMatch() + 0.3, four.sprintMatch(), DELTA);
        assertTrue(four.buildOrder().stream().anyMatch(st -> st.type() == BuildingType.RITUAL_GROUND));
    }

    @Test
    void inChapterTwoTheRivalTrainsNightRaidersAtItsStable() {
        RivalDirector.Turn turn = director.takeTurn(chapterTwoCamp(), churnRules.newChurn(T0).withLimit(3_000),
                normal.forChapter(2), T0, new SplittableRandom(SEED));

        assertTrue(turn.moves().stream().anyMatch(m -> m.kind() == Kind.TRAIN && m.unit() == UnitType.NIGHT_RAIDER),
                "moves: " + turn.moves());
        assertTrue(turn.moves().stream().anyMatch(m -> m.kind() == Kind.TRAIN && m.unit() == UnitType.DANAVA_WARRIOR));
        // Chapter one's pacing never trains riders.
        RivalDirector.Turn one = director.takeTurn(chapterTwoCamp(), churnRules.newChurn(T0), normal, T0,
                new SplittableRandom(SEED));
        assertFalse(one.moves().stream().anyMatch(m -> m.unit() == UnitType.NIGHT_RAIDER));
    }

    @Test
    void closeToTheTreasureTheRivalSprintsPastItsLeadCap() {
        Camp camp = campWithRopePost(Faction.ASURA);
        Camp player = campWithRopePost(Faction.DEVA);
        Instant now = T0.plus(Duration.ofHours(1));
        // The player pulls with 3 workers; the rival is already well ahead in total pull.
        Churn churn = churnRules.newChurn(T0).withLimit(3_000);
        churn = new Churn(2_600, 3_000, now, churn.sides(), churn.risen());
        churn = churnRules.apply(churn, player, new StartShift(Faction.DEVA, 3), now).churn();
        churn = churn.withSide(Faction.ASURA, new com.churnofages.rules.churn.SidePull(null, 0, 5_000));

        assertEquals(normal.minWorkers(), director.workersWanted(camp, churn, normal, now));
        RivalPacing two = normal.forChapter(2);
        assertTrue(director.sprinting(churn, two));
        assertEquals(3, director.workersWanted(camp, churn, two, now), "3 slots at the rope post, all sent");
    }
}
