package com.churnofages.rules;


import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.catalog.LevelSpec;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.command.CancelTraining;
import com.churnofages.rules.command.Command;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.command.UpgradeBuilding;
import com.churnofages.rules.event.BuildingPlaced;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.event.UpgradeStarted;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Cost;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The game rules: a function of (state, command, now) that returns the new state and the
 * events it caused. Every command, whether from a player, the rival director or the
 * scheduler, goes through here.
 */
public final class Rules {

    public static final int MAP_WIDTH = 24;
    public static final int MAP_HEIGHT = 16;
    public static final int STARTING_BUILDERS = 1;
    public static final long STARTING_GRAIN = 500;
    public static final long STARTING_TIMBER = 500;

    private final BuildingCatalog catalog;
    private final UnitCatalog unitCatalog;
    private final Settler settler;
    private final Training training;

    public Rules(BuildingCatalog catalog) {
        this(catalog, UnitCatalog.standard());
    }

    public Rules(BuildingCatalog catalog, UnitCatalog unitCatalog) {
        this.catalog = catalog;
        this.unitCatalog = unitCatalog;
        this.settler = new Settler(catalog);
        this.training = new Training(unitCatalog);
    }

    public BuildingCatalog catalog() {
        return catalog;
    }

    public UnitCatalog unitCatalog() {
        return unitCatalog;
    }

    /** A fresh camp: a level 1 Sabha in the middle of the map and some starting resources. */
    public Camp newCamp(Faction faction, Instant now) {
        BuildingSpec sabha = catalog.spec(BuildingType.SABHA);
        int x = (MAP_WIDTH - sabha.width()) / 2;
        int y = (MAP_HEIGHT - sabha.height()) / 2;
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        resources.put(Resource.GRAIN, new ResourceStock(STARTING_GRAIN, 0, now));
        resources.put(Resource.TIMBER, new ResourceStock(STARTING_TIMBER, 0, now));
        resources.put(Resource.TAPAS, new ResourceStock(0, 0, now));
        Camp camp = new Camp(faction, MAP_WIDTH, MAP_HEIGHT, STARTING_BUILDERS, 2,
                List.of(new Building("b1", BuildingType.SABHA, x, y, 1, null)), resources);
        return settler.withCurrentRates(camp);
    }

    /** Applies everything that fell due up to {@code now}. Changes nothing else. */
    public CommandResult settle(Camp camp, Instant now) {
        CommandResult built = settler.settle(camp, now);
        CommandResult trained = training.settle(built.camp(), now);
        if (trained.events().isEmpty()) {
            return built;
        }
        List<GameEvent> events = new ArrayList<>(built.events());
        events.addAll(trained.events());
        events.sort(Comparator.comparing(GameEvent::at));
        return new CommandResult(trained.camp(), events);
    }

    /**
     * The camp holding these treasures from {@code now} on, with production rates to match.
     * Pass a camp already settled to {@code now}, so the old rates apply up to that moment.
     */
    public Camp withTreasures(Camp camp, Set<Treasure> treasures, Instant now) {
        Camp settled = settle(camp, now).camp();
        return settler.withCurrentRates(settled.withTreasures(treasures));
    }

    /**
     * The camp with these tiles poisoned from {@code at}: it is settled to that moment first, so
     * what it made before then is counted at the old rates, then fields and timber yards on the
     * poison make half as much. A camp already settled past {@code at} takes the change from where
     * it is.
     */
    public Camp withPoison(Camp camp, java.util.Set<com.churnofages.rules.model.Tile> tiles, Instant at) {
        if (camp.poisoned().equals(tiles)) {
            return camp;
        }
        Camp settled = settle(camp, at).camp();
        return settler.withCurrentRates(settled.withPoisoned(tiles));
    }

    /** Army space, queue slots and the barracks level that unlocks units. */
    public TrainingStatus trainingStatus(Camp camp) {
        return training.status(camp);
    }

    /** The most of each resource the camp can store, set by the Sabha's level. */
    public long storageCap(Camp camp) {
        return settler.storageCap(camp);
    }

    /** The most of this resource the camp can store: the Sabha caps grain and timber, the ritual grounds tapas. */
    public long storageCap(Camp camp, Resource resource) {
        return settler.storageCap(camp, resource);
    }

    /**
     * Settles the camp to {@code now}, then applies the command.
     *
     * @throws RuleViolation if the rules refuse the command
     */
    public CommandResult apply(Camp camp, Command command, Instant now) {
        CommandResult settled = settle(camp, now);
        List<GameEvent> events = new ArrayList<>(settled.events());
        Camp result = switch (command) {
            case PlaceBuilding place -> place(settled.camp(), place, now, events);
            case UpgradeBuilding upgrade -> upgrade(settled.camp(), upgrade, now, events);
            case TrainUnits train -> training.train(settled.camp(), train, now, events);
            case CancelTraining cancel -> training.cancel(settled.camp(), cancel, now, events);
        };
        return new CommandResult(result, events);
    }

