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
 * @param snares              how many asura snares hold the treasure on its raid map. With none
 *                            (chapter one) the treasure waits on the warded altar; with some, on
 *                            the shore dais, and the raid is won by cutting them all
 * @param asuraChampion       whether Durjaya leads the rival's raids and guards its Sabha
 * @param stockade            whether a stockade with one gate rings the altar on the treasure's
 *                            raid map (chapter four), so the raid has to break in first
 * @param countdown           in the finale: one fixed countdown from the treasure rising, in place of
 *                            the hold timer. Whoever holds it when the countdown ends keeps it, and
 *                            the rival holding it then wins. Loot raids stop once it rises. Null for
 *                            a chapter with a hold timer
 */
public record ChapterSettings(
        Duration altarWindow,
        Duration holdToWin,
        Duration firstRivalRaid,
        Duration rivalRaidInterval,
        double guardShare,
        double rivalRaidShare,
        double rivalRaidMargin,
        Duration lootRaidInterval,
        int snares,
        boolean asuraChampion,
        boolean stockade,
        Duration countdown) {

    /** A chapter with a hold timer and no countdown: every chapter before the finale. */
    public ChapterSettings(Duration altarWindow, Duration holdToWin, Duration firstRivalRaid,
                           Duration rivalRaidInterval, double guardShare, double rivalRaidShare,
                           double rivalRaidMargin, Duration lootRaidInterval, int snares, boolean asuraChampion,
                           boolean stockade) {
        this(altarWindow, holdToWin, firstRivalRaid, rivalRaidInterval, guardShare, rivalRaidShare,
                rivalRaidMargin, lootRaidInterval, snares, asuraChampion, stockade, null);
    }

    public ChapterSettings {
        if (snares < 0) {
            throw new IllegalArgumentException("Snares can't be negative");
        }
    }

    /** A chapter with no stockade round the altar. */
    public ChapterSettings(Duration altarWindow, Duration holdToWin, Duration firstRivalRaid,
                           Duration rivalRaidInterval, double guardShare, double rivalRaidShare,
                           double rivalRaidMargin, Duration lootRaidInterval, int snares, boolean asuraChampion) {
        this(altarWindow, holdToWin, firstRivalRaid, rivalRaidInterval, guardShare, rivalRaidShare,
                rivalRaidMargin, lootRaidInterval, snares, asuraChampion, false);
    }

    /** A chapter without the asura champion. */
    public ChapterSettings(Duration altarWindow, Duration holdToWin, Duration firstRivalRaid,
                           Duration rivalRaidInterval, double guardShare, double rivalRaidShare,
                           double rivalRaidMargin, Duration lootRaidInterval, int snares) {
        this(altarWindow, holdToWin, firstRivalRaid, rivalRaidInterval, guardShare, rivalRaidShare,
                rivalRaidMargin, lootRaidInterval, snares, false);
    }

    /** A chapter whose treasure waits on the warded altar, with no snares. */
    public ChapterSettings(Duration altarWindow, Duration holdToWin, Duration firstRivalRaid,
                           Duration rivalRaidInterval, double guardShare, double rivalRaidShare,
                           double rivalRaidMargin, Duration lootRaidInterval) {
        this(altarWindow, holdToWin, firstRivalRaid, rivalRaidInterval, guardShare, rivalRaidShare,
                rivalRaidMargin, lootRaidInterval, 0);
    }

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

    /**
     * Chapter two: Uchchaihshravas. The horse stands on the shore dais held by three snares, the
     * hold is longer than chapter one's, and the rival raids for loot every 25 minutes.
     */
    public static ChapterSettings chapterTwo() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                Duration.ofMinutes(25),
                3);
    }

    /**
     * Chapter three: Halahala. Nothing is claimed or held, so the altar window, hold timer and
     * treasure raids don't apply; the rival goes on raiding for loot every 25 minutes, led by
     * Durjaya, who also guards its Sabha.
     */
    public static ChapterSettings chapterThree() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                Duration.ofMinutes(25),
                0,
                true);
    }

    /**
     * Chapter four: Airavata. The elephant waits on the warded shore altar inside the asuras'
     * stockade, the hold is as long as the horse's, and the rival goes on raiding for loot every 25
     * minutes, led by Durjaya.
     */
    public static ChapterSettings chapterFour() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                Duration.ofMinutes(25),
                0,
                true,
                true);
    }

    /**
     * Chapter five: the Kaustubha gem and the Parijata tree. Both wait on the warded shore altar.
     * The gem has no hold timer: it locks to whoever holds it when the tree rises. The tree's hold
     * is as long as the horse's, and the rival goes on raiding for loot every 25 minutes, led by
     * Durjaya.
     */
    public static ChapterSettings chapterFive() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                Duration.ofMinutes(25),
                0,
                true,
                false);
    }

    /**
     * Chapter six: the Kalpavriksha, the wish-granting tree. It waits on the warded shore altar
     * (its fire braziers come with its raid), the hold is as long as the horse's, and the rival
     * goes on raiding for loot every 25 minutes, led by Durjaya.
     */
    public static ChapterSettings chapterSix() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                Duration.ofMinutes(5),
                Duration.ofMinutes(10),
                0.5,
                0.7,
                1.2,
                Duration.ofMinutes(25),
                0,
                true,
                false);
    }

    /**
     * Chapter seven, the finale: the amrita. Its pot waits on the warded shore altar (2,000 hit
     * points) inside the asuras' stockade, with Durjaya among the guards, and one fixed
     * 60-minute countdown runs from the moment it rises: whoever holds it when the countdown ends
     * wins the campaign. The rival raids for it 5 minutes after the player takes it and then every
     * 8 minutes, a little more readily than before (1.1x stronger), and guards it with 60% of its
     * army. It raids for loot every 25 minutes until the amrita rises, and not after.
     */
    public static ChapterSettings chapterSeven() {
        return new ChapterSettings(
                Duration.ofMinutes(15),
                Duration.ofMinutes(60),
                Duration.ofMinutes(5),
                Duration.ofMinutes(8),
                0.6,
                0.7,
                1.1,
                Duration.ofMinutes(25),
                0,
                true,
                true,
                Duration.ofMinutes(60));
    }

    /** Whether this chapter ends on one fixed countdown rather than a hold timer: the finale. */
    public boolean hasCountdown() {
        return countdown != null;
    }
}
