package com.churnofages.rules.chapter;

import java.time.Instant;

/**
 * Where Kamadhenu stands in chapter one. Before it rises every field is null and the counts are 0.
 *
 * @param roseAt             when it rose at the shore altar
 * @param holder             who has it now
 * @param playerWindow       whether the player got the first raid window at the altar
 * @param windowEndsAt       when the player's altar window closes (null if the rival had the window)
 * @param heldSince          when the current holder took it
 * @param holdEndsAt         while the player holds it: when the chapter is won if they still do
 * @param nextRivalRaidAt    while the player holds it: when the rival next tries to raid for it
 * @param rivalRaidsLaunched rival raids for Kamadhenu so far, used to give each its own seed
 * @param rivalRaidsThisHold rival raids since the player last claimed it
 * @param wonAt              when the player finished the chapter by holding it to the end
 */
public record KamadhenuState(
        Instant roseAt,
        Holder holder,
        boolean playerWindow,
        Instant windowEndsAt,
        Instant heldSince,
        Instant holdEndsAt,
        Instant nextRivalRaidAt,
        int rivalRaidsLaunched,
        int rivalRaidsThisHold,
        Instant wonAt) {

    public enum Holder {
        /** Still at the shore altar, waiting to be claimed. */
        ALTAR,
        PLAYER,
        RIVAL
    }

    public static final KamadhenuState NOT_RISEN =
            new KamadhenuState(null, null, false, null, null, null, null, 0, 0, null);

    public boolean risen() {
        return roseAt != null;
    }

    public boolean won() {
        return wonAt != null;
    }

    /** The player holds it, or kept it for good by finishing the chapter. */
    public boolean playerHolds() {
        return holder == Holder.PLAYER;
    }

    public boolean rivalHolds() {
        return holder == Holder.RIVAL;
    }

    /** Whether the player may start a raid on the shore altar at {@code now}. */
    public boolean altarOpen(Instant now) {
        return holder == Holder.ALTAR && playerWindow && now.isBefore(windowEndsAt);
    }

    KamadhenuState takenBy(Holder newHolder, Instant at) {
        return new KamadhenuState(roseAt, newHolder, playerWindow, windowEndsAt, at, null, null,
                rivalRaidsLaunched, 0, wonAt);
    }

    KamadhenuState claimedByPlayer(Instant at, ChapterSettings settings) {
        return new KamadhenuState(roseAt, Holder.PLAYER, playerWindow, windowEndsAt, at,
                at.plus(settings.holdToWin()), at.plus(settings.firstRivalRaid()), rivalRaidsLaunched, 0, null);
    }

    KamadhenuState afterRivalRaid(Instant at, boolean rivalWon, ChapterSettings settings) {
        if (rivalWon) {
            return new KamadhenuState(roseAt, Holder.RIVAL, playerWindow, windowEndsAt, at, null, null,
                    rivalRaidsLaunched + 1, 0, null);
        }
        return new KamadhenuState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt,
                at.plus(settings.rivalRaidInterval()), rivalRaidsLaunched + 1, rivalRaidsThisHold + 1, null);
    }

    KamadhenuState rivalWaits(Instant until) {
        return new KamadhenuState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, until,
                rivalRaidsLaunched, rivalRaidsThisHold, wonAt);
    }

    KamadhenuState wonAt(Instant at) {
        return new KamadhenuState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, null,
                rivalRaidsLaunched, rivalRaidsThisHold, at);
    }
}
