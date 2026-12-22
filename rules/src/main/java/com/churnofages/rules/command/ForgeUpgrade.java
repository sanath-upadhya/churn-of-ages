package com.churnofages.rules.command;

import com.churnofages.rules.model.ForgeLine;

/**
 * Set the camp's forge to work on the next level of one line, weapons or armour (chapter six).
 * The forge does one job at a time, and a line can go no higher than the forge's own level.
 */
public record ForgeUpgrade(ForgeLine line) implements Command {
}
