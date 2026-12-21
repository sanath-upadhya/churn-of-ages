package com.churnofages.rules.rival;

import com.churnofages.rules.model.BuildingType;

/**
 * One step of the rival's scripted build order: have the {@code copy}th building of a type
 * (counting from 1, oldest first) at {@code level} or higher. A building that is being raised
 * to that level already counts, so the rival moves on to the next step.
 *
 * <p>A {@link BuildingType#WALL} step means the whole ring of walls instead (see {@link RingPlanner}):
 * every tile of the ring walled and at {@code level} or higher. Its {@code copy} is always 1.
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

    /** The ring of walls, every wall at {@code level} or higher. */
    public static BuildStep ring(int level) {
        return new BuildStep(BuildingType.WALL, 1, level);
    }

    public boolean isRing() {
        return type == BuildingType.WALL;
    }
}
