package com.churnofages.rules.rival;

import com.churnofages.rules.model.BuildingType;

/**
 * One step of the rival's scripted build order: have the {@code copy}th building of a type
 * (counting from 1, oldest first) at {@code level} or higher. A building that is being raised
 * to that level already counts, so the rival moves on to the next step.
 */
public record BuildStep(BuildingType type, int copy, int level) {

    public BuildStep {
        if (copy < 1 || level < 1) {
            throw new IllegalArgumentException("Build steps count from 1: " + type + " #" + copy + " level " + level);
        }
    }

    public static BuildStep build(BuildingType type, int copy) {
        return new BuildStep(type, copy, 1);
    }

    public static BuildStep raise(BuildingType type, int copy, int level) {
        return new BuildStep(type, copy, level);
    }
}
