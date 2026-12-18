package com.churnofages.rules.catalog;

import com.churnofages.rules.model.BuildingType;

import java.util.List;

/**
 * Static data for one building type.
 *
 * @param levels              level 1 first; levels.get(n - 1) describes level n
 * @param maxCountBySabhaLevel how many of this building the camp may have at each Sabha level
 */
public record BuildingSpec(
        BuildingType type,
        String name,
        String description,
        int width,
        int height,
        List<LevelSpec> levels,
        List<Integer> maxCountBySabhaLevel) {

    public BuildingSpec {
        levels = List.copyOf(levels);
        maxCountBySabhaLevel = List.copyOf(maxCountBySabhaLevel);
    }

    public int maxLevel() {
        return levels.size();
    }

    public LevelSpec level(int level) {
        if (level < 1 || level > levels.size()) {
            throw new IllegalArgumentException(type + " has no level " + level);
        }
        return levels.get(level - 1);
    }

    public int maxCount(int sabhaLevel) {
        if (sabhaLevel < 1) {
            return 0;
        }
        int index = Math.min(sabhaLevel, maxCountBySabhaLevel.size()) - 1;
        return maxCountBySabhaLevel.get(index);
    }
}
