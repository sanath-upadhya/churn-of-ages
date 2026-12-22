package com.churnofages.rules;

import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.event.GameEvent;
import com.churnofages.rules.event.UpgradeFinished;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Brings a camp up to a moment in time. Everything due before that moment is applied in
 * the order it fell due: resources accrue at the rate in force between finished builds,
 * so a field that finished an hour ago has been producing for exactly an hour.
 */
final class Settler {

    private static final double MILLIS_PER_HOUR = Duration.ofHours(1).toMillis();

    private final BuildingCatalog catalog;

    Settler(BuildingCatalog catalog) {
        this.catalog = catalog;
    }

    CommandResult settle(Camp camp, Instant now) {
        List<GameEvent> events = new ArrayList<>();
        Camp current = camp;
        while (true) {
            Optional<Building> next = nextFinished(current, now);
            if (next.isEmpty()) {
                break;
            }
            Building building = next.get();
            Instant finishedAt = building.upgradeFinishesAt();
            current = accrue(current, finishedAt);
            current = replace(current, building.finishUpgrade());
            current = withCurrentRates(current);
            events.add(new UpgradeFinished(finishedAt, building.id(), building.type(), building.level() + 1));
        }
        current = accrue(current, now);
        return new CommandResult(current, events);
    }

    /** Recomputes each resource's rate from finished buildings. Call after any building change. */
    Camp withCurrentRates(Camp camp) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            ResourceStock stock = camp.stock(resource);
            resources.put(resource, new ResourceStock(stock.amount(), ratePerHour(camp, resource), stock.asOf()));
        }
        return camp.withResources(resources);
    }

    long storageCap(Camp camp) {
        Building sabha = camp.sabha();
        return sabha.level() == 0 ? 0 : catalog.spec(BuildingType.SABHA).level(sabha.level()).storageCap();
    }

    /**
     * The most of this resource the camp can store. The Sabha caps grain, timber and ore; tapas
     * is stored at the ritual grounds, so a camp with none can hold none.
     */
    long storageCap(Camp camp, Resource resource) {
        if (resource != Resource.TAPAS) {
            return storageCap(camp);
        }
        long cap = 0;
        for (Building building : camp.buildings()) {
            if (building.level() > 0 && building.type() == BuildingType.RITUAL_GROUND) {
                cap += catalog.spec(building.type()).level(building.level()).tapasStorage();
            }
        }
        return cap;
    }

    private double ratePerHour(Camp camp, Resource resource) {
        long rate = 0;
        for (Building building : camp.buildings()) {
            if (building.level() > 0) {
                BuildingSpec spec = catalog.spec(building.type());
                long made = spec.level(building.level()).productionPerHour(resource);
                // Halahala's poison halves what fields and timber yards on it make.
                boolean producer = building.type() == BuildingType.FIELDS || building.type() == BuildingType.TIMBER_YARD;
                if (producer && camp.onPoison(building, spec.width(), spec.height())) {
                    made /= 2;
                }
                rate += made;
            }
        }
        if (resource == Resource.GRAIN) {
            // Treasures such as Kamadhenu raise grain production while the camp holds them.
            int bonus = camp.treasures().stream().mapToInt(Treasure::grainBonusPercent).sum();
            return rate * (100 + bonus) / 100.0;
        }
        return rate;
    }

    private Camp accrue(Camp camp, Instant until) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            long cap = storageCap(camp, resource);
            ResourceStock stock = camp.stock(resource);
            if (!until.isAfter(stock.asOf())) {
                resources.put(resource, stock);
                continue;
            }
            double hours = Duration.between(stock.asOf(), until).toMillis() / MILLIS_PER_HOUR;
            double amount = stock.amount();
            if (amount < cap) {
                amount = Math.min(cap, amount + stock.ratePerHour() * hours);
            }
            resources.put(resource, new ResourceStock(amount, stock.ratePerHour(), until));
        }
        return camp.withResources(resources);
    }

    private static Optional<Building> nextFinished(Camp camp, Instant now) {
        return camp.buildings().stream()
                .filter(Building::isUpgrading)
                .filter(b -> !b.upgradeFinishesAt().isAfter(now))
                .min(Comparator.comparing(Building::upgradeFinishesAt).thenComparing(Building::id));
    }

    static Camp replace(Camp camp, Building updated) {
        List<Building> buildings = new ArrayList<>();
        for (Building building : camp.buildings()) {
            buildings.add(building.id().equals(updated.id()) ? updated : building);
        }
        return camp.withBuildings(buildings);
    }
}
