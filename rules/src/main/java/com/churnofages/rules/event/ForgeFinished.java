package com.churnofages.rules.event;

import com.churnofages.rules.model.ForgeLine;

import java.time.Instant;

/** The forge finished a level of a line: every troop is better armed from now on. */
public record ForgeFinished(Instant at, ForgeLine line, int level) implements GameEvent {
}
