package com.churnofages.rules;

/**
 * Where a camp's barracks and stable stand, worked out from its finished buildings.
 *
 * @param barracksLevel the highest finished barracks level; 0 when there is none yet
 * @param armySpace     housing space from every finished barracks
 * @param armyUsed      space taken by trained units and by units still in the queue
 * @param queueSlots    how many batches the barracks queue can hold
 * @param queueUsed     how many batches are in the barracks queue
 * @param stableLevel   the finished stable's level; 0 when there is none yet
 * @param riderCap      how many riders the camp may have, trained and queued
 * @param ridersUsed    riders trained and queued
 * @param stableSlots   how many batches the stable queue can hold
 * @param stableUsed    how many batches are in the stable queue
 * @param siegeLevel    the finished siege workshop's level; 0 when there is none yet
 * @param siegeCap      how many siege units the camp may have, built and queued
 * @param siegeUsed     siege units built and queued
 * @param siegeSlots    how many batches the workshop queue can hold
 * @param siegeQueued   how many batches are in the workshop queue
 */
public record TrainingStatus(int barracksLevel, int armySpace, int armyUsed, int queueSlots, int queueUsed,
                             int stableLevel, int riderCap, int ridersUsed, int stableSlots, int stableUsed,
                             int siegeLevel, int siegeCap, int siegeUsed, int siegeSlots, int siegeQueued) {

    /** A camp with no siege workshop. */
    public TrainingStatus(int barracksLevel, int armySpace, int armyUsed, int queueSlots, int queueUsed,
                          int stableLevel, int riderCap, int ridersUsed, int stableSlots, int stableUsed) {
        this(barracksLevel, armySpace, armyUsed, queueSlots, queueUsed, stableLevel, riderCap, ridersUsed, stableSlots,
                stableUsed, 0, 0, 0, 0, 0);
    }

    /** A camp with no stable. */
    public TrainingStatus(int barracksLevel, int armySpace, int armyUsed, int queueSlots, int queueUsed) {
        this(barracksLevel, armySpace, armyUsed, queueSlots, queueUsed, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }
}
