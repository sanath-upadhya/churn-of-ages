package com.churnofages.rules.churn;

/**
 * What rises from the ocean, at points on the churn meter. The points are the design doc's
 * starting values, in meter points (100 points = 1%).
 */
public enum Treasure {
    KAMADHENU("Kamadhenu", 1_500, false),
    UCHCHAIHSHRAVAS("Uchchaihshravas", 3_000, false),
    HALAHALA("Halahala", 4_500, true),
    AIRAVATA("Airavata", 5_500, false),
    KAUSTUBHA("Kaustubha gem", 7_000, false),
    PARIJATA("Parijata tree", 7_500, false),
    KALPAVRIKSHA("Kalpavriksha", 9_000, false),
    AMRITA("Amrita", 10_000, true);

    private final String displayName;
    private final long points;
    private final boolean event;

    Treasure(String displayName, long points, boolean event) {
        this.displayName = displayName;
        this.points = points;
        this.event = event;
    }

    public String displayName() {
        return displayName;
    }

    /** Where it rises on the meter, in points. */
    public long points() {
        return points;
    }

    /** The poison and the amrita are events, not treasures with a lasting bonus. */
    public boolean isEvent() {
        return event;
    }
}
