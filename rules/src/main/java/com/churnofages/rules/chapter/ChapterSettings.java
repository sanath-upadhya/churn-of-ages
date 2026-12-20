package com.churnofages.rules.chapter;

import java.time.Duration;

/**
 * The numbers for a chapter's ending: claiming its treasure and holding it. Every value here is
 * a placeholder to tune in playtests; none comes from the design doc.
 *
 * @param altarWindow         how long the side with more pull has the shore altar to itself
 * @param holdToWin           how long the player must hold the treasure to finish the chapter
 * @param firstRivalRaid      how soon after the player claims it the rival raids for it
 * @param rivalRaidInterval   how long the rival waits between raids while the player holds it
 * @param guardShare          the share of the rival's army that guards the altar
 * @param rivalRaidShare      the share of its army the rival sends on a raid
 * @param rivalRaidMargin     how much stronger the raiding party must be than the player's army
 *                            for the rival to raid again (the first raid always goes ahead)
 * @param lootRaidInterval    how often the rival weighs a raid on the player's camp for grain and
 *                            timber, outside the treasure's hold; null for none (chapter one)
 */
public record ChapterSettings(
        Duration altarWindow,
        Duration holdToWin,
        Duration firstRivalRaid,
        Duration rivalRaidInterval,
        double guardShare,
        double rivalRaidShare,
        double rivalRaidMargin,
        Duration lootRaidInterval) {

    /** Chapter one: Kamadhenu. */
    public static ChapterSettings standard() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(30),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                null);
    }

    /** Chapter two: Uchchaihshravas. A longer hold than chapter one, and the rival raids for loot every 25 minutes. */
    public static ChapterSettings chapterTwo() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                Duration.ofMinutes(25));
    }
}
