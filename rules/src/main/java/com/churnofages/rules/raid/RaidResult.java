package com.churnofages.rules.raid;

import com.churnofages.rules.model.UnitType;

import java.util.List;
import java.util.Map;

/**
 * How a raid ended.
 *
 * @param destructionPercent share of the defender's buildings destroyed, walls not counted
 * @param victory            the Sabha fell, or destruction reached the settings' victory percent;
 *                           on the horse's map, every snare was cut
 * @param lootGrain          grain taken from the defender's stores
 * @param lootTimber         timber taken from the defender's stores
 * @param lootTapas          tapas taken from the defender's ritual grounds
 * @param attackerLosses     the raider's troops that fell, by type
 * @param defenderLosses     the defender's troops that fell, by type
 * @param championFell       the champion fell; they still come back for the next raid
 * @param wallsBroken        ids of the defender's walls that were broken; they stay broken in its camp
 * @param astraTapas         tapas the raider owes for astra blasts after the first (chapter five on)
 * @param attackerReturned   of the raider's fallen troops, those who come back under the Parijata
 *                           tree, by type: empty unless the raider holds it
 * @param defenderReturned   the same for the defender's fallen troops
 * @param lootOre            ore taken from the defender's stores (chapter six on)
 */
public record RaidResult(
        Battle.EndReason reason,
        long endTick,
        int destructionPercent,
        boolean sabhaDestroyed,
        boolean victory,
        long lootGrain,
        long lootTimber,
        long lootTapas,
        Map<UnitType, Integer> attackerLosses,
        Map<UnitType, Integer> defenderLosses,
        boolean championFell,
        List<String> wallsBroken,
        long astraTapas,
        Map<UnitType, Integer> attackerReturned,
        Map<UnitType, Integer> defenderReturned,
        long lootOre) {

    /** A result with no ore taken, as every raid before chapter six. */
    public RaidResult(Battle.EndReason reason, long endTick, int destructionPercent, boolean sabhaDestroyed,
                      boolean victory, long lootGrain, long lootTimber, long lootTapas,
                      Map<UnitType, Integer> attackerLosses, Map<UnitType, Integer> defenderLosses, boolean championFell,
                      List<String> wallsBroken, long astraTapas, Map<UnitType, Integer> attackerReturned,
                      Map<UnitType, Integer> defenderReturned) {
        this(reason, endTick, destructionPercent, sabhaDestroyed, victory, lootGrain, lootTimber, lootTapas,
                attackerLosses, defenderLosses, championFell, wallsBroken, astraTapas, attackerReturned, defenderReturned, 0);
    }

    /** A result where no fallen troops come back, as every raid without the Parijata tree. */
    public RaidResult(Battle.EndReason reason, long endTick, int destructionPercent, boolean sabhaDestroyed,
                      boolean victory, long lootGrain, long lootTimber, long lootTapas,
                      Map<UnitType, Integer> attackerLosses, Map<UnitType, Integer> defenderLosses, boolean championFell,
                      List<String> wallsBroken, long astraTapas) {
        this(reason, endTick, destructionPercent, sabhaDestroyed, victory, lootGrain, lootTimber, lootTapas,
                attackerLosses, defenderLosses, championFell, wallsBroken, astraTapas, Map.of(), Map.of());
    }

    /** A result with no extra astra blasts paid for, as every raid before chapter five. */
    public RaidResult(Battle.EndReason reason, long endTick, int destructionPercent, boolean sabhaDestroyed,
                      boolean victory, long lootGrain, long lootTimber, long lootTapas,
                      Map<UnitType, Integer> attackerLosses, Map<UnitType, Integer> defenderLosses, boolean championFell,
                      List<String> wallsBroken) {
        this(reason, endTick, destructionPercent, sabhaDestroyed, victory, lootGrain, lootTimber, lootTapas,
                attackerLosses, defenderLosses, championFell, wallsBroken, 0);
    }

    /** A result with no walls broken, as every raid before chapter four. */
    public RaidResult(Battle.EndReason reason, long endTick, int destructionPercent, boolean sabhaDestroyed,
                      boolean victory, long lootGrain, long lootTimber, long lootTapas,
                      Map<UnitType, Integer> attackerLosses, Map<UnitType, Integer> defenderLosses, boolean championFell) {
        this(reason, endTick, destructionPercent, sabhaDestroyed, victory, lootGrain, lootTimber, lootTapas,
                attackerLosses, defenderLosses, championFell, List.of());
    }

    /** A result with no tapas taken, as every raid before chapter three. */
    public RaidResult(Battle.EndReason reason, long endTick, int destructionPercent, boolean sabhaDestroyed,
                      boolean victory, long lootGrain, long lootTimber, Map<UnitType, Integer> attackerLosses,
                      Map<UnitType, Integer> defenderLosses, boolean championFell) {
        this(reason, endTick, destructionPercent, sabhaDestroyed, victory, lootGrain, lootTimber, 0,
                attackerLosses, defenderLosses, championFell);
    }

    public RaidResult {
        attackerLosses = Map.copyOf(attackerLosses);
        defenderLosses = Map.copyOf(defenderLosses);
        wallsBroken = wallsBroken == null ? List.of() : List.copyOf(wallsBroken);
        attackerReturned = attackerReturned == null ? Map.of() : Map.copyOf(attackerReturned);
        defenderReturned = defenderReturned == null ? Map.of() : Map.copyOf(defenderReturned);
    }
}
