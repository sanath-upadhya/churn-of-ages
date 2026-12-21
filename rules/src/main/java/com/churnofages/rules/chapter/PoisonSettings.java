package com.churnofages.rules.chapter;

import java.time.Duration;

/**
 * The numbers for Halahala, the poison, in chapter three. Every value is a placeholder to tune in
 * playtests.
 *
 * @param startTiles     tiles it covers in each camp when it rises, along the camp's shore edge
 * @param spreadEvery    how often it spreads one tile further in each camp
 * @param slowAtPercent  containment from which it spreads half as often
 * @param maxTiles       the most tiles it covers in one camp
 * @param goal           containment points, from both sides together, that end it
 */
public record PoisonSettings(int startTiles, Duration spreadEvery, int slowAtPercent, int maxTiles, int goal) {

    public PoisonSettings {
        if (startTiles < 1 || maxTiles < startTiles || goal < 1 || spreadEvery.isNegative() || spreadEvery.isZero()) {
            throw new IllegalArgumentException("Poison settings out of range");
        }
    }

    public static PoisonSettings standard() {
        return new PoisonSettings(6, Duration.ofMinutes(4), 50, 60, 100);
    }

    /** Containment so far, as a percentage of the goal, never above 100. */
    public int percent(int offered) {
        return (int) Math.min(100, offered * 100L / goal);
    }
}
