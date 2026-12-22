package com.churnofages.rules.event;

import com.churnofages.rules.model.ForgeLine;

import java.time.Instant;

/** The forge started work on the next level of a line. */
public record ForgeStarted(Instant at, ForgeLine line, int toLevel, Instant finishesAt) implements GameEvent {
}
