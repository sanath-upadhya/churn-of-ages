package com.churnofages.rules.event;

import java.time.Instant;

/** {@code count} walls started going up to {@code toLevel} together, as one builder job. */
public record WallsRaised(Instant at, String job, int count, int toLevel, Instant finishesAt) implements GameEvent {
}
