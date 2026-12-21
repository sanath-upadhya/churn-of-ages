package com.churnofages.rules.catalog;

/**
 * What one siege workshop level gives the camp. Siege units still take army space from the
 * barracks; the workshop caps how many there can be and has its own queue.
 *
 * @param units      how many siege units the camp may have, built and queued
 * @param queueSlots how many batches can wait in the workshop's queue
 */
public record SiegeLevelSpec(int level, int units, int queueSlots) {
}
