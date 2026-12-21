package com.churnofages.rules.command;

/**
 * Lay a straight run of walls from tile (fromX, fromY) to tile (toX, toY), both ends included.
 * The two tiles must share a row or a column. The whole run is one build for one builder.
 */
public record PlaceWallRun(int fromX, int fromY, int toX, int toY) implements Command {
}
