package com.churnofages.rules.command;

import com.churnofages.rules.model.UnitType;

/** Add a batch of units to the end of the barracks training queue, paying for all of them now. */
public record TrainUnits(UnitType unitType, int count) implements Command {
}
