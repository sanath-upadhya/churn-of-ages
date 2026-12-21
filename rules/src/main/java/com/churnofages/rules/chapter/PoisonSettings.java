package com.churnofages.rules.chapter;

import com.churnofages.rules.model.Cost;
import com.churnofages.rules.rival.Difficulty;

import java.time.Duration;
import java.util.Map;

/**
 * The numbers for Halahala, the poison, in chapter three. Every value is a placeholder to tune in
 * playtests.
 *
 * @param startTiles     tiles it covers in each camp when it rises, along the camp's shore edge
 * @param spreadEvery    how often it spreads one tile further in each camp
 * @param slowAtPercent  containment from which it spreads half as often
 * @param maxTiles       the most tiles it covers in one camp
 * @param goal           containment points, from both sides together, that end it
 * @param offering       what one offering costs: it adds one containment point
 * @param maxOffering    the most offerings made at once
 * @param cleansing      what cleansing one poisoned tile costs
 * @param rivalPace      the rival makes at least one offering this often, so the poison always ends
 * @param rivalMatch     the share of the player's offerings the rival matches, by difficulty
 */
public record PoisonSettings(int startTiles, Duration spreadEvery, int slowAtPercent, int maxTiles, int goal,
                             Cost offering, int maxOffering, Cost cleansing, Duration rivalPace,
                             Map<Difficulty, Double> rivalMatch) {

    public PoisonSettings {
        if (startTiles < 1 || maxTiles < startTiles || goal < 1 || spreadEvery.isNegative() || spreadEvery.isZero()
                || maxOffering < 1 || rivalPace.isNegative() || rivalPace.isZero()) {
            throw new IllegalArgumentException("Poison settings out of range");
        }
        rivalMatch = Map.copyOf(rivalMatch);
    }

    public static PoisonSettings standard() {
        return new PoisonSettings(6, Duration.ofMinutes(4), 50, 60, 100,
                new Cost(50, 0, 10), 5, new Cost(40, 0, 15), Duration.ofMinutes(20),
                Map.of(Difficulty.EASY, 0.7, Difficulty.NORMAL, 1.0, Difficulty.HARD, 1.2));
    }

    /** Containment so far, as a percentage of the goal, never above 100. */
    public int percent(int offered) {
        return (int) Math.min(100, offered * 100L / goal);
    }

    /** The share of the player's offerings the rival matches at this difficulty. */
    public double match(Difficulty difficulty) {
        return rivalMatch.getOrDefault(difficulty, 1.0);
    }
}
