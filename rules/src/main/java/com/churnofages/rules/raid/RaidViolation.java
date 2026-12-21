package com.churnofages.rules.raid;

/** A raid command that the rules refuse. Nothing is changed. */
public final class RaidViolation extends RuntimeException {

    public enum Reason {
        NO_TROOPS,
        NOT_ENOUGH_TROOPS,
        WRONG_SIDE,
        RAID_UNDER_WAY,
        NO_RAID,
        RAID_OVER,
        BAD_COUNT,
        NONE_LEFT,
        OUTSIDE_DROP_ZONE,
        OUT_OF_BOUNDS,
        CHAMPION_ALREADY_DROPPED,
        CHAMPION_NOT_ON_FIELD,
        ASTRA_USED,
        ASTRA_RECHARGING,
        ALTAR_CLOSED
    }

    private final Reason reason;

    public RaidViolation(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
