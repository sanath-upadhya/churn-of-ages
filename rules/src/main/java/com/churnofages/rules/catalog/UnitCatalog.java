package com.churnofages.rules.catalog;

import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;

import java.time.Duration;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Unit and barracks training data for the first playable version. The design doc names the
 * two deva units and says deva units are costly; the numbers here are starting values to tune
 * in playtests.
 */
public final class UnitCatalog {

    private final Map<UnitType, UnitSpec> units;
    private final List<BarracksLevelSpec> barracksLevels;
    private final List<StableLevelSpec> stableLevels;
    private final List<SiegeLevelSpec> siegeLevels;

    public UnitCatalog(List<UnitSpec> units, List<BarracksLevelSpec> barracksLevels) {
        this(units, barracksLevels, List.of());
    }

    public UnitCatalog(List<UnitSpec> units, List<BarracksLevelSpec> barracksLevels,
                       List<StableLevelSpec> stableLevels) {
        this(units, barracksLevels, stableLevels, List.of());
    }

    public UnitCatalog(List<UnitSpec> units, List<BarracksLevelSpec> barracksLevels,
                       List<StableLevelSpec> stableLevels, List<SiegeLevelSpec> siegeLevels) {
        Map<UnitType, UnitSpec> byType = new EnumMap<>(UnitType.class);
        for (UnitSpec spec : units) {
            byType.put(spec.type(), spec);
        }
        for (UnitType type : UnitType.values()) {
            if (!byType.containsKey(type)) {
                throw new IllegalArgumentException("Unit catalog is missing " + type);
            }
        }
        if (barracksLevels.isEmpty()) {
            throw new IllegalArgumentException("Unit catalog needs at least one barracks level");
        }
        this.units = Map.copyOf(byType);
        this.barracksLevels = List.copyOf(barracksLevels);
        this.stableLevels = List.copyOf(stableLevels);
        this.siegeLevels = List.copyOf(siegeLevels);
    }

    public List<SiegeLevelSpec> siegeLevels() {
        return siegeLevels;
    }

    /** What a siege workshop of this finished level gives; level 0 (still being built, or none) gives nothing. */
    public SiegeLevelSpec siegeLevel(int level) {
        if (level < 1 || siegeLevels.isEmpty()) {
            return new SiegeLevelSpec(0, 0, 0);
        }
        return siegeLevels.get(Math.min(level, siegeLevels.size()) - 1);
    }

    public UnitSpec spec(UnitType type) {
        return units.get(type);
    }

    public List<UnitSpec> all() {
        return Arrays.stream(UnitType.values()).map(units::get).toList();
    }

    /** The units one side can train, in catalog order. */
    public List<UnitSpec> forFaction(Faction faction) {
        return all().stream().filter(u -> u.type().faction() == faction).toList();
    }

    public List<BarracksLevelSpec> barracksLevels() {
        return barracksLevels;
    }

    public List<StableLevelSpec> stableLevels() {
        return stableLevels;
    }

    /** What a stable of this finished level gives; level 0 (still being built, or none) gives nothing. */
    public StableLevelSpec stableLevel(int level) {
        if (level < 1 || stableLevels.isEmpty()) {
            return new StableLevelSpec(0, 0, 0);
        }
        return stableLevels.get(Math.min(level, stableLevels.size()) - 1);
    }

    /** What a barracks of this finished level adds; level 0 (still being built) adds nothing. */
    public BarracksLevelSpec barracksLevel(int level) {
        if (level < 1) {
            return new BarracksLevelSpec(0, 0, 0);
        }
        return barracksLevels.get(Math.min(level, barracksLevels.size()) - 1);
    }

    public static UnitCatalog standard() {
        return new UnitCatalog(
                List.of(
                        new UnitSpec(UnitType.GUARDIAN, "Guardian",
                                "Shield-bearing deva infantry. They hold the line and soak up blows while others strike.",
                                new Cost(40, 0), Duration.ofSeconds(20), 1, 1, 120, 10, 1),
                        new UnitSpec(UnitType.SKY_ARCHER, "Sky archer",
                                "Archers who loose arrows from range. Strong behind guardians, fragile up close.",
                                new Cost(60, 20), Duration.ofSeconds(30), 1, 2, 60, 14, 4),
                        // The asura units. Placeholder numbers, like the deva ones: a little
                        // cheaper and tougher, as the design doc's asuras are (many, strong).
                        new UnitSpec(UnitType.DANAVA_WARRIOR, "Danava warrior",
                                "Asura infantry. Cheaper than guardians and hit harder, but carry no shields.",
                                new Cost(35, 0), Duration.ofSeconds(18), 1, 1, 140, 9, 1),
                        new UnitSpec(UnitType.DAITYA_SLINGER, "Daitya slinger",
                                "Asura slingers who hurl stones from range. Hard-hitting and fragile.",
                                new Cost(50, 25), Duration.ofSeconds(28), 1, 2, 55, 15, 4),
                        // Chapter two's fast units, trained at the stable. Two army spaces each.
                        new UnitSpec(UnitType.GANDHARVA_RIDER, "Gandharva rider",
                                "Fast deva riders. They ride past defenders to fields and timber yards, and their first blow after a gallop lands three times as hard.",
                                new Cost(90, 40), Duration.ofSeconds(45), 2, 1, 150, 16, 1, BuildingType.STABLE),
                        new UnitSpec(UnitType.NIGHT_RAIDER, "Night raider",
                                "Fast asura riders with torches. They ride past defenders to fields and timber yards.",
                                new Cost(80, 45), Duration.ofSeconds(40), 2, 1, 130, 18, 1, BuildingType.STABLE),
                        // Chapter four's siege units, built at the siege workshop. Four army spaces each.
                        new UnitSpec(UnitType.GAJA_RAM, "Gaja ram",
                                "A covered ram with a bronze elephant head. Slow and tough: it rolls to the nearest wall and breaks it, then the next building, and never fights troops.",
                                new Cost(150, 220), Duration.ofSeconds(90), 4, 1, 900, 20, 1, BuildingType.SIEGE_WORKSHOP),
                        new UnitSpec(UnitType.ASHMA_YANTRA, "Ashma yantra",
                                "A wooden stone-thrower on a wheeled frame. It throws stones at walls and buildings from 6 tiles away, and can't hurt troops.",
                                new Cost(140, 230), Duration.ofSeconds(90), 4, 1, 450, 25, 6, BuildingType.SIEGE_WORKSHOP)),
                List.of(
                        new BarracksLevelSpec(1, 20, 3),
                        new BarracksLevelSpec(2, 35, 4),
                        new BarracksLevelSpec(3, 50, 5)),
                List.of(
                        new StableLevelSpec(1, 4, 2),
                        new StableLevelSpec(2, 8, 3),
                        new StableLevelSpec(3, 12, 4)),
                List.of(
                        new SiegeLevelSpec(1, 2, 2),
                        new SiegeLevelSpec(2, 3, 2),
                        new SiegeLevelSpec(3, 4, 3)));
    }
}
