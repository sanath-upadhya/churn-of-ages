package com.churnofages.rules.command;

/** Pick up a finished building and set it down with its top-left corner on tile (x, y). Free and instant. */
public record MoveBuilding(String buildingId, int x, int y) implements Command {
}
