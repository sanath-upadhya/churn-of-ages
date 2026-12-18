package com.churnofages.rules.event;

import com.churnofages.rules.model.BuildingType;

import java.time.Instant;

public record BuildingPlaced(Instant at, String buildingId, BuildingType type, int x, int y, Instant finishesAt)
        implements GameEvent {
}
