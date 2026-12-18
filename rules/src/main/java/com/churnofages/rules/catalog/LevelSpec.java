package com.churnofages.rules.catalog;

import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.Resource;

import java.time.Duration;

/**
 * What one level of a building costs, how long it takes to build, and what it gives.
 *
 * @param storageCap only the Sabha sets this; 0 for other buildings
 */
public record LevelSpec(
        int level,
        Cost cost,
        Duration buildTime,
        long grainPerHour,
        long timberPerHour,
        long storageCap) {

    public long productionPerHour(Resource resource) {
        return switch (resource) {
            case GRAIN -> grainPerHour;
            case TIMBER -> timberPerHour;
        };
    }
}
