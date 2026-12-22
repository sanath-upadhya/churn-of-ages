package com.churnofages.rules.raid;

import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.UnitType;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;
import java.util.Map;

/**
 * The numbers that run a live raid. Every value in {@link #standard()} is a placeholder to tune
 * in playtests: the design doc sets how a raid plays, not these numbers.
 *
 * @param tickMillis          how much game time one battle step covers
 * @param durationTicks       the raid timer, in steps
 * @param maxDropPerInput     the most troops one drop puts down ("a few at a time")
 * @param dropZoneDepth       how far in from the map's edge troops may be dropped, in tiles
 * @param attackerSight       raiders fight a defender this close instead of going for buildings
 * @param defenderSight       defenders leave their post for a raider this close
 * @param meleeReach          how close a hand-to-hand fighter must be to strike, in tiles
 * @param speed               tiles per second, by unit type
 * @param buildingHitpoints   hitpoints of a level 1 building, by type
 * @param hitpointsPerLevel   each level above 1 adds this share of the level 1 hitpoints
 * @param lootShare           share of the defender's stored grain and timber taken at 100% destruction
 * @param victoryPercent      destruction that wins the raid even if the Sabha stands
 * @param riders              unit types that ride past defenders to fields and timber yards, and charge
 * @param chargeDistance      how far a rider must run, in tiles, for its next blow to be a charge
 * @param chargeBlowSeconds   a charge lands this many seconds of the rider's damage at once
 * @param lootBonus           extra loot share by unit type: a raid's loot grows by each type's
 *                            bonus times its share of the troops brought (night raiders +50%)
 * @param poisonDamagePerSecond what Halahala does to a troop standing on a poisoned tile, either side's
 * @param asuraChampion       Durjaya, the asura champion, from chapter three on
 * @param asuraAstra          his astra, the Vayavyastra
 * @param siege               siege unit types, each with how many times its usual damage it deals
 *                            to walls and buildings. They never fight troops, and go for walls first
 * @param siegeSight          a siege unit goes for a standing wall this close before anything else
 */
