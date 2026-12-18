package com.churnofages.rules.event;

import com.churnofages.rules.model.BuildingType;

import java.time.Instant;

public record UpgradeStarted(Instant at, String buildingId, BuildingType type, int toLevel, Instant finishesAt)
        implements GameEvent {
}
