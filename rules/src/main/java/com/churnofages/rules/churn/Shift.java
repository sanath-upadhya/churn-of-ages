package com.churnofages.rules.churn;

import java.time.Instant;

/**
 * Workers stationed at a rope post. They pull from {@code startedAt} until {@code endsAt},
 * then come back to camp.
 *
 * @param pullPerHour meter points the whole shift adds per hour
 */
public record Shift(int workers, double pullPerHour, Instant startedAt, Instant endsAt) {

    public boolean isPullingAt(Instant at) {
        return !at.isBefore(startedAt) && at.isBefore(endsAt);
    }
}
