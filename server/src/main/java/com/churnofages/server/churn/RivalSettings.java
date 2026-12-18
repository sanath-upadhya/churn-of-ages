package com.churnofages.server.churn;

import com.churnofages.rules.rival.Difficulty;

import java.util.function.LongSupplier;

/**
 * How a new campaign's rival starts.
 *
 * @param difficulty difficulty for new campaigns
 * @param seeds      where each new rival's seed comes from; tests pass a fixed one
 */
public record RivalSettings(Difficulty difficulty, LongSupplier seeds) {
}
