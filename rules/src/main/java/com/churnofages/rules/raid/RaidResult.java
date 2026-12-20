package com.churnofages.rules.raid;

import com.churnofages.rules.model.UnitType;

import java.util.Map;

/**
 * How a raid ended.
 *
 * @param destructionPercent share of the defender's buildings destroyed, walls not counted
 * @param victory            the Sabha fell, or destruction reached the settings' victory percent;
 *                           on the horse's map, every snare was cut
 * @param lootGrain          grain taken from the defender's stores
 * @param attackerLosses     the raider's troops that fell, by type
 * @param defenderLosses     the defender's troops that fell, by type
 * @param championFell       the champion fell; they still come back for the next raid
 */
public record RaidResult(
        Battle.EndReason reason,
        long endTick,
        int destructionPercent,
        boolean sabhaDestroyed,
        boolean victory,
        long lootGrain,
        long lootTimber,
        Map<UnitType, Integer> attackerLosses,
        Map<UnitType, Integer> defenderLosses,
        boolean championFell) {

    public RaidResult {
        attackerLosses = Map.copyOf(attackerLosses);
        defenderLosses = Map.copyOf(defenderLosses);
    }
}