public record RaidSettings(
        long tickMillis,
        int durationTicks,
        int maxDropPerInput,
        double dropZoneDepth,
        double attackerSight,
        double defenderSight,
        double meleeReach,
        Map<UnitType, Double> speed,
        ChampionSpec champion,
        AstraSpec astra,
        Map<BuildingType, Integer> buildingHitpoints,
        double hitpointsPerLevel,
        double lootShare,
        int victoryPercent,
        Set<UnitType> riders,
        double chargeDistance,
        double chargeBlowSeconds,
        Map<UnitType, Double> lootBonus,
        double poisonDamagePerSecond,
        ChampionSpec asuraChampion,
        AstraSpec asuraAstra,
        Map<UnitType, Double> siege,
        double siegeSight) {

    /** Settings with no siege units. */
    public RaidSettings(long tickMillis, int durationTicks, int maxDropPerInput, double dropZoneDepth,
                        double attackerSight, double defenderSight, double meleeReach, Map<UnitType, Double> speed,
                        ChampionSpec champion, AstraSpec astra, Map<BuildingType, Integer> buildingHitpoints,
                        double hitpointsPerLevel, double lootShare, int victoryPercent, Set<UnitType> riders,
                        double chargeDistance, double chargeBlowSeconds, Map<UnitType, Double> lootBonus,
                        double poisonDamagePerSecond, ChampionSpec asuraChampion, AstraSpec asuraAstra) {
        this(tickMillis, durationTicks, maxDropPerInput, dropZoneDepth, attackerSight, defenderSight, meleeReach, speed,
                champion, astra, buildingHitpoints, hitpointsPerLevel, lootShare, victoryPercent, riders,
                chargeDistance, chargeBlowSeconds, lootBonus, poisonDamagePerSecond, asuraChampion, asuraAstra,
                Map.of(), 0);
    }

    public RaidSettings {
        siege = Map.copyOf(siege);
        lootBonus = Map.copyOf(lootBonus);
        riders = riders.isEmpty() ? Set.of() : Set.copyOf(riders);
        speed = Map.copyOf(speed);
        buildingHitpoints = Map.copyOf(buildingHitpoints);
        for (UnitType type : UnitType.values()) {
            if (!speed.containsKey(type)) {
                throw new IllegalArgumentException("Raid settings are missing a speed for " + type);
            }
        }
        for (BuildingType type : BuildingType.values()) {
            if (!buildingHitpoints.containsKey(type)) {
                throw new IllegalArgumentException("Raid settings are missing hitpoints for " + type);
            }
        }
    }

    /**
     * The deva champion who joins every raid. An original character, not a deity, as the design
     * doc asks. Comes back after every raid, even if they fell.
     */
    public record ChampionSpec(String name, String description, int hitpoints, int damagePerSecond, int range,
                               double speed) {
    }

    /**
     * The champion's divine weapon: one blast per raid, fired where the player chooses.
     *
     * @param push how far, in tiles, the blast throws back the enemy troops it hits
     */
    public record AstraSpec(String name, String description, double radius, int unitDamage, int buildingDamage,
                            double push) {

        /** An astra that throws nobody back. */
        public AstraSpec(String name, String description, double radius, int unitDamage, int buildingDamage) {
            this(name, description, radius, unitDamage, buildingDamage, 0);
        }
    }

    /** The champion of this faction: Vira for the devas, Durjaya for the asuras. */
    public ChampionSpec champion(com.churnofages.rules.model.Faction faction) {
        return faction == com.churnofages.rules.model.Faction.ASURA ? asuraChampion : champion;
    }

    /** The astra of this faction's champion: the Agneyastra or the Vayavyastra. */
    public AstraSpec astra(com.churnofages.rules.model.Faction faction) {
        return faction == com.churnofages.rules.model.Faction.ASURA ? asuraAstra : astra;
    }

    public double tickSeconds() {
        return tickMillis / 1000.0;
    }

    /** Hitpoints of a building of this type and finished level; one still being built has half. */
    public double hitpoints(BuildingType type, int level) {
        int base = buildingHitpoints.get(type);
        if (level < 1) {
            return base * 0.5;
        }
        return base * (1 + hitpointsPerLevel * (level - 1));
    }

    public static RaidSettings standard() {
        Map<UnitType, Double> speed = new EnumMap<>(UnitType.class);
        speed.put(UnitType.GUARDIAN, 1.0);
        speed.put(UnitType.SKY_ARCHER, 1.2);
        speed.put(UnitType.DANAVA_WARRIOR, 1.1);
        speed.put(UnitType.DAITYA_SLINGER, 1.2);
        speed.put(UnitType.GANDHARVA_RIDER, 2.0);
        speed.put(UnitType.NIGHT_RAIDER, 2.1);
        speed.put(UnitType.GAJA_RAM, 0.6);
        speed.put(UnitType.ASHMA_YANTRA, 0.5);
        Map<BuildingType, Integer> hitpoints = new EnumMap<>(BuildingType.class);
        hitpoints.put(BuildingType.SABHA, 1_500);
        hitpoints.put(BuildingType.FIELDS, 400);
        hitpoints.put(BuildingType.TIMBER_YARD, 400);
        hitpoints.put(BuildingType.BARRACKS, 600);
        hitpoints.put(BuildingType.WALL, 300);
        hitpoints.put(BuildingType.ROPE_POST, 500);
        // Placeholder: the ward on the shore altar.
        hitpoints.put(BuildingType.ALTAR, 1_200);
        hitpoints.put(BuildingType.STABLE, 600);
        // The dais can't be broken; it needs a number all the same. Each snare stake: a placeholder.
        hitpoints.put(BuildingType.DAIS, 1);
        hitpoints.put(BuildingType.SNARE, 500);
        hitpoints.put(BuildingType.STOCKADE, 700);
        hitpoints.put(BuildingType.STOCKADE_GATE, 900);
        // The gem's altar can't be harmed, like the dais; each seal stone: a placeholder.
        hitpoints.put(BuildingType.GEM_ALTAR, 1);
        hitpoints.put(BuildingType.SEAL_STONE, 600);
        // The tree's altar has the shore altar's ward; its hedge is lighter than the stockade.
        hitpoints.put(BuildingType.TREE_ALTAR, 1_200);
        hitpoints.put(BuildingType.THORN_HEDGE, 400);
        hitpoints.put(BuildingType.THORN_GATE, 600);
        hitpoints.put(BuildingType.RITUAL_GROUND, 500);
        hitpoints.put(BuildingType.SIEGE_WORKSHOP, 700);
        hitpoints.put(BuildingType.ORE_PIT, 500);
        hitpoints.put(BuildingType.FORGE, 600);
        hitpoints.put(BuildingType.WATCHTOWER, 600);
        hitpoints.put(BuildingType.KALPA_ALTAR, 1_500);
        hitpoints.put(BuildingType.FIRE_BRAZIER, 500);
        hitpoints.put(BuildingType.AMRITA_ALTAR, 2_000);
        return new RaidSettings(
                100,
                1_800,
                3,
                2.0,
                3.0,
                5.0,
                0.6,
                speed,
                new ChampionSpec("Vira", "The deva champion. Tough and hard-hitting, and carries the Agneyastra.",
                        600, 30, 1, 1.1),
                new AstraSpec("Agneyastra", "A blast of divine fire that burns every asura and building in a circle.",
                        2.5, 200, 300),
                hitpoints,
                0.5,
                0.4,
                50,
                EnumSet.of(UnitType.GANDHARVA_RIDER, UnitType.NIGHT_RAIDER),
                3.0,
                3.0,
                Map.of(UnitType.NIGHT_RAIDER, 0.5),
                3.0,
                new ChampionSpec("Durjaya", "The asura champion. Leads the asuras' raids and guards their Sabha, and carries the Vayavyastra.",
                        650, 22, 1, 1.0),
                new AstraSpec("Vayavyastra", "A gust of divine wind that strikes every deva and building in a circle and throws the devas back.",
                        2.5, 90, 80, 1.0),
                Map.of(UnitType.GAJA_RAM, 4.0, UnitType.ASHMA_YANTRA, 3.0),
                6.0);
    }

    /** Whether this unit is a siege unit: it breaks walls and buildings, and never fights troops. */
    public boolean isSiege(UnitType type) {
        return type != null && siege.containsKey(type);
    }

    /** How many times its usual damage this unit deals to walls and buildings: 1 for any but siege units. */
    public double structureMultiplier(UnitType type) {
        return type == null ? 1 : siege.getOrDefault(type, 1.0);
    }

    public boolean isRider(UnitType type) {
        return riders.contains(type);
    }
}
