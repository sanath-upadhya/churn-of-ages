package com.churnofages.rules.command;

/**
 * Raise every finished wall at {@code fromLevel} to the next level together, as one build for
 * one builder.
 */
public record RaiseWalls(int fromLevel) implements Command {
}
