package com.churnofages.server.api;

import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.catalog.LevelSpec;
import com.churnofages.rules.event.BuildingPlaced;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.event.UpgradeFinished;
import com.churnofages.rules.event.UpgradeStarted;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The JSON shapes the browser receives. */
public final class Views {

    private Views() {
    }

    public record StateView(Instant serverTime, CampView camp, List<EventView> events) {
    }

    public record CampView(
            Faction faction,
            int mapWidth,
            int mapHeight,
            int builders,
            long buildersBusy,
            long storageCap,
            List<BuildingView> buildings,
            Map<Resource, ResourceView> resources) {

        static CampView of(Camp camp, long storageCap) {
            Map<Resource, ResourceView> resources = new EnumMap<>(Resource.class);
            for (Resource resource : Resource.values()) {
                ResourceStock stock = camp.stock(resource);
                resources.put(resource, new ResourceView(stock.amount(), stock.ratePerHour(), stock.asOf()));
            }
            return new CampView(camp.faction(), camp.mapWidth(), camp.mapHeight(), camp.builders(),
                    camp.buildersBusy(), storageCap,
                    camp.buildings().stream().map(BuildingView::of).toList(), resources);
        }
    }

    public record BuildingView(String id, BuildingType type, int x, int y, int level, Instant upgradeFinishesAt) {
        static BuildingView of(Building b) {
            return new BuildingView(b.id(), b.type(), b.x(), b.y(), b.level(), b.upgradeFinishesAt());
        }
    }

    public record ResourceView(double amount, double ratePerHour, Instant asOf) {
    }

    /** One line for the event log. */
    public record EventView(String type, Instant at, String buildingId, BuildingType buildingType, Integer level,
                            Instant finishesAt) {
        static EventView of(GameEvent event) {
            return switch (event) {
                case BuildingPlaced e -> new EventView("BUILDING_PLACED", e.at(), e.buildingId(), e.type(), 0, e.finishesAt());
                case UpgradeStarted e -> new EventView("UPGRADE_STARTED", e.at(), e.buildingId(), e.type(), e.toLevel(), e.finishesAt());
                case UpgradeFinished e -> new EventView("UPGRADE_FINISHED", e.at(), e.buildingId(), e.type(), e.level(), null);
            };
        }
    }

    public record CatalogView(List<BuildingSpecView> buildings) {
    }

    public record BuildingSpecView(BuildingType type, String name, String description, int width, int height,
                                   List<LevelView> levels, List<Integer> maxCountBySabhaLevel) {
        static BuildingSpecView of(BuildingSpec spec) {
            return new BuildingSpecView(spec.type(), spec.name(), spec.description(), spec.width(), spec.height(),
                    spec.levels().stream().map(LevelView::of).toList(), spec.maxCountBySabhaLevel());
        }
    }

    public record LevelView(int level, long grain, long timber, long buildSeconds, long grainPerHour,
                            long timberPerHour, long storageCap) {
        static LevelView of(LevelSpec l) {
            return new LevelView(l.level(), l.cost().grain(), l.cost().timber(), l.buildTime().toSeconds(),
                    l.grainPerHour(), l.timberPerHour(), l.storageCap());
        }
    }
}
