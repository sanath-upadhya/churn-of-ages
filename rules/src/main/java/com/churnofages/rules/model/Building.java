package com.churnofages.rules.model;

import java.time.Instant;

/**
 * A building on the camp map. {@code level} is the finished level; a building that has
 * just been placed is level 0 until its first build finishes. While
 * {@code upgradeFinishesAt} is set, the building is being raised to {@code level + 1}.
 */
public record Building(String id, BuildingType type, int x, int y, int level, Instant upgradeFinishesAt) {

    public boolean isUpgrading() {
        return upgradeFinishesAt != null;
    }

    public int targetLevel() {
        return isUpgrading() ? level + 1 : level;
    }

    public Building startUpgrade(Instant finishesAt) {
        return new Building(id, type, x, y, level, finishesAt);
    }

    public Building finishUpgrade() {
        return new Building(id, type, x, y, level + 1, null);
    }
}
