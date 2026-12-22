package com.churnofages.rules.catalog;

import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.Resource;

import java.time.Duration;

/**
 * What one level of a building costs, how long it takes to build, and what it gives.
 *
 * @param storageCap   only the Sabha sets this; 0 for other buildings. It caps grain and timber
 * @param tapasPerHour only the ritual ground makes tapas
 * @param tapasStorage only the ritual ground stores tapas: the camp's tapas cap is the sum over its ritual grounds
 * @param orePerHour   only the ore pit digs ore. Ore is stored under the Sabha's cap, like grain and timber
 */
public record LevelSpec(
        int level,
        Cost cost,
        Duration buildTime,
        long grainPerHour,
        long timberPerHour,
        long storageCap,
        long tapasPerHour,
        long tapasStorage,
        long orePerHour) {

    /** A level that makes no tapas and stores none, as every building but the ritual ground. */
    public LevelSpec(int level, Cost cost, Duration buildTime, long grainPerHour, long timberPerHour, long storageCap) {
        this(level, cost, buildTime, grainPerHour, timberPerHour, storageCap, 0, 0, 0);
    }

    /** A level that digs no ore, as every building but the ore pit. */
    public LevelSpec(int level, Cost cost, Duration buildTime, long grainPerHour, long timberPerHour, long storageCap,
                     long tapasPerHour, long tapasStorage) {
        this(level, cost, buildTime, grainPerHour, timberPerHour, storageCap, tapasPerHour, tapasStorage, 0);
    }

    public long productionPerHour(Resource resource) {
        return switch (resource) {
            case GRAIN -> grainPerHour;
            case TIMBER -> timberPerHour;
            case TAPAS -> tapasPerHour;
            case ORE -> orePerHour;
        };
    }
}
