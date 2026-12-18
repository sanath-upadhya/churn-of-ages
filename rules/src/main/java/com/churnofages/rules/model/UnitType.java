package com.churnofages.rules.model;

/**
 * The units of the first playable version, two for each side. Each unit belongs to one side:
 * a deva camp trains guardians and sky archers, an asura camp danava warriors and daitya
 * slingers. Fast units and siege units come later.
 */
public enum UnitType {
    GUARDIAN(Faction.DEVA),
    SKY_ARCHER(Faction.DEVA),
    DANAVA_WARRIOR(Faction.ASURA),
    DAITYA_SLINGER(Faction.ASURA);

    private final Faction faction;

    UnitType(Faction faction) {
        this.faction = faction;
    }

    /** The side that trains this unit. */
    public Faction faction() {
        return faction;
    }
}