    private Camp place(Camp camp, PlaceBuilding command, Instant now, List<GameEvent> events) {
        BuildingSpec spec = catalog.spec(command.type());
        int sabhaLevel = camp.sabha().level();
        if (camp.count(command.type()) >= spec.maxCount(sabhaLevel)) {
            throw new RuleViolation(Reason.LIMIT_REACHED,
                    "You can't build more " + spec.name() + " at Sabha level " + sabhaLevel);
        }
        checkFits(camp, spec, command.x(), command.y());
        checkBuilderFree(camp);
        LevelSpec first = spec.level(1);
        Camp paid = spend(camp, first.cost());

        String id = "b" + camp.nextBuildingNumber();
        Instant finishesAt = now.plus(first.buildTime());
        List<Building> buildings = new ArrayList<>(paid.buildings());
        buildings.add(new Building(id, command.type(), command.x(), command.y(), 0, finishesAt));
        events.add(new BuildingPlaced(now, id, command.type(), command.x(), command.y(), finishesAt));
        return settler.withCurrentRates(
                paid.withBuildings(buildings).withNextBuildingNumber(camp.nextBuildingNumber() + 1));
    }

    private Camp upgrade(Camp camp, UpgradeBuilding command, Instant now, List<GameEvent> events) {
        Building building = camp.building(command.buildingId())
                .orElseThrow(() -> new RuleViolation(Reason.UNKNOWN_BUILDING,
                        "There is no building " + command.buildingId() + " in this camp"));
        BuildingSpec spec = catalog.spec(building.type());
        if (building.isUpgrading()) {
            throw new RuleViolation(Reason.ALREADY_UPGRADING, spec.name() + " is already being built");
        }
        int toLevel = building.level() + 1;
        if (toLevel > spec.maxLevel()) {
            throw new RuleViolation(Reason.MAX_LEVEL, spec.name() + " is already at its highest level");
        }
        if (building.type() != BuildingType.SABHA && toLevel > camp.sabha().level()) {
            throw new RuleViolation(Reason.CAPPED_BY_SABHA,
                    "Raise the Sabha to level " + toLevel + " before upgrading " + spec.name());
        }
        checkBuilderFree(camp);
        LevelSpec next = spec.level(toLevel);
        Camp paid = spend(camp, next.cost());

        Instant finishesAt = now.plus(next.buildTime());
        events.add(new UpgradeStarted(now, building.id(), building.type(), toLevel, finishesAt));
        return Settler.replace(paid, building.startUpgrade(finishesAt));
    }

    private void checkFits(Camp camp, BuildingSpec spec, int x, int y) {
        if (x < 0 || y < 0 || x + spec.width() > camp.mapWidth() || y + spec.height() > camp.mapHeight()) {
            throw new RuleViolation(Reason.OUT_OF_BOUNDS, spec.name() + " doesn't fit there");
        }
        for (Building other : camp.buildings()) {
            BuildingSpec otherSpec = catalog.spec(other.type());
            boolean overlaps = x < other.x() + otherSpec.width()
                    && other.x() < x + spec.width()
                    && y < other.y() + otherSpec.height()
                    && other.y() < y + spec.height();
            if (overlaps) {
                throw new RuleViolation(Reason.OVERLAPS, spec.name() + " would overlap " + otherSpec.name());
            }
        }
        if (camp.onPoison(new Building("new", spec.type(), x, y, 0, null), spec.width(), spec.height())) {
            throw new RuleViolation(Reason.POISONED, "The poison covers that ground: nothing can be built on it");
        }
    }

    private static void checkBuilderFree(Camp camp) {
        if (camp.buildersBusy() >= camp.builders()) {
            throw new RuleViolation(Reason.BUILDER_BUSY, camp.builders() > 1
                    ? "Your builders are all busy. Wait for a build to finish."
                    : "Your builder is busy. Wait for the current build to finish.");
        }
    }

    /**
     * Settles the camp to {@code now} and pays {@code cost} from its stores, for things paid for
     * outside the camp's own commands, such as offerings to contain the poison.
     *
     * @throws RuleViolation if the camp can't afford it
     */
    public Camp pay(Camp camp, Cost cost, Instant now) {
        return spend(settle(camp, now).camp(), cost);
    }

    /** Whether the camp, as it stands, can afford {@code cost}. */
    public boolean canAfford(Camp camp, Cost cost) {
        for (Resource resource : Resource.values()) {
            if (Math.floor(camp.stock(resource).amount()) < cost.of(resource)) {
                return false;
            }
        }
        return true;
    }

    static Camp spend(Camp camp, Cost cost) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            ResourceStock stock = camp.stock(resource);
            // Compare whole units, as the player sees them, so a displayed 80 always pays an 80 cost.
            if (Math.floor(stock.amount()) < cost.of(resource)) {
                throw new RuleViolation(Reason.NOT_ENOUGH_RESOURCES,
                        "Not enough " + resource.name().toLowerCase() + ": you need " + cost.of(resource));
            }
            resources.put(resource, new ResourceStock(stock.amount() - cost.of(resource), stock.ratePerHour(), stock.asOf()));
        }
        return camp.withResources(resources);
    }
}
