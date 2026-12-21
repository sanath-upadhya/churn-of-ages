package com.churnofages.rules.event;

import com.churnofages.rules.model.BuildingType;

import java.time.Instant;

/** A building was picked up and set down with its top-left corner on (x, y). */
public record BuildingMoved(Instant at, String buildingId, BuildingType type, int x, int y) implements GameEvent {
}
