package com.churnofages.rules.churn;

import com.churnofages.rules.model.Faction;

import java.time.Instant;

/** Something that happened on the rope or the meter, for the log and push notifications. */
public sealed interface ChurnEvent {

    Instant at();

    record ShiftStarted(Instant at, Faction side, int workers, Instant endsAt) implements ChurnEvent {
    }

    /** {@code recalled} is true when the side called its workers home early. */
    record ShiftEnded(Instant at, Faction side, int workers, boolean recalled) implements ChurnEvent {
    }

    record TreasureRose(Instant at, RisenTreasure risen) implements ChurnEvent {
    }

    /** The meter reached the chapter's limit and stops until the chapter moves on. */
    record MeterStopped(Instant at, double progress) implements ChurnEvent {
    }
}
