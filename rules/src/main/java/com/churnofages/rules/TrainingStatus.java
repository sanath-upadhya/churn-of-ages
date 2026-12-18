package com.churnofages.rules;

/**
 * Where a camp's barracks stand, worked out from its finished barracks.
 *
 * @param barracksLevel the highest finished barracks level; 0 when there is none yet
 * @param armySpace     housing space from every finished barracks
 * @param armyUsed      space taken by trained units and by units still in the queue
 * @param queueSlots    how many batches the queue can hold
 * @param queueUsed     how many batches are in the queue
 */
public record TrainingStatus(int barracksLevel, int armySpace, int armyUsed, int queueSlots, int queueUsed) {
}
