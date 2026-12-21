package com.churnofages.rules.model;

/**
 * The units each side trains. A deva camp trains guardians and sky archers at the barracks and,
 * from chapter two, Gandharva riders at the stable; an asura camp trains danava warriors and
 * daitya slingers, and night raiders at its stable. From chapter four a deva camp builds Gaja
 * rams at its siege workshop, and an asura camp Ashma yantras, its stone-throwers.
 */
public enum UnitType {
    GUARDIAN(Faction.DEVA),
    SKY_ARCHER(Faction.DEVA),
    DANAVA_WARRIOR(Faction.ASURA),
    DAITYA_SLINGER(Faction.ASURA),
    GANDHARVA_RIDER(Faction.DEVA),
    NIGHT_RAIDER(Faction.ASURA),
    GAJA_RAM(Faction.DEVA),
    ASHMA_YANTRA(Faction.ASURA);

    private final Faction faction;

    UnitType(Faction faction) {
        this.faction = faction;
    }

    /** The side that trains this unit. */
    public Faction faction() {
        return faction;
    }
}
