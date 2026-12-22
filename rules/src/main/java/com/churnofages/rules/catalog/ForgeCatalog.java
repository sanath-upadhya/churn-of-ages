package com.churnofages.rules.catalog;

import com.churnofages.rules.model.Cost;

import java.time.Duration;
import java.util.List;

/**
 * What the forge's work costs and gives (chapter six). Both lines, weapons and armour, share the
 * same levels. Every number here is a placeholder to tune in playtests.
 *
 * @param levels          level 1 first; a line can go as high as the forge's own level
 * @param percentPerLevel how much more damage (weapons) or hit points (armour) each level gives
 */
public record ForgeCatalog(List<ForgeLevel> levels, int percentPerLevel) {

    /** One level of a forge line: what it costs and how long the forge works on it. */
    public record ForgeLevel(int level, Cost cost, Duration time) {
    }

    public ForgeCatalog {
        levels = List.copyOf(levels);
    }

    public static ForgeCatalog standard() {
        return new ForgeCatalog(List.of(
                new ForgeLevel(1, new Cost(0, 300, 0, 200), Duration.ofMinutes(10)),
                new ForgeLevel(2, new Cost(0, 600, 0, 450), Duration.ofMinutes(25)),
                new ForgeLevel(3, new Cost(0, 1_000, 0, 900), Duration.ofMinutes(50))), 10);
    }

    public int maxLevel() {
        return levels.size();
    }

    /** Level {@code n}, from 1. */
    public ForgeLevel level(int n) {
        return levels.get(n - 1);
    }

    /** The bonus, in percent, that {@code level} of a line gives. */
    public int percent(int level) {
        return level * percentPerLevel;
    }
}
