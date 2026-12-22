package com.churnofages.rules.raid;

import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Forge;
import com.churnofages.rules.model.UnitType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Everything a raid starts from. With the raid's inputs, this replays the battle exactly.
 *
 * @param seed      fixes where the defenders stand
 * @param defender  the defending camp as it was when the raid began, settled to that moment
 * @param attackers the troops the raider brought, by type; the champion always comes too
 * @param raiderSpeedPercent how much faster than usual the raider's troops and champion move, in
 *                  percent: the seven-headed horse's bonus for the side that holds it
 * @param asuraChampion whether Durjaya, the asura champion, is in this raid: leading the asura
 *                  raiders, or guarding the asura camp's Sabha. From chapter three on.
 * @param astra     how many astra blasts the raiders' champion may fire, and what extra ones cost
 * @param raiderTree whether the raider holds the Parijata tree (chapter five), so a share of its
 *                  fallen troops come back after the raid. The defender's own tree is in its camp.
 * @param raiderForge what the raider's forge has done for its troops (chapter six); only its levels count
 */
public record RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers, int raiderSpeedPercent,
                        boolean asuraChampion, AstraPower astra, boolean raiderTree, Forge raiderForge) {

    /** A raider whose forge has done nothing, as every raider before chapter six. */
    public RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers, int raiderSpeedPercent,
                     boolean asuraChampion, AstraPower astra, boolean raiderTree) {
        this(seed, defender, attackers, raiderSpeedPercent, asuraChampion, astra, raiderTree, Forge.NONE);
    }

    /** A raider without the Parijata tree. */
    public RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers, int raiderSpeedPercent,
                     boolean asuraChampion, AstraPower astra) {
        this(seed, defender, attackers, raiderSpeedPercent, asuraChampion, astra, false);
    }

    /** A raid with one free astra blast, as every raid before chapter five. */
    public RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers, int raiderSpeedPercent,
                     boolean asuraChampion) {
        this(seed, defender, attackers, raiderSpeedPercent, asuraChampion, AstraPower.ONE);
    }

    /** A raid at the usual speed. */
    public RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers) {
        this(seed, defender, attackers, 0);
    }

    /** A raid without the asura champion, as every raid was before chapter three. */
    public RaidSetup(long seed, Camp defender, Map<UnitType, Integer> attackers, int raiderSpeedPercent) {
        this(seed, defender, attackers, raiderSpeedPercent, false);
    }

    public RaidSetup {
        raiderForge = raiderForge == null ? Forge.NONE : raiderForge.levels();
        if (raiderSpeedPercent < 0) {
            throw new IllegalArgumentException("A raid can't be slowed below the usual speed");
        }
        Map<UnitType, Integer> copy = new EnumMap<>(UnitType.class);
        attackers.forEach((type, count) -> {
            if (count != null && count > 0) {
                copy.put(type, count);
            }
        });
        attackers = Map.copyOf(copy);
        astra = astra == null ? AstraPower.ONE : astra;
    }

    public int brought(UnitType type) {
        return attackers.getOrDefault(type, 0);
    }
}
