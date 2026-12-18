package com.churnofages.rules.churn;

/**
 * One side's part in the churning.
 *
 * @param shift                 the workers at its rope post now, or null when none are
 * @param pullSinceLastTreasure meter points this side added since the last treasure rose;
 *                              the bigger share gets the first raid window on the next one
 * @param totalPull             meter points this side added over the whole campaign
 */
public record SidePull(Shift shift, double pullSinceLastTreasure, double totalPull) {

    public static final SidePull NONE = new SidePull(null, 0, 0);

    public SidePull withShift(Shift newShift) {
        return new SidePull(newShift, pullSinceLastTreasure, totalPull);
    }

    SidePull plusPull(double points) {
        return new SidePull(shift, pullSinceLastTreasure + points, totalPull + points);
    }

    SidePull resetSinceTreasure() {
        return new SidePull(shift, 0, totalPull);
    }
}
