package com.churnofages.rules.rival;

import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.ForgeLine;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static com.churnofages.rules.rival.BuildStep.build;
import static com.churnofages.rules.rival.BuildStep.raise;

/**
 * Every number that sets how the computer-run rival plays, in one place.
 *
 * <p><b>All of these are placeholders</b>, picked to make chapter one playable. The design doc
 * says only that the rival follows a scripted build order per difficulty and keeps its pull
 * near the player's; none of the values below come from it. Tune them in playtests.
 *
 * @param turnInterval        how often the rival looks at its camp and the rope
 * @param turnJitter          up to this much is added to each wait, so turns don't land like clockwork
 * @param buildOrder          the build steps, in order; the rival works on the first one not yet done
 * @param armyFillShare       share of its army space the rival keeps filled (0 to 1)
 * @param minDefenseShare     share of its army space it fills before saving grain for its next
 *                            build; above this, training only spends grain the next build doesn't need
 * @param slingerShare        share of its army it wants as daitya slingers once they unlock
 * @param maxBatch            the most units it adds to the training queue in one turn
 * @param grainReserve        grain it keeps back from building and training, so it can feed rope workers
 * @param pullMatch           how hard it pulls compared with the player's pull right now (1 = the same)
 * @param minWorkers          workers it always sends when its rope is idle, so the meter moves
 *                            even if the player stalls
 * @param leadCap             meter points it may get ahead of the player in total pull before it
 *                            drops back to {@code minWorkers}
 * @param maxCatchUpTurns     the most turns worked through in one catch-up; after a long absence the
 *                            turns are spread out to fit, so the rival keeps up without running
 *                            thousands of turns in one request
 * @param raiderShare         share of its army space it wants as night raiders once its stable stands
 * @param sprintWindow        meter points before the chapter's treasure where it starts to sprint
 * @param sprintMatch         how hard it pulls compared with the player's pull while sprinting,
 *                            ignoring {@code leadCap}, to win the first raid window
 * @param forgeOrder          the forge lines it works through once its forge stands, a level each time
 *                            a line comes up: weapons 1, armour 1, weapons 2, armour 2 on normal
 */
