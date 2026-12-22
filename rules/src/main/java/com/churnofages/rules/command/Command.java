package com.churnofages.rules.command;

/** A request from a player, or from the rival director, to change a camp. */
public sealed interface Command permits PlaceBuilding, UpgradeBuilding, TrainUnits, CancelTraining,
        PlaceWallRun, RaiseWalls, MoveBuilding, ForgeUpgrade {
}
