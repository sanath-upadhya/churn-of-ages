package com.churnofages.rules.event;

import java.time.Instant;

/** Something that happened in a camp, for the event log and for push notifications. */
public sealed interface GameEvent permits BuildingPlaced, UpgradeStarted, UpgradeFinished,
        TrainingStarted, UnitsTrained, TrainingCancelled, WallsPlaced, WallsRaised, BuildingMoved,
        ForgeStarted, ForgeFinished {
    Instant at();
}
