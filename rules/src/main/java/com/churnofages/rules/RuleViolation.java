package com.churnofages.rules;

/** A command that the rules refuse. The camp is left unchanged. */
public final class RuleViolation extends RuntimeException {

    public enum Reason {
        UNKNOWN_BUILDING,
        OUT_OF_BOUNDS,
        OVERLAPS,
        LIMIT_REACHED,
        BUILDER_BUSY,
        NO_STABLE,
        STABLE_FULL,
        ALREADY_UPGRADING,
        MAX_LEVEL,
        CAPPED_BY_SABHA,
        NOT_ENOUGH_RESOURCES,
        NO_BARRACKS,
        UNIT_LOCKED,
        BAD_COUNT,
        ARMY_FULL,
        QUEUE_FULL,
        UNKNOWN_BATCH,
        WRONG_FACTION,
        POISONED,
        NO_POISON,
        NOT_POISONED,
        NO_WORKSHOP,
        WORKSHOP_FULL,
        NOT_STRAIGHT,
        NOTHING_TO_RAISE,
        BUILDING_BUSY,
        NO_FORGE,
        FORGE_BUSY,
        FORGE_TOO_LOW,
        NO_MOHINI,
        NO_RETRY,
        FINALE_NOT_OVER,
        MOHINI_USED
    }

    private final Reason reason;

    public RuleViolation(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
