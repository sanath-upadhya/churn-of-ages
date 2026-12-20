package com.churnofages.rules.rival;

import com.churnofages.rules.Rules;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnEvent;
import com.churnofages.rules.churn.ChurnResult;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/**
 * Runs the rival on the server's clock. Like build timers, nothing ticks: the rival stores
 * when its next turn is due, and {@link #catchUp} works through every turn that fell due
 * since, in order, settling its camp and the shared meter to each turn's moment first. So a
 * player who comes back after a day finds the rival exactly where a rival that played all day
 * would be, and the meter shows both sides' pull.
 *
 * <p>Each turn's random numbers come from the rival's seed and the turn's number, so the same
 * rival, meter and time always give the same result.
 */
public final class RivalTurns {

    private final Rules rules;
    private final ChurnRules churnRules;
    private final RivalDirector director;
    private final Function<Difficulty, RivalPacing> pacing;

    public RivalTurns(Rules rules, ChurnRules churnRules, Function<Difficulty, RivalPacing> pacing) {
        this.rules = rules;
        this.churnRules = churnRules;
        this.director = new RivalDirector(rules, churnRules);
        this.pacing = pacing;
    }

    public RivalDirector director() {
        return director;
    }

    public RivalPacing pacing(Difficulty difficulty) {
        return pacing.apply(difficulty);
    }

    /** A new rival with a fresh asura camp. Its first turn is due at once. */
    public Rival newRival(Difficulty difficulty, long seed, Instant now) {
        return new Rival(difficulty, seed, rules.newCamp(Faction.ASURA, now), now, 0, List.of());
    }

    /**
     * Works through every rival turn due by {@code now}. The meter comes back settled to
     * {@code now}, and the rival's camp too, so the result is ready to show and save.
     */
    public Progress catchUp(Rival rival, Churn churn, Instant now) {
        return catchUp(rival, churn, now, 1);
    }

    /** As {@link #catchUp(Rival, Churn, Instant)}, with the rival playing {@code chapter}. */
    public Progress catchUp(Rival rival, Churn churn, Instant now, int chapter) {
        RivalPacing p = pacing.apply(rival.difficulty()).forChapter(chapter);
        List<GameEvent> campEvents = new ArrayList<>();
        List<ChurnEvent> churnEvents = new ArrayList<>();
        Rival current = rival;
        Churn meter = churn;
        int turns = 0;

        Duration stretch = stretch(rival.nextTurnAt(), now, p);
        while (!current.nextTurnAt().isAfter(now) && turns < p.maxCatchUpTurns()) {
            Instant t = current.nextTurnAt();
            // The meter may already be settled past a turn that was due; the rope can't start in the past.
            Instant ropeTime = t.isBefore(meter.asOf()) ? meter.asOf() : t;
            Camp camp = rules.settle(current.camp(), t).camp();
            ChurnResult settled = churnRules.settle(meter, ropeTime);
            churnEvents.addAll(settled.events());
            meter = settled.churn();

            RandomGenerator random = random(current);
            RivalDirector.Turn turn = director.takeTurn(camp, meter, p, ropeTime, random);
            campEvents.addAll(turn.campEvents());
            churnEvents.addAll(turn.churnEvents());
            meter = turn.churn();

            Duration wait = stretch != null ? stretch : p.turnInterval().plus(jitter(p, random));
            current = current.afterTurn(turn.camp(), t.plus(wait), turn.moves());
            turns++;
        }
        if (!current.nextTurnAt().isAfter(now)) {
            // Only reached if maxCatchUpTurns cut the loop short: carry on from now.
            current = new Rival(current.difficulty(), current.seed(), current.camp(),
                    now.plus(p.turnInterval()), current.turnsTaken(), current.recentMoves());
        }

        Camp settledCamp = rules.settle(current.camp(), now).camp();
        ChurnResult settled = churnRules.settle(meter, now);
        churnEvents.addAll(settled.events());
        return new Progress(current.withCamp(settledCamp), settled.churn(), turns, campEvents, churnEvents);
    }

    /**
     * After a long absence more turns may be due than {@link RivalPacing#maxCatchUpTurns()};
     * then the turns are spread evenly over the gap instead, so the rival still keeps building.
     */
    private static Duration stretch(Instant from, Instant now, RivalPacing p) {
        if (from.isAfter(now)) {
            return null;
        }
        Duration gap = Duration.between(from, now);
        long due = gap.toMillis() / p.turnInterval().toMillis() + 1;
        if (due <= p.maxCatchUpTurns()) {
            return null;
        }
        return Duration.ofMillis(Math.max(p.turnInterval().toMillis(), gap.toMillis() / (p.maxCatchUpTurns() - 1L)));
    }

    private static Duration jitter(RivalPacing p, RandomGenerator random) {
        long max = p.turnJitter().toMillis();
        return max <= 0 ? Duration.ZERO : Duration.ofMillis(random.nextLong(max + 1));
    }

    private static RandomGenerator random(Rival rival) {
        return new SplittableRandom(rival.seed() ^ (0x9E3779B97F4A7C15L * (rival.turnsTaken() + 1)));
    }

    /**
     * The rival and the meter after catching up, how many turns ran, and every event those
     * turns caused, in order: camp events from the rival's own camp, churn events from the
     * shared meter (including any treasure that rose while catching up).
     */
    public record Progress(Rival rival, Churn churn, int turnsRun, List<GameEvent> campEvents,
                           List<ChurnEvent> churnEvents) {
        public Progress {
            campEvents = List.copyOf(campEvents);
            churnEvents = List.copyOf(churnEvents);
        }
    }
}
