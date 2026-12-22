package com.churnofages.server.api;

import com.churnofages.rules.command.CancelTraining;
import com.churnofages.rules.command.Command;
import com.churnofages.rules.command.MoveBuilding;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.command.PlaceWallRun;
import com.churnofages.rules.command.RaiseWalls;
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
 * { "type": "PLACE_WALL_RUN", "payload": { "x": 2, "y": 3, "toX": 2, "toY": 9 } }
 * { "type": "RAISE_WALLS", "payload": { "level": 1 } }
 * { "type": "MOVE_BUILDING", "payload": { "buildingId": "b2", "x": 5, "y": 4 } }
 * { "type": "FORGE_UPGRADE", "payload": { "line": "WEAPONS" } }
 * </pre>
 */
public record CommandRequest(String type, Payload payload) {

    public record Payload(BuildingType buildingType, Integer x, Integer y, String buildingId,
                          UnitType unitType, Integer count, String batchId, Integer toX, Integer toY, Integer level,
                          com.churnofages.rules.model.ForgeLine line) {
    }

    Command toCommand() {
        if (type == null) {
            throw new BadRequest("A command needs a type");
        }
        Payload p = payload == null ? new Payload(null, null, null, null, null, null, null, null, null, null, null) : payload;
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
            case "PLACE_WALL_RUN" -> {
                if (p.x() == null || p.y() == null || p.toX() == null || p.toY() == null) {
                    throw new BadRequest("PLACE_WALL_RUN needs x, y, toX and toY");
                }
                yield new PlaceWallRun(p.x(), p.y(), p.toX(), p.toY());
            }
            case "RAISE_WALLS" -> {
                if (p.level() == null) {
                    throw new BadRequest("RAISE_WALLS needs level");
                }
                yield new RaiseWalls(p.level());
            }
            case "MOVE_BUILDING" -> {
                if (p.buildingId() == null || p.buildingId().isBlank() || p.x() == null || p.y() == null) {
                    throw new BadRequest("MOVE_BUILDING needs buildingId, x and y");
                }
                yield new MoveBuilding(p.buildingId(), p.x(), p.y());
            }
            case "FORGE_UPGRADE" -> {
                if (p.line() == null) {
                    throw new BadRequest("FORGE_UPGRADE needs line");
                }
                yield new com.churnofages.rules.command.ForgeUpgrade(p.line());
            }
            default -> throw new BadRequest("Unknown command type " + type);
        };
    }
}
