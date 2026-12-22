package com.churnofages.rules.churn;

/**
 * What rises from the ocean, at points on the churn meter. The points are the design doc's
 * starting values, in meter points (100 points = 1%).
 */
public enum Treasure {
    // Kamadhenu's +25% grain, the horse's +20% raid speed, Airavata's +40% wall hit points and the
    // Kalpavriksha's 25% shorter builds are placeholders. The amrita has no bonus: whoever holds it
    // when the finale ends wins the campaign.
    KAMADHENU("Kamadhenu", 1_500, false, 25, 0, 0),
    UCHCHAIHSHRAVAS("Uchchaihshravas", 3_000, false, 0, 20, 0),
    // The poison is an event: nobody claims it. The side that did more to contain it keeps
    // Neelakantha's blessing, held like a treasure: its rope workers pull 15% harder for good.
    HALAHALA("Halahala", 4_500, true, 0, 0, 15),
    AIRAVATA("Airavata", 5_500, false, 0, 0, 0, 40),
    KAUSTUBHA("Kaustubha gem", 7_000, false, 0, 0, 0),
    PARIJATA("Parijata tree", 7_500, false, 0, 0, 0),
    KALPAVRIKSHA("Kalpavriksha", 9_000, false, 0, 0, 0, 0, 25),
    AMRITA("Amrita", 10_000, false, 0, 0, 0);

    private final String displayName;
    private final long points;
    private final boolean event;
    private final int grainBonusPercent;
    private final int raidSpeedPercent;
    private final int pullBonusPercent;
    private final int wallBonusPercent;
    private final int buildTimeCutPercent;

    Treasure(String displayName, long points, boolean event, int grainBonusPercent, int raidSpeedPercent,
             int pullBonusPercent) {
        this(displayName, points, event, grainBonusPercent, raidSpeedPercent, pullBonusPercent, 0);
    }

    Treasure(String displayName, long points, boolean event, int grainBonusPercent, int raidSpeedPercent,
             int pullBonusPercent, int wallBonusPercent) {
        this(displayName, points, event, grainBonusPercent, raidSpeedPercent, pullBonusPercent, wallBonusPercent, 0);
    }

    Treasure(String displayName, long points, boolean event, int grainBonusPercent, int raidSpeedPercent,
             int pullBonusPercent, int wallBonusPercent, int buildTimeCutPercent) {
        this.buildTimeCutPercent = buildTimeCutPercent;
        this.displayName = displayName;
        this.points = points;
        this.event = event;
        this.grainBonusPercent = grainBonusPercent;
        this.raidSpeedPercent = raidSpeedPercent;
        this.pullBonusPercent = pullBonusPercent;
        this.wallBonusPercent = wallBonusPercent;
    }

    /**
     * How much shorter the holder's builds, upgrades, wall raises and forge jobs are, in percent.
     * Only the Kalpavriksha has one, and its holder keeps it for good.
     */
    public int buildTimeCutPercent() {
        return buildTimeCutPercent;
    }

    /** How many more hit points the holder's walls have in raids, in percent. Only Airavata has one. */
    public int wallBonusPercent() {
        return wallBonusPercent;
    }

    /**
     * How much harder the holder's rope workers pull, in percent. Only Halahala has one: the side
     * that did more to contain the poison holds Neelakantha's blessing.
     */
    public int pullBonusPercent() {
        return pullBonusPercent;
    }

    /** How much faster the holder's troops and champion move in their raids, in percent. */
    public int raidSpeedPercent() {
        return raidSpeedPercent;
    }

    /** How much more grain the holder's camp makes while it holds this treasure, in percent. */
    public int grainBonusPercent() {
        return grainBonusPercent;
    }

    public String displayName() {
        return displayName;
    }

    /** Where it rises on the meter, in points. */
    public long points() {
        return points;
    }

    /** The poison is an event: nobody claims or holds it. The amrita is held like a treasure, with no bonus. */
    public boolean isEvent() {
        return event;
    }
}
