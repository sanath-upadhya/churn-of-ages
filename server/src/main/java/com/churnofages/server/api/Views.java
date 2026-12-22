package com.churnofages.server.api;

import com.churnofages.rules.TrainingStatus;
import com.churnofages.rules.catalog.BarracksLevelSpec;
import com.churnofages.rules.catalog.SiegeLevelSpec;
import com.churnofages.rules.catalog.StableLevelSpec;
import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.catalog.LevelSpec;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.catalog.UnitSpec;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.event.BuildingMoved;
import com.churnofages.rules.event.BuildingPlaced;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.event.TrainingCancelled;
import com.churnofages.rules.event.TrainingStarted;
import com.churnofages.rules.event.UnitsTrained;
import com.churnofages.rules.event.UpgradeFinished;
import com.churnofages.rules.event.UpgradeStarted;
import com.churnofages.rules.event.WallsPlaced;
import com.churnofages.rules.event.WallsRaised;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.TrainingBatch;
import com.churnofages.rules.model.UnitType;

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
            long tapasCap,
            List<BuildingView> buildings,
            Map<Resource, ResourceView> resources,
            ArmyView army,
            List<Treasure> treasures,
            List<TileView> poisoned,
            int buildTimeCutPercent) {

        static CampView of(Camp camp, long storageCap, long tapasCap, TrainingStatus training) {
            Map<Resource, ResourceView> resources = new EnumMap<>(Resource.class);
            for (Resource resource : Resource.values()) {
                ResourceStock stock = camp.stock(resource);
                resources.put(resource, new ResourceView(stock.amount(), stock.ratePerHour(), stock.asOf()));
            }
            return new CampView(camp.faction(), camp.mapWidth(), camp.mapHeight(), camp.builders(),
                    camp.buildersBusy(), storageCap, tapasCap,
                    camp.buildings().stream().map(BuildingView::of).toList(), resources,
                    ArmyView.of(camp, training), camp.treasures().stream().sorted().toList(),
                    camp.poisoned().stream()
                            .sorted(java.util.Comparator.comparingInt(com.churnofages.rules.model.Tile::y)
                                    .thenComparingInt(com.churnofages.rules.model.Tile::x))
                            .map(t -> new TileView(t.x(), t.y())).toList(),
                    camp.treasures().stream().mapToInt(Treasure::buildTimeCutPercent).sum());
        }
    }

    /** One tile of a camp's map. */
    public record TileView(int x, int y) {
    }

    /**
     * Trained units, the training queue (barracks and stable batches together) and the limits.
     * {@code queueSlots} is the barracks queue's; the stable's are {@code stableSlots}, the siege
     * workshop's {@code siegeSlots}.
     */
    public record ArmyView(Map<UnitType, Integer> units, List<BatchView> queue, int barracksLevel, int armySpace,
                           int armyUsed, int queueSlots, int stableLevel, int riderCap, int ridersUsed,
                           int stableSlots, int siegeLevel, int siegeCap, int siegeUsed, int siegeSlots,
                           ForgeView forge) {
        static ArmyView of(Camp camp, TrainingStatus status) {
            // Only the camp's own side's units: a deva camp never has asura units, and the other way round.
            Map<UnitType, Integer> units = new EnumMap<>(UnitType.class);
            for (UnitType type : UnitType.values()) {
                if (type.faction() == camp.faction()) {
                    units.put(type, camp.army().count(type));
                }
            }
            return new ArmyView(units, camp.army().queue().stream().map(BatchView::of).toList(),
                    status.barracksLevel(), status.armySpace(), status.armyUsed(), status.queueSlots(),
                    status.stableLevel(), status.riderCap(), status.ridersUsed(), status.stableSlots(),
                    status.siegeLevel(), status.siegeCap(), status.siegeUsed(), status.siegeSlots(),
                    ForgeView.of(camp.army().forge()));
        }
    }

    /**
     * What the camp's forge has done (chapter six): the level each line has reached and the job
     * it is working on. {@code job} is WEAPONS or ARMOR, null when idle.
     */
    public record ForgeView(int weapons, int armor, String job, Instant jobFinishesAt) {
        public static ForgeView of(com.churnofages.rules.model.Forge f) {
            return new ForgeView(f.weapons(), f.armor(), f.job() == null ? null : f.job().name(), f.jobFinishesAt());
        }
    }

    /** {@code nextUnitAt} is when the next unit of this batch joins the army. */
    public record BatchView(String id, UnitType unitType, int count, int delivered, Instant startsAt,
                            Instant finishesAt, Instant nextUnitAt) {
        static BatchView of(TrainingBatch b) {
            return new BatchView(b.id(), b.type(), b.count(), b.delivered(), b.startsAt(), b.finishesAt(),
                    b.unitFinishesAt(b.delivered() + 1));
        }
    }

    /** job: the shared builder job this build is part of, such as a run of walls; null when it is its own. */
    public record BuildingView(String id, BuildingType type, int x, int y, int level, Instant upgradeFinishesAt,
                               String job) {
        static BuildingView of(Building b) {
            return new BuildingView(b.id(), b.type(), b.x(), b.y(), b.level(), b.upgradeFinishesAt(), b.job());
        }
    }

    public record ResourceView(double amount, double ratePerHour, Instant asOf) {
    }

    /** One line for the event log. Building events fill the building fields; training events the unit fields. */
    public record EventView(String type, Instant at, String buildingId, BuildingType buildingType, Integer level,
                            Instant finishesAt, String batchId, UnitType unitType, Integer count) {
        static EventView of(GameEvent event) {
            return switch (event) {
                case BuildingPlaced e -> building("BUILDING_PLACED", e.at(), e.buildingId(), e.type(), 0, e.finishesAt());
                case UpgradeStarted e -> building("UPGRADE_STARTED", e.at(), e.buildingId(), e.type(), e.toLevel(), e.finishesAt());
                case UpgradeFinished e -> building("UPGRADE_FINISHED", e.at(), e.buildingId(), e.type(), e.level(), null);
                case TrainingStarted e -> training("TRAINING_STARTED", e.at(), e.batchId(), e.unitType(), e.count(), e.finishesAt());
                case UnitsTrained e -> training("UNITS_TRAINED", e.at(), e.batchId(), e.unitType(), e.count(), null);
                case TrainingCancelled e -> training("TRAINING_CANCELLED", e.at(), e.batchId(), e.unitType(), e.count(), null);
                case WallsPlaced e -> new EventView("WALLS_PLACED", e.at(), e.job(), BuildingType.WALL, 0, e.finishesAt(),
                        null, null, e.count());
                case WallsRaised e -> new EventView("WALLS_RAISED", e.at(), e.job(), BuildingType.WALL, e.toLevel(),
                        e.finishesAt(), null, null, e.count());
                case BuildingMoved e -> building("BUILDING_MOVED", e.at(), e.buildingId(), e.type(), 0, null);
                case com.churnofages.rules.event.ForgeStarted e -> new EventView("FORGE_STARTED", e.at(), e.line().name(),
                        BuildingType.FORGE, e.toLevel(), e.finishesAt(), null, null, null);
                case com.churnofages.rules.event.ForgeFinished e -> new EventView("FORGE_FINISHED", e.at(), e.line().name(),
                        BuildingType.FORGE, e.level(), null, null, null, null);
            };
        }

        private static EventView building(String type, Instant at, String id, BuildingType buildingType, int level,
                                          Instant finishesAt) {
            return new EventView(type, at, id, buildingType, level, finishesAt, null, null, null);
        }

        private static EventView training(String type, Instant at, String batchId, UnitType unitType, int count,
                                          Instant finishesAt) {
            return new EventView(type, at, null, null, null, finishesAt, batchId, unitType, count);
        }
    }

    public record CatalogView(List<BuildingSpecView> buildings, TrainingCatalogView training, ForgeCatalogView forge) {
    }

    /** What each level of a forge line costs and how long it takes; each level adds {@code percentPerLevel}. */
    public record ForgeCatalogView(List<ForgeLevelView> levels, int percentPerLevel) {
        static ForgeCatalogView of(com.churnofages.rules.catalog.ForgeCatalog c) {
            return new ForgeCatalogView(c.levels().stream().map(l -> new ForgeLevelView(l.level(), l.cost().grain(),
                    l.cost().timber(), l.cost().ore(), l.time().toSeconds())).toList(), c.percentPerLevel());
        }
    }

    public record ForgeLevelView(int level, long grain, long timber, long ore, long seconds) {
    }

    public record TrainingCatalogView(List<UnitSpecView> units, List<BarracksLevelSpec> barracksLevels,
                                      List<StableLevelSpec> stableLevels, List<SiegeLevelSpec> siegeLevels) {
        /** The units one side trains, with the barracks, stable and siege workshop levels. */
        static TrainingCatalogView of(UnitCatalog catalog, Faction faction) {
            return new TrainingCatalogView(catalog.forFaction(faction).stream().map(UnitSpecView::of).toList(),
                    catalog.barracksLevels(), catalog.stableLevels(), catalog.siegeLevels());
        }
    }

    /** {@code barracksLevel} is the level of {@code trainedAt} (the barracks or the stable) that unlocks the unit. */
    public record UnitSpecView(UnitType type, String name, String description, long grain, long timber,
                               long trainSeconds, int housing, int barracksLevel, int hitpoints,
                               int damagePerSecond, int range, BuildingType trainedAt) {
        static UnitSpecView of(UnitSpec u) {
            return new UnitSpecView(u.type(), u.name(), u.description(), u.cost().grain(), u.cost().timber(),
                    u.trainTime().toSeconds(), u.housing(), u.barracksLevel(), u.hitpoints(), u.damagePerSecond(),
                    u.range(), u.trainedAt());
        }
    }

    public record BuildingSpecView(BuildingType type, String name, String description, int width, int height,
                                   List<LevelView> levels, List<Integer> maxCountBySabhaLevel) {
        static BuildingSpecView of(BuildingSpec spec) {
            com.churnofages.rules.catalog.Watchtower tower = com.churnofages.rules.catalog.Watchtower.standard();
            return new BuildingSpecView(spec.type(), spec.name(), spec.description(), spec.width(), spec.height(),
                    spec.levels().stream().map(l -> LevelView.of(l, spec.type() == BuildingType.WATCHTOWER
                            ? tower.warning(l.level()).toSeconds() : 0)).toList(), spec.maxCountBySabhaLevel());
        }
    }

    public record LevelView(int level, long grain, long timber, long buildSeconds, long grainPerHour,
                            long timberPerHour, long storageCap, long tapasPerHour, long tapasStorage, long ore,
                            long orePerHour, long warningSeconds) {
        /** {@code warningSeconds} is how far ahead a watchtower of this level sees raids coming. */
        static LevelView of(LevelSpec l, long warningSeconds) {
            return new LevelView(l.level(), l.cost().grain(), l.cost().timber(), l.buildTime().toSeconds(),
                    l.grainPerHour(), l.timberPerHour(), l.storageCap(), l.tapasPerHour(), l.tapasStorage(),
                    l.cost().ore(), l.orePerHour(), warningSeconds);
        }
    }
}
