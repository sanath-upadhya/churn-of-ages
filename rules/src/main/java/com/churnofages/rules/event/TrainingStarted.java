package com.churnofages.rules.event;

import com.churnofages.rules.model.UnitType;

import java.time.Instant;

/** A batch joined the training queue. It starts training at {@code startsAt}. */
public record TrainingStarted(Instant at, String batchId, UnitType unitType, int count, Instant startsAt,
                              Instant finishesAt) implements GameEvent {
}