public record RivalPacing(
        Duration turnInterval,
        Duration turnJitter,
        List<BuildStep> buildOrder,
        double armyFillShare,
        double minDefenseShare,
        double slingerShare,
        int maxBatch,
        long grainReserve,
        double pullMatch,
        int minWorkers,
        double leadCap,
        int maxCatchUpTurns,
        double raiderShare,
        double sprintWindow,
        double sprintMatch,
        List<ForgeLine> forgeOrder) {

    /** Pacing with no forge upgrades. */
    public RivalPacing(Duration turnInterval, Duration turnJitter, List<BuildStep> buildOrder, double armyFillShare,
                       double minDefenseShare, double slingerShare, int maxBatch, long grainReserve, double pullMatch,
                       int minWorkers, double leadCap, int maxCatchUpTurns, double raiderShare, double sprintWindow,
                       double sprintMatch) {
        this(turnInterval, turnJitter, buildOrder, armyFillShare, minDefenseShare, slingerShare, maxBatch, grainReserve,
                pullMatch, minWorkers, leadCap, maxCatchUpTurns, raiderShare, sprintWindow, sprintMatch, List.of());
    }

    public RivalPacing {
        forgeOrder = List.copyOf(forgeOrder);
        buildOrder = List.copyOf(buildOrder);
        if (turnInterval.isZero() || turnInterval.isNegative()) {
            throw new IllegalArgumentException("Rival turns need a positive interval");
        }
        if (maxCatchUpTurns < 1) {
            throw new IllegalArgumentException("Rival catch-up needs at least one turn");
        }
    }

    /**
     * Placeholder pacing for each difficulty, as it plays chapter one: no riders and no sprint.
     * {@link #forChapter} adds what later chapters bring.
     */
    public static RivalPacing standard(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> new RivalPacing(Duration.ofMinutes(3), Duration.ofSeconds(45), CHAPTER_ONE_ORDER,
                    0.5, 0.2, 0.3, 5, 120, 0.7, 1, 0, 2_000, 0, 0, 0.7, EASY_FORGE);
            case NORMAL -> new RivalPacing(Duration.ofMinutes(2), Duration.ofSeconds(30), CHAPTER_ONE_ORDER,
                    0.75, 0.25, 0.4, 8, 90, 1.0, 1, 150, 2_000, 0, 0, 1.0, NORMAL_FORGE);
            case HARD -> new RivalPacing(Duration.ofSeconds(90), Duration.ofSeconds(20), CHAPTER_ONE_ORDER,
                    1.0, 0.35, 0.5, 10, 60, 1.2, 2, 400, 2_000, 0, 0, 1.2, HARD_FORGE);
        };
    }

    /**
     * This pacing as the rival plays a chapter. From chapter two its build order goes on to the
     * stable, a third of its army becomes night raiders, and in the last 5% of the meter before
     * the chapter's treasure it pulls harder than the player (0.9x easy, 1.3x normal, 1.5x hard)
     * to win the first raid window. From chapter three it builds a ritual ground for tapas. It
     * doesn't sprint in chapter three, since the poison can't be claimed, and sprints again for
     * Airavata in chapter four. From chapter four it builds a siege workshop and then its ring of
     * walls ({@link #CHAPTER_FOUR_STEPS}). From chapter six it digs ore and builds a forge
     * ({@link #CHAPTER_SIX_STEPS}), then forges its lines in {@link #forgeOrder()}. It sprints before
     * every later treasure too, the Kalpavriksha in chapter six and the amrita in the finale included.
     * In the finale (chapter seven) hard also forges armour 3. Chapter one is unchanged.
     */
    public RivalPacing forChapter(int chapter) {
        if (chapter < 2) {
            return this;
        }
        List<BuildStep> order = new ArrayList<>(buildOrder);
        if (chapter >= 3) {
            // The ritual ground comes first in chapter three: the poison is paid for in tapas.
            order.add(CHAPTER_THREE_STEPS.getFirst());
        }
        order.addAll(CHAPTER_TWO_STEPS);
        if (chapter >= 3) {
            order.addAll(CHAPTER_THREE_STEPS.subList(1, CHAPTER_THREE_STEPS.size()));
        }
        if (chapter >= 4) {
            order.addAll(CHAPTER_FOUR_STEPS);
        }
        if (chapter >= 6) {
            order.addAll(CHAPTER_SIX_STEPS);
        }
        // Nothing can be claimed from the poison in chapter three, so there is no window to sprint for.
        double sprint = chapter == 3 ? pullMatch : pullMatch + 0.3;
        List<ForgeLine> forge = forgeOrder;
        if (chapter >= 7 && forgeOrder.equals(HARD_FORGE)) {
            forge = new ArrayList<>(forgeOrder);
            forge.add(ForgeLine.ARMOR);
        }
        return new RivalPacing(turnInterval, turnJitter, order, armyFillShare, minDefenseShare, slingerShare, maxBatch,
                grainReserve, pullMatch, minWorkers, leadCap, maxCatchUpTurns, 1.0 / 3, 500, sprint, forge);
    }

    /**
     * Placeholder chapter-one build order: grain and timber first, then the rope post and
     * barracks, then a second round once the Sabha reaches level 2. Every step stays inside
     * the Sabha's building limits.
     */
    public static final List<BuildStep> CHAPTER_ONE_ORDER = List.of(
            build(BuildingType.FIELDS, 1),
            build(BuildingType.TIMBER_YARD, 1),
            build(BuildingType.ROPE_POST, 1),
            build(BuildingType.FIELDS, 2),
            build(BuildingType.BARRACKS, 1),
            build(BuildingType.TIMBER_YARD, 2),
            raise(BuildingType.SABHA, 1, 2),
            raise(BuildingType.FIELDS, 1, 2),
            raise(BuildingType.ROPE_POST, 1, 2),
            raise(BuildingType.TIMBER_YARD, 1, 2),
            raise(BuildingType.BARRACKS, 1, 2),
            raise(BuildingType.FIELDS, 2, 2),
            build(BuildingType.FIELDS, 3),
            raise(BuildingType.TIMBER_YARD, 2, 2),
            raise(BuildingType.SABHA, 1, 3),
            raise(BuildingType.ROPE_POST, 1, 3),
            raise(BuildingType.BARRACKS, 1, 3),
            raise(BuildingType.FIELDS, 1, 3),
            raise(BuildingType.FIELDS, 2, 3));

    /** Placeholder chapter-two steps, after the chapter-one order: the stable, then more fields. */
    public static final List<BuildStep> CHAPTER_TWO_STEPS = List.of(
            build(BuildingType.STABLE, 1),
            raise(BuildingType.STABLE, 1, 2),
            build(BuildingType.FIELDS, 4),
            raise(BuildingType.STABLE, 1, 3));

    /**
     * Placeholder chapter-three steps: the ritual ground, put ahead of whatever chapter two left
     * unbuilt, then its second level after the chapter-two steps.
     */
    public static final List<BuildStep> CHAPTER_THREE_STEPS = List.of(
            build(BuildingType.RITUAL_GROUND, 1),
            raise(BuildingType.RITUAL_GROUND, 1, 2));

    /**
     * Placeholder chapter-four steps: the siege workshop (its siege yard), then the ring of walls
     * around its main buildings, the workshop's second level, and the ring raised to level 2. The
     * ring comes after every building it goes around, so it doesn't have to grow later.
     */
    public static final List<BuildStep> CHAPTER_FOUR_STEPS = List.of(
            build(BuildingType.SIEGE_WORKSHOP, 1),
            BuildStep.ring(1),
            raise(BuildingType.SIEGE_WORKSHOP, 1, 2),
            BuildStep.ring(2));

    /**
     * Placeholder chapter-six steps: an ore pit, the forge, then a second ore pit. Both need a
     * level 3 Sabha, which the chapter-one order reaches.
     */
    public static final List<BuildStep> CHAPTER_SIX_STEPS = List.of(
            build(BuildingType.ORE_PIT, 1),
            build(BuildingType.FORGE, 1),
            build(BuildingType.ORE_PIT, 2));

    /** Easy stops at level 1 of each forge line. */
    public static final List<ForgeLine> EASY_FORGE = List.of(ForgeLine.WEAPONS, ForgeLine.ARMOR);

    /** Normal goes on to level 2 of each. */
    public static final List<ForgeLine> NORMAL_FORGE = List.of(ForgeLine.WEAPONS, ForgeLine.ARMOR, ForgeLine.WEAPONS,
            ForgeLine.ARMOR);

    /** Hard adds weapons 3. */
    public static final List<ForgeLine> HARD_FORGE = List.of(ForgeLine.WEAPONS, ForgeLine.ARMOR, ForgeLine.WEAPONS,
            ForgeLine.ARMOR, ForgeLine.WEAPONS);
}
