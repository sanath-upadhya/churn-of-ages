package com.churnofages.rules.catalog;

import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.UnitType;

import java.time.Duration;

/**
 * Static data for one unit type. Hitpoints, damage and range are for raids, which come in a
 * later update; the barracks screen shows them so players can compare units.
 *
 * @param cost          what one unit costs
 * @param trainTime     how long one unit takes to train
 * @param housing       how much army space one unit takes
 * @param barracksLevel the barracks level that unlocks this unit
 * @param range         attack range in tiles; 1 means it fights hand to hand
 */
public record UnitSpec(
        UnitType type,
        String name,
        String description,
        Cost cost,
        Duration trainTime,
        int housing,
        int barracksLevel,
        int hitpoints,
        int damagePerSecond,
        int range) {
}
