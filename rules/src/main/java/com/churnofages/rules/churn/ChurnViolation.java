package com.churnofages.rules.churn;

/** A churn command that the rules refuse. Nothing is changed. */
public final class ChurnViolation extends RuntimeException {

    public enum Reason {
        WRONG_SIDE,
        NO_ROPE_POST,
        BAD_WORKER_COUNT,
        SHIFT_RUNNING,
        NO_SHIFT,
        METER_AT_LIMIT,
        NOT_ENOUGH_GRAIN
    }

    private final Reason reason;

    public ChurnViolation(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
