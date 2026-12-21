package com.churnofages.rules.model;

import com.churnofages.rules.churn.Treasure;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * One side's base camp. Immutable: every rule returns a new camp.
 *
 * @param builders           how many buildings can be under construction at once
 * @param nextBuildingNumber used to give new buildings stable ids (b1, b2, ...)
 * @param army               trained units and the barracks training queue
 * @param treasures          treasures from the churn this camp holds now, such as Kamadhenu
 * @param poisoned           tiles Halahala's poison covers in chapter three: fields and timber yards
 *                           on them make half as much, and nothing new can be placed on them
 */
public record Camp(
        Faction faction,
        int mapWidth,
        int mapHeight,
        int builders,
        long nextBuildingNumber,
        List<Building> buildings,
        Map<Resource, ResourceStock> resources,
        Army army,
        Set<Treasure> treasures,
        Set<Tile> poisoned) {

    public Camp {
        buildings = List.copyOf(buildings);
        resources = Map.copyOf(withEveryResource(resources));
        army = army == null ? Army.EMPTY : army;
        treasures = treasures == null || treasures.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(treasures));
        poisoned = poisoned == null ? Set.of() : Set.copyOf(poisoned);
    }

    /** A camp with no poison on it. */
    public Camp(Faction faction, int mapWidth, int mapHeight, int builders, long nextBuildingNumber,
                List<Building> buildings, Map<Resource, ResourceStock> resources, Army army, Set<Treasure> treasures) {
        this(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, resources, army, treasures, Set.of());
    }

    /**
     * Every resource, with any the camp didn't have yet at 0. Camps saved before tapas existed
     * come back with none, as of the same moment as their other stores.
     */
    private static Map<Resource, ResourceStock> withEveryResource(Map<Resource, ResourceStock> resources) {
        Map<Resource, ResourceStock> all = resources.isEmpty() ? new EnumMap<>(Resource.class) : new EnumMap<>(resources);
        if (all.isEmpty() || all.size() == Resource.values().length) {
            return all;
        }
        java.time.Instant asOf = all.values().stream().map(ResourceStock::asOf)
                .min(java.util.Comparator.naturalOrder()).orElseThrow();
        for (Resource r : Resource.values()) {
            all.putIfAbsent(r, new ResourceStock(0, 0, asOf));
        }
        return all;
    }

    /** A camp that holds no treasures. */
    public Camp(Faction faction, int mapWidth, int mapHeight, int builders, long nextBuildingNumber,
                List<Building> buildings, Map<Resource, ResourceStock> resources, Army army) {
        this(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, resources, army, Set.of());
    }

    /** A camp with no units and nothing in training. */
    public Camp(Faction faction, int mapWidth, int mapHeight, int builders, long nextBuildingNumber,
                List<Building> buildings, Map<Resource, ResourceStock> resources) {
        this(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, resources, Army.EMPTY, Set.of());
    }

    public Optional<Building> building(String id) {
        return buildings.stream().filter(b -> b.id().equals(id)).findFirst();
    }

    public Building sabha() {
        return buildings.stream()
                .filter(b -> b.type() == BuildingType.SABHA)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Camp has no Sabha"));
    }

    public long count(BuildingType type) {
        return buildings.stream().filter(b -> b.type() == type).count();
    }

    public long buildersBusy() {
        // A run of walls, or every wall raised together, keeps one builder busy, not one per wall.
        return buildings.stream().filter(Building::isUpgrading).map(Building::builderJob).distinct().count();
    }

    public ResourceStock stock(Resource resource) {
        return resources.get(resource);
    }

    public Camp withBuildings(List<Building> newBuildings) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, newBuildings, resources, army, treasures, poisoned);
    }

    public Camp withResources(Map<Resource, ResourceStock> newResources) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, newResources, army, treasures, poisoned);
    }

    public Camp withArmy(Army newArmy) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, resources, newArmy, treasures, poisoned);
    }

    public boolean holds(Treasure treasure) {
        return treasures.contains(treasure);
    }

    /** Only changes what the camp holds; {@code Rules.withTreasures} also sets the new production rates. */
    public Camp withTreasures(Set<Treasure> newTreasures) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, resources, army,
                newTreasures, poisoned);
    }

    public Camp withBuilders(int newBuilders) {
        return new Camp(faction, mapWidth, mapHeight, newBuilders, nextBuildingNumber, buildings, resources, army,
                treasures, poisoned);
    }

    public Camp withNextBuildingNumber(long next) {
        return new Camp(faction, mapWidth, mapHeight, builders, next, buildings, resources, army, treasures, poisoned);
    }

    /** Only changes which tiles are poisoned; {@code Rules.withPoison} also sets the new production rates. */
    public Camp withPoisoned(Set<Tile> tiles) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, resources, army,
                treasures, tiles);
    }

    /** Whether any tile under this building is poisoned. */
    public boolean onPoison(Building building, int width, int height) {
        if (poisoned.isEmpty()) {
            return false;
        }
        for (int dx = 0; dx < width; dx++) {
            for (int dy = 0; dy < height; dy++) {
                if (poisoned.contains(new Tile(building.x() + dx, building.y() + dy))) {
                    return true;
                }
            }
        }
        return false;
    }
}
