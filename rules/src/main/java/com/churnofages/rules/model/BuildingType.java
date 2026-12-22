package com.churnofages.rules.model;

/**
 * The camp's buildings, and the shore altar where treasures rise. Nobody builds the altar: it
 * only stands on the map of an altar raid. The stable comes with chapter two, and so do the shore
 * dais, where the seven-headed horse stands, and the asura snare stakes that hold it: like the
 * altar, they stand only on a treasure raid's map. The ritual ground, which makes and stores
 * tapas, comes with chapter three. The siege workshop, which builds siege units, comes with
 * chapter four. The ore pit, which digs ore, and the forge, which arms troops better, come with
 * chapter six.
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
    STOCKADE_GATE,
    /**
     * The shore altar on the Kaustubha gem's raid map (chapter five), where the gem floats bound by
     * seal stones. It can't be harmed: breaking the seals frees the gem. Never built in a camp.
     */
    GEM_ALTAR,
    /** An asura seal stone chained to the gem. Break all three to claim it. Never built in a camp. */
    SEAL_STONE,
    /**
     * The shore altar on the Parijata tree's raid map (chapter five), the tree growing from it.
     * Break its ward to claim the tree, as on chapter one's altar. Never built in a camp.
     */
    TREE_ALTAR,
    /** The asuras' thorn hedge round the tree's altar, like Airavata's stockade. Never built in a camp. */
    THORN_HEDGE,
    /** The thorn hedge's one gate. */
    THORN_GATE,
    /** Digs ore (chapter six). A 2 x 2 quarry, two a camp, from a level 3 Sabha. */
    ORE_PIT,
    /** Forges better weapons and armour for every troop (chapter six). 2 x 2, one a camp, from a level 3 Sabha. */
    FORGE,
    /** Chapter six: looks out over the camp's approaches and warns of the rival's raids before they land. */
    WATCHTOWER,
    /** The shore altar the Kalpavriksha grows from, on its raid map (chapter six). Never built in a camp. */
    KALPA_ALTAR,
    /** An asura fire brazier round the Kalpavriksha's altar: while any burns, the guards heal. Never built in a camp. */
    FIRE_BRAZIER,
    /** The shore altar the amrita's pot waits on, inside the asuras' stockade, on the finale's raid map. Never built in a camp. */
    AMRITA_ALTAR
}
