package com.churnofages.rules.model;

import java.time.Instant;

/**
 * A stored resource, settled at {@code asOf}. Nothing ticks: the amount at any later
 * time is worked out from the rate when the camp is next settled.
 */
public record ResourceStock(double amount, double ratePerHour, Instant asOf) {
}
