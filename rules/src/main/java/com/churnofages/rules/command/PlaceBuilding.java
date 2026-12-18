package com.churnofages.rules.command;

import com.churnofages.rules.model.BuildingType;

/** Place a new building with its top-left corner on tile (x, y). Its first build starts at once. */
public record PlaceBuilding(BuildingType type, int x, int y) implements Command {
}
