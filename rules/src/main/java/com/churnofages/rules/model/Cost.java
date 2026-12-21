package com.churnofages.rules.model;

/** An amount of each resource. */
public record Cost(long grain, long timber, long tapas) {

    public static final Cost FREE = new Cost(0, 0, 0);

    /** A cost in grain and timber only, as every building and unit has. */
    public Cost(long grain, long timber) {
        this(grain, timber, 0);
    }

    public Cost {
        if (grain < 0 || timber < 0 || tapas < 0) {
            throw new IllegalArgumentException("Cost cannot be negative");
        }
    }

    public long of(Resource resource) {
        return switch (resource) {
            case GRAIN -> grain;
            case TIMBER -> timber;
            case TAPAS -> tapas;
        };
    }

    /** This cost {@code n} times over. */
    public Cost times(long n) {
        return new Cost(grain * n, timber * n, tapas * n);
    }
}
