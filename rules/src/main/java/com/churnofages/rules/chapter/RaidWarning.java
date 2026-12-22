package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Forge;

import java.time.Instant;

/**
 * A raid the player's watchtower sees coming: when the asuras land, why they come, and about how
 * many troops they bring.
 *
 * @param at       when the raid lands
 * @param kind     LOOT for a raid on the camp's stores, TREASURE for one to take back a treasure the player holds
 * @param troops   how many troops the raiding party has as things stand
 * @param treasure for a TREASURE raid, the treasure it comes for; null otherwise
 * @param forge    the rival's forge levels, which its raiders fight with
 */
public record RaidWarning(Instant at, Kind kind, int troops, Treasure treasure, Forge forge) {

    public RaidWarning {
        forge = forge == null ? Forge.NONE : forge.levels();
    }

    public enum Kind { LOOT, TREASURE }
}
