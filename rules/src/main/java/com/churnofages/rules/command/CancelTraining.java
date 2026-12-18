package com.churnofages.rules.command;

/** Take a batch out of the training queue and get back what its untrained units cost. */
public record CancelTraining(String batchId) implements Command {
}
