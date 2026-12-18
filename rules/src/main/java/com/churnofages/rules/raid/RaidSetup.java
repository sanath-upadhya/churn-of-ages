package com.churnofages.rules.raid;

import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.UnitType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Everything a raid starts from. With the raid's inputs, this replays the battle exactly.
 *
 * @param seed      fixes where the defenders stand
 * @param defender  the defending camp as it was when the raid began, settled to that moment
 * @param attackers the troops the raider brought, by type; the champion always comes too
 */
public record RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers) {

    public RaidSetup {
        Map<UnitType, Integer> copy = new EnumMap<>(UnitType.class);
        attackers.forEach((type, count) -> {
            if (count != null && count > 0) {
                copy.put(type, count);
            }
        });
        attackers = Map.copyOf(copy);
    }

    public int brought(UnitType type) {
        return attackers.getOrDefault(type, 0);
    }
}
