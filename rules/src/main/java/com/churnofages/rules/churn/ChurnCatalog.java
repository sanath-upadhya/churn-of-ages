package com.churnofages.rules.churn;

import com.churnofages.rules.model.Faction;

import java.time.Duration;
import java.util.List;

/**
 * Numbers for the rope post and the churn meter. Starting values to tune in playtests.
 *
 * @param workerSlotsByRopePostLevel how many workers a rope post holds at each level;
 *                                   index 0 is level 1
 * @param grainPerWorker             grain each worker eats for one shift, paid when it starts
 * @param shiftLength                how long a shift pulls before the workers come back
 * @param devaPullPerWorkerPerHour   meter points one deva worker adds per hour (steady)
 * @param asuraPullPerWorkerPerHour  meter points one asura worker adds per hour. Asuras hold
 *                                   Vasuki's head end and pull harder; their venom fatigue
 *                                   comes with the asura side.
 * @param chapterLimit               where the meter stops for now
 */
public record ChurnCatalog(
        List<Integer> workerSlotsByRopePostLevel,
        long grainPerWorker,
        Duration shiftLength,
        double devaPullPerWorkerPerHour,
        double asuraPullPerWorkerPerHour,
        long chapterLimit) {

    /** The whole meter: 100% is 10,000 points. */
    public static final long METER_FULL = 10_000;

    public ChurnCatalog {
        workerSlotsByRopePostLevel = List.copyOf(workerSlotsByRopePostLevel);
    }

    /**
     * Three deva workers on a level 1 post add 150 points (1.5%) an hour, so one side alone
     * fills a two-hour shift with 3% of the meter. With the rival pulling about as much,
     * Kamadhenu at 15% rises after two to three shifts.
     */
    public static ChurnCatalog standard() {
        return new ChurnCatalog(List.of(3, 5, 8), 30, Duration.ofHours(2), 50, 65,
                Treasure.KAMADHENU.points());
    }

    /** Worker slots at a rope post of this level; 0 for a post that isn't built yet. */
    public int workerSlots(int ropePostLevel) {
        if (ropePostLevel < 1) {
            return 0;
        }
        int index = Math.min(ropePostLevel, workerSlotsByRopePostLevel.size()) - 1;
        return workerSlotsByRopePostLevel.get(index);
    }

    public double pullPerWorkerPerHour(Faction faction) {
        return switch (faction) {
            case DEVA -> devaPullPerWorkerPerHour;
            case ASURA -> asuraPullPerWorkerPerHour;
        };
    }
}
