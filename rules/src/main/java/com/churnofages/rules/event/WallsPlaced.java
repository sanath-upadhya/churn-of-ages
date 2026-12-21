package com.churnofages.rules.event;

import java.time.Instant;

/** A run of {@code count} walls was laid as one builder job, finishing together. */
public record WallsPlaced(Instant at, String job, int count, Instant finishesAt) implements GameEvent {
}
