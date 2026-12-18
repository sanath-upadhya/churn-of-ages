package com.churnofages.server.camp;

import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.server.camp.CampDocument.BuildingDoc;
import com.churnofages.server.camp.CampDocument.ResourceDoc;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Converts between the rules' camp and the stored document. */
final class CampMapper {

    private CampMapper() {
    }

    static Camp toCamp(CampDocument doc) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            ResourceDoc stored = doc.getResources().get(resource.name());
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
                        .map(b -> new Building(b.id(), b.type(), b.x(), b.y(), b.level(), b.upgradeFinishesAt()))
                        .toList(),
                resources);
    }

    /** Copies the camp's state onto the document, keeping its id, owner and version. */
    static void copyInto(Camp camp, CampDocument doc) {
        doc.setFaction(camp.faction());
        doc.setMapWidth(camp.mapWidth());
        doc.setMapHeight(camp.mapHeight());
        doc.setBuilders(camp.builders());
        doc.setNextBuildingNumber(camp.nextBuildingNumber());
        doc.setBuildings(camp.buildings().stream()
                .map(b -> new BuildingDoc(b.id(), b.type(), b.x(), b.y(), b.level(), b.upgradeFinishesAt()))
                .toList());
        Map<String, ResourceDoc> resources = new LinkedHashMap<>();
        for (Resource resource : Resource.values()) {
            ResourceStock stock = camp.stock(resource);
            resources.put(resource.name(), new ResourceDoc(stock.amount(), stock.ratePerHour(), stock.asOf()));
        }
        doc.setResources(resources);
    }
}
