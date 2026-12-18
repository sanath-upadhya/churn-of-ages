package com.churnofages.server.raid;

import java.util.function.LongSupplier;

/** Where each new raid's seed comes from; tests pass a fixed one. */
public record RaidSeeds(LongSupplier seeds) {
}
