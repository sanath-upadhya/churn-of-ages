package com.churnofages.rules.model;

/** An amount of each resource. */
public record Cost(long grain, long timber) {

    public static final Cost FREE = new Cost(0, 0);

    public Cost {
        if (grain < 0 || timber < 0) {
            throw new IllegalArgumentException("Cost cannot be negative");
        }
    }

    public long of(Resource resource) {
        return switch (resource) {
            case GRAIN -> grain;
            case TIMBER -> timber;
        };
    }
}
