package com.churnofages.server.api;

import com.churnofages.rules.command.CancelTraining;
import com.churnofages.rules.command.Command;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.command.UpgradeBuilding;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.UnitType;

/**
 * Body of POST /api/commands: a command type and its payload.
 * <pre>
 * { "type": "PLACE_BUILDING", "payload": { "buildingType": "FIELDS", "x": 2, "y": 3 } }
 * { "type": "UPGRADE_BUILDING", "payload": { "buildingId": "b2" } }
 * { "type": "TRAIN_UNITS", "payload": { "unitType": "GUARDIAN", "count": 5 } }
 * { "type": "CANCEL_TRAINING", "payload": { "batchId": "t3" } }
 * </pre>
 */
public record CommandRequest(String type, Payload payload) {

    public record Payload(BuildingType buildingType, Integer x, Integer y, String buildingId,
                          UnitType unitType, Integer count, String batchId) {
    }

    Command toCommand() {
        if (type == null) {
            throw new BadRequest("A command needs a type");
        }
        Payload p = payload == null ? new Payload(null, null, null, null, null, null, null) : payload;
        return switch (type) {
            case "PLACE_BUILDING" -> {
                if (p.buildingType() == null || p.x() == null || p.y() == null) {
                    throw new BadRequest("PLACE_BUILDING needs buildingType, x and y");
                }
                yield new PlaceBuilding(p.buildingType(), p.x(), p.y());
            }
            case "UPGRADE_BUILDING" -> {
                if (p.buildingId() == null || p.buildingId().isBlank()) {
                    throw new BadRequest("UPGRADE_BUILDING needs buildingId");
                }
                yield new UpgradeBuilding(p.buildingId());
            }
            case "TRAIN_UNITS" -> {
                if (p.unitType() == null || p.count() == null) {
                    throw new BadRequest("TRAIN_UNITS needs unitType and count");
                }
                yield new TrainUnits(p.unitType(), p.count());
            }
            case "CANCEL_TRAINING" -> {
                if (p.batchId() == null || p.batchId().isBlank()) {
                    throw new BadRequest("CANCEL_TRAINING needs batchId");
                }
                yield new CancelTraining(p.batchId());
            }
            default -> throw new BadRequest("Unknown command type " + type);
        };
    }
}
