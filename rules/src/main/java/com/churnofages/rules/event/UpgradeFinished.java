package com.churnofages.rules.event;

import com.churnofages.rules.model.BuildingType;

import java.time.Instant;

public record UpgradeFinished(Instant at, String buildingId, BuildingType type, int level) implements GameEvent {
}
