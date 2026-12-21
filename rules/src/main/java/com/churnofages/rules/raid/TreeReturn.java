package com.churnofages.rules.raid;

import com.churnofages.rules.model.UnitType;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Parijata tree's bonus (chapter five): after any raid, attack or defense, a share of the
 * holder's fallen troops come back. The share is a placeholder to tune.
 */
public final class TreeReturn {

    /** One in this many fallen troops of each type comes back, rounded down. */
    public static final int ONE_IN = 3;

    private TreeReturn() {
    }

    /** Of these fallen troops, the ones who come back under the tree, by type (types with none left out). */
    public static Map<UnitType, Integer> of(Map<UnitType, Integer> fallen) {
        Map<UnitType, Integer> back = new EnumMap<>(UnitType.class);
        fallen.forEach((type, n) -> {
            int b = n == null ? 0 : n / ONE_IN;
            if (b > 0) {
                back.put(type, b);
            }
        });
        return Map.copyOf(back);
    }

    /** Fallen troops less the ones who came back: those gone for good, by type. */
    public static Map<UnitType, Integer> gone(Map<UnitType, Integer> fallen, Map<UnitType, Integer> back) {
        Map<UnitType, Integer> out = new EnumMap<>(UnitType.class);
        fallen.forEach((type, n) -> out.put(type, Math.max(0, n - back.getOrDefault(type, 0))));
        return out;
    }
}
