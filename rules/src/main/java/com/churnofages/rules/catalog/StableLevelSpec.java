package com.churnofages.rules.catalog;

/**
 * What one stable level gives the camp. Riders still take army space from the barracks; the
 * stable caps how many there can be and has its own training queue.
 *
 * @param riders     how many riders the camp may have, trained and queued
 * @param queueSlots how many batches can wait in the stable's queue
 */
public record StableLevelSpec(int level, int riders, int queueSlots) {
}
