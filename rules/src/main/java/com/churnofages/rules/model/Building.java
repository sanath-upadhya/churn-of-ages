package com.churnofages.rules.model;

import java.time.Instant;

/**
 * A building on the camp map. {@code level} is the finished level; a building that has
 * just been placed is level 0 until its first build finishes. While
 * {@code upgradeFinishesAt} is set, the building is being raised to {@code level + 1}.
 *
 * @param job the builder job this build is part of, when one builder works on several buildings
 *            at once (a run of walls, or every wall raised together); null when the build is its own
 */
public record Building(String id, BuildingType type, int x, int y, int level, Instant upgradeFinishesAt, String job) {

    public Building(String id, BuildingType type, int x, int y, int level, Instant upgradeFinishesAt) {
        this(id, type, x, y, level, upgradeFinishesAt, null);
    }

    public boolean isUpgrading() {
        return upgradeFinishesAt != null;
    }

    public int targetLevel() {
        return isUpgrading() ? level + 1 : level;
    }

    /** The builder job keeping this building busy: its own id, or the shared job it is part of. */
    public String builderJob() {
        return job != null ? job : id;
    }

    public Building startUpgrade(Instant finishesAt) {
        return new Building(id, type, x, y, level, finishesAt, null);
    }

    /** Starts this building's next level as part of a shared builder job. */
    public Building startUpgrade(Instant finishesAt, String sharedJob) {
        return new Building(id, type, x, y, level, finishesAt, sharedJob);
    }

    public Building finishUpgrade() {
        return new Building(id, type, x, y, level + 1, null, null);
    }

    /** The same building standing with its top-left corner on (x, y). */
    public Building movedTo(int newX, int newY) {
        return new Building(id, type, newX, newY, level, upgradeFinishesAt, job);
    }
}
