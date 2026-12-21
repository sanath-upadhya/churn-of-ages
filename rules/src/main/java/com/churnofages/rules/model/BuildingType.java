package com.churnofages.rules.model;

/**
 * The camp's buildings, and the shore altar where treasures rise. Nobody builds the altar: it
 * only stands on the map of an altar raid. The stable comes with chapter two, and so do the shore
 * dais, where the seven-headed horse stands, and the asura snare stakes that hold it: like the
 * altar, they stand only on a treasure raid's map. The ritual ground, which makes and stores
 * tapas, comes with chapter three. The siege workshop, which builds siege units, comes with
 * chapter four.
 */
public enum BuildingType {
    SABHA,
    FIELDS,
    TIMBER_YARD,
    BARRACKS,
    WALL,
    ROPE_POST,
    ALTAR,
    STABLE,
    DAIS,
    SNARE,
    RITUAL_GROUND,
    SIEGE_WORKSHOP,
    /** A stake of the stockade round the shore altar on Airavata's raid map. Never built in a camp. */
    STOCKADE,
    /** The stockade's gate. */
    STOCKADE_GATE
}
