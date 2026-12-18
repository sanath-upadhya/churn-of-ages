package com.churnofages.rules.command;

/** Start raising a finished building to its next level. */
public record UpgradeBuilding(String buildingId) implements Command {
}
