package com.churnofages.rules.churn;

import com.churnofages.rules.model.Faction;

import java.time.Instant;

/**
 * A treasure that has risen at the shore altar, and each side's pull since the one before.
 *
 * @param firstRaid the side that pulled more since the last treasure, which gets the first
 *                  raid window; null when both pulled exactly the same
 */
public record RisenTreasure(Treasure treasure, Instant roseAt, double devaPull, double asuraPull, Faction firstRaid) {
}
