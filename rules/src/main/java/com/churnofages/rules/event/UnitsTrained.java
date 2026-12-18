package com.churnofages.rules.event;

import com.churnofages.rules.model.UnitType;

import java.time.Instant;

/**
 * Units of one batch joined the army. {@code at} is when the last of them finished;
 * {@code batchDone} is true once the whole batch has trained.
 */
public record UnitsTrained(Instant at, String batchId, UnitType unitType, int count, boolean batchDone)
        implements GameEvent {
}
