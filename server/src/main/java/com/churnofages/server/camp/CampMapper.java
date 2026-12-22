package com.churnofages.server.camp;

import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.Tile;
import com.churnofages.server.churn.ChapterMapper;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.TrainingBatch;
import com.churnofages.rules.model.UnitType;
import com.churnofages.server.camp.CampDocument.ArmyDoc;
import com.churnofages.server.camp.CampDocument.BatchDoc;
import com.churnofages.server.camp.CampDocument.BuildingDoc;
import com.churnofages.server.camp.CampDocument.ResourceDoc;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Converts between the rules' camp and the stored document. */
public final class CampMapper {

    private CampMapper() {
    }

    public static Camp toCamp(CampDocument doc) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            ResourceDoc stored = doc.getResources().get(resource.name());
            if (stored == null && (resource == Resource.TAPAS || resource == Resource.ORE)) {
                // Saved before tapas or ore existed: the camp fills it in at 0.
                continue;
            }
            if (stored == null) {
                throw new IllegalStateException("Camp " + doc.getId() + " has no " + resource);
            }
            resources.put(resource, new ResourceStock(stored.amount(), stored.ratePerHour(), stored.asOf()));
        }
        return new Camp(
                doc.getFaction(),
                doc.getMapWidth(),
                doc.getMapHeight(),
                doc.getBuilders(),
                doc.getNextBuildingNumber(),
                doc.getBuildings().stream()
                        .map(b -> new Building(b.id(), b.type(), b.x(), b.y(), b.level(), b.upgradeFinishesAt(), b.job()))
                        .toList(),
                resources,
                toArmy(doc.getArmy()),
                doc.getTreasures() == null ? Set.of() : Set.copyOf(doc.getTreasures()),
                Set.copyOf(ChapterMapper.tiles(doc.getPoisoned())));
    }

    /** Copies the camp's state onto the document, keeping its id, owner and version. */
    public static void copyInto(Camp camp, CampDocument doc) {
        doc.setFaction(camp.faction());
        doc.setMapWidth(camp.mapWidth());
        doc.setMapHeight(camp.mapHeight());
        doc.setBuilders(camp.builders());
        doc.setNextBuildingNumber(camp.nextBuildingNumber());
        doc.setBuildings(camp.buildings().stream()
                .map(b -> new BuildingDoc(b.id(), b.type(), b.x(), b.y(), b.level(), b.upgradeFinishesAt(), b.job()))
                .toList());
        Map<String, ResourceDoc> resources = new LinkedHashMap<>();
        for (Resource resource : Resource.values()) {
            ResourceStock stock = camp.stock(resource);
            resources.put(resource.name(), new ResourceDoc(stock.amount(), stock.ratePerHour(), stock.asOf()));
        }
        doc.setResources(resources);
        doc.setArmy(toArmyDoc(camp.army()));
        doc.setTreasures(camp.treasures().stream().sorted().toList());
        doc.setPoisoned(camp.poisoned().isEmpty() ? null : ChapterMapper.pairs(camp.poisoned().stream()
                .sorted(java.util.Comparator.comparingInt(Tile::y).thenComparingInt(Tile::x)).toList()));
    }

    private static Army toArmy(ArmyDoc doc) {
        if (doc == null) {
            return Army.EMPTY;
        }
        Map<UnitType, Integer> units = new EnumMap<>(UnitType.class);
        if (doc.units() != null) {
            doc.units().forEach((name, count) -> units.put(UnitType.valueOf(name), count));
        }
        return new Army(units,
                doc.queue() == null ? List.of() : doc.queue().stream()
                        .map(b -> new TrainingBatch(b.id(), b.type(), b.count(), b.delivered(), b.startsAt(), b.finishesAt()))
                        .toList(),
                doc.nextBatchNumber() < 1 ? 1 : doc.nextBatchNumber(),
                toForge(doc.forge()));
    }

    public static com.churnofages.rules.model.Forge toForge(CampDocument.ForgeDoc d) {
        return d == null ? com.churnofages.rules.model.Forge.NONE
                : new com.churnofages.rules.model.Forge(d.weapons(), d.armor(), d.job(), d.jobFinishesAt());
    }

    public static CampDocument.ForgeDoc toForgeDoc(com.churnofages.rules.model.Forge f) {
        return f == null || f.equals(com.churnofages.rules.model.Forge.NONE) ? null
                : new CampDocument.ForgeDoc(f.weapons(), f.armor(), f.job(), f.jobFinishesAt());
    }

    private static ArmyDoc toArmyDoc(Army army) {
        Map<String, Integer> units = new LinkedHashMap<>();
        for (UnitType type : UnitType.values()) {
            units.put(type.name(), army.count(type));
        }
        return new ArmyDoc(units,
                army.queue().stream()
                        .map(b -> new BatchDoc(b.id(), b.type(), b.count(), b.delivered(), b.startsAt(), b.finishesAt()))
                        .toList(),
                army.nextBatchNumber(), toForgeDoc(army.forge()));
    }
}
