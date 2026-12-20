package com.churnofages.rules.catalog;

import com.churnofages.rules.model.BuildingType;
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
 * @param barracksLevel the level of the building that trains it ({@code trainedAt}) that unlocks this unit
 * @param range         attack range in tiles; 1 means it fights hand to hand
 * @param trainedAt     the building that trains it: the barracks, or the stable for riders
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
        int range,
        BuildingType trainedAt) {

    /** A unit trained at the barracks. */
    public UnitSpec(UnitType type, String name, String description, Cost cost, Duration trainTime, int housing,
                    int barracksLevel, int hitpoints, int damagePerSecond, int range) {
        this(type, name, description, cost, trainTime, housing, barracksLevel, hitpoints, damagePerSecond, range,
                BuildingType.BARRACKS);
    }
}
