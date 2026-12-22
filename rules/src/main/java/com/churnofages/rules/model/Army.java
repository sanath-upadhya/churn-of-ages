package com.churnofages.rules.model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A camp's trained units and its barracks training queue.
 *
 * @param units           trained units ready to defend or raid, by type
 * @param queue           batches still training, in the order they train
 * @param nextBatchNumber used to give batches stable ids (t1, t2, ...)
 * @param forge           what the camp's forge has done for these troops (chapter six)
 */
public record Army(Map<UnitType, Integer> units, List<TrainingBatch> queue, long nextBatchNumber, Forge forge) {

    public static final Army EMPTY = new Army(Map.of(), List.of(), 1);

    /** An army with nothing from the forge, as every army before chapter six. */
    public Army(Map<UnitType, Integer> units, List<TrainingBatch> queue, long nextBatchNumber) {
        this(units, queue, nextBatchNumber, Forge.NONE);
    }

    public Army {
        forge = forge == null ? Forge.NONE : forge;
        Map<UnitType, Integer> copy = new EnumMap<>(UnitType.class);
        for (UnitType type : UnitType.values()) {
            int n = units.getOrDefault(type, 0);
            if (n < 0) {
                throw new IllegalArgumentException("Negative " + type + " count");
            }
            copy.put(type, n);
        }
        units = Map.copyOf(copy);
        queue = List.copyOf(queue);
    }

    public int count(UnitType type) {
        return units.getOrDefault(type, 0);
    }

    public Army withUnits(Map<UnitType, Integer> newUnits) {
        return new Army(newUnits, queue, nextBatchNumber, forge);
    }

    public Army withQueue(List<TrainingBatch> newQueue) {
        return new Army(units, newQueue, nextBatchNumber, forge);
    }

    public Army withNextBatchNumber(long next) {
        return new Army(units, queue, next, forge);
    }

    public Army withForge(Forge newForge) {
        return new Army(units, queue, nextBatchNumber, newForge);
    }
}
