package com.churnofages.rules.catalog;

/**
 * What one barracks level adds to the camp's army.
 *
 * @param armySpace   housing space for trained and queued units
 * @param queueSlots  how many batches can wait in the training queue
 */
public record BarracksLevelSpec(int level, int armySpace, int queueSlots) {
}
