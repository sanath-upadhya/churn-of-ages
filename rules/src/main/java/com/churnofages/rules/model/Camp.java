package com.churnofages.rules.model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One side's base camp. Immutable: every rule returns a new camp.
 *
 * @param builders           how many buildings can be under construction at once
 * @param nextBuildingNumber used to give new buildings stable ids (b1, b2, ...)
 */
public record Camp(
        Faction faction,
        int mapWidth,
        int mapHeight,
        int builders,
        long nextBuildingNumber,
        List<Building> buildings,
        Map<Resource, ResourceStock> resources) {

    public Camp {
        buildings = List.copyOf(buildings);
        resources = Map.copyOf(new EnumMap<>(resources));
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
        return buildings.stream().filter(Building::isUpgrading).count();
    }

    public ResourceStock stock(Resource resource) {
        return resources.get(resource);
    }

    public Camp withBuildings(List<Building> newBuildings) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, newBuildings, resources);
    }

    public Camp withResources(Map<Resource, ResourceStock> newResources) {
        return new Camp(faction, mapWidth, mapHeight, builders, nextBuildingNumber, buildings, newResources);
    }

    public Camp withNextBuildingNumber(long next) {
        return new Camp(faction, mapWidth, mapHeight, builders, next, buildings, resources);
    }
}
