package com.churnofages.rules.catalog;

import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;

import java.time.Duration;
import java.util.List;

/**
 * How far ahead the watchtower sees the rival's raids coming, by its level: a level 1 tower warns
 * two minutes before the asuras land, level 2 four minutes, level 3 six.
 *
 * @param warnings how far ahead each level warns, level 1 first
 */
public record Watchtower(List<Duration> warnings) {

    public Watchtower {
        warnings = List.copyOf(warnings);
    }

    public static Watchtower standard() {
        return new Watchtower(List.of(Duration.ofMinutes(2), Duration.ofMinutes(4), Duration.ofMinutes(6)));
    }

    /** How far ahead a tower of {@code level} warns; zero with no finished tower. */
    public Duration warning(int level) {
        if (level <= 0) {
            return Duration.ZERO;
        }
        return warnings.get(Math.min(level, warnings.size()) - 1);
    }

    /** How far ahead the camp's highest finished watchtower warns; zero without one. */
    public Duration warning(Camp camp) {
        return warning(level(camp));
    }

    /** The level of the camp's highest finished watchtower; 0 without one. */
    public static int level(Camp camp) {
        return camp.buildings().stream()
                .filter(b -> b.type() == BuildingType.WATCHTOWER)
                .mapToInt(Building::level)
                .max().orElse(0);
    }
}
