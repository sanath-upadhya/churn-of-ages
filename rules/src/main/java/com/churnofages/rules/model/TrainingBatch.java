package com.churnofages.rules.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Units of one type waiting in the barracks queue. Batches train one after another; inside a
 * batch the units finish one at a time, evenly spaced between {@code startsAt} and
 * {@code finishesAt}, so the first guardian of a batch of ten joins the army after a tenth of
 * the batch's time.
 *
 * @param delivered how many of the batch's units have already joined the army
 */
public record TrainingBatch(String id, UnitType type, int count, int delivered, Instant startsAt, Instant finishesAt) {

    public TrainingBatch {
        if (count < 1 || delivered < 0 || delivered > count) {
            throw new IllegalArgumentException("Bad batch " + id + ": " + delivered + " of " + count);
        }
        if (finishesAt.isBefore(startsAt)) {
            throw new IllegalArgumentException("Batch " + id + " finishes before it starts");
        }
    }

    public int remaining() {
        return count - delivered;
    }

    /** How long one unit of this batch takes to train. */
    public Duration perUnit() {
        return Duration.between(startsAt, finishesAt).dividedBy(count);
    }

    /** When the {@code n}th unit of the batch (1-based) joins the army. */
    public Instant unitFinishesAt(int n) {
        return n >= count ? finishesAt : startsAt.plus(perUnit().multipliedBy(n));
    }

    /** How many units have finished by {@code now}, counting ones already delivered. */
    public int finishedBy(Instant now) {
        if (!now.isBefore(finishesAt)) {
            return count;
        }
        long perUnitMillis = perUnit().toMillis();
        if (perUnitMillis <= 0 || now.isBefore(startsAt)) {
            return 0;
        }
        return (int) Math.min(count, Duration.between(startsAt, now).toMillis() / perUnitMillis);
    }

    public TrainingBatch withDelivered(int newDelivered) {
        return new TrainingBatch(id, type, count, newDelivered, startsAt, finishesAt);
    }

    public TrainingBatch movedTo(Instant newStart) {
        return new TrainingBatch(id, type, count, delivered, newStart,
                newStart.plus(Duration.between(startsAt, finishesAt)));
    }
}
