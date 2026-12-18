package com.churnofages.rules.event;

import com.churnofages.rules.model.UnitType;

import java.time.Instant;

/** A batch left the queue; {@code count} untrained units were refunded. */
public record TrainingCancelled(Instant at, String batchId, UnitType unitType, int count) implements GameEvent {
}
