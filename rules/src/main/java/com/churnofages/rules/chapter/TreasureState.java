package com.churnofages.rules.chapter;

import java.time.Instant;

/**
 * Where one chapter's treasure stands: Kamadhenu in chapter one, and so on. Before it rises every
 * field is null and the counts are 0.
 *
 * @param roseAt             when it rose at the shore altar
 * @param holder             who has it now; null for an event such as the poison, which nobody holds
 * @param playerWindow       whether the player got the first raid window at the altar
 * @param windowEndsAt       when the player's altar window closes (null if the rival had the window)
 * @param heldSince          when the current holder took it
 * @param holdEndsAt         while the player holds it: when the chapter is won if they still do
 * @param nextRivalRaidAt    while the player holds it: when the rival next tries to raid for it
 * @param rivalRaidsLaunched rival raids for the treasure so far, used to give each its own seed
 * @param rivalRaidsThisHold rival raids since the player last claimed it
 * @param wonAt              when the player finished the chapter by holding it to the end, and they keep it
 *                           for good; for an event, when it ended
 * @param finale             in the finale, the one-time moves made on the amrita so far; {@link FinaleMoves#NONE}
 *                           for every other treasure
 */
public record TreasureState(
        Instant roseAt,
        Holder holder,
        boolean playerWindow,
        Instant windowEndsAt,
        Instant heldSince,
        Instant holdEndsAt,
        Instant nextRivalRaidAt,
        int rivalRaidsLaunched,
        int rivalRaidsThisHold,
        Instant wonAt,
        FinaleMoves finale) {

    public TreasureState {
        finale = finale == null ? FinaleMoves.NONE : finale;
    }

    /** A treasure with no finale moves: every treasure but the amrita, and the amrita until one is made. */
    public TreasureState(Instant roseAt, Holder holder, boolean playerWindow, Instant windowEndsAt, Instant heldSince,
                         Instant holdEndsAt, Instant nextRivalRaidAt, int rivalRaidsLaunched, int rivalRaidsThisHold,
                         Instant wonAt) {
        this(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, nextRivalRaidAt, rivalRaidsLaunched,
                rivalRaidsThisHold, wonAt, FinaleMoves.NONE);
    }

    public enum Holder {
        /** Still at the shore altar, waiting to be claimed. */
        ALTAR,
        PLAYER,
        RIVAL
    }

    public static final TreasureState NOT_RISEN =
            new TreasureState(null, null, false, null, null, null, null, 0, 0, null);

    /** An event such as the poison, risen at {@code at}: nobody holds it, and it runs until its goal is met. */
    public static TreasureState eventRose(Instant at) {
        return new TreasureState(at, null, false, null, null, null, null, 0, 0, null);
    }

    /** Whether this is a risen event, which nobody holds, rather than a treasure. */
    public boolean isEvent() {
        return roseAt != null && holder == null;
    }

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

    TreasureState takenBy(Holder newHolder, Instant at) {
        return new TreasureState(roseAt, newHolder, playerWindow, windowEndsAt, at, null, null,
                rivalRaidsLaunched, 0, wonAt, finale);
    }

    TreasureState claimedByPlayer(Instant at, ChapterSettings settings) {
        return claimedByPlayer(at, settings, true);
    }

    /**
     * Claimed by the player at {@code at}. With {@code timed} false there is no hold timer: a side
     * treasure such as the Kaustubha gem is kept by whoever holds it when the chapter's own
     * treasure rises.
     */
    TreasureState claimedByPlayer(Instant at, ChapterSettings settings, boolean timed) {
        Instant holdEnds = !timed ? null : settings.hasCountdown() ? countdownEndsAt(settings) : at.plus(settings.holdToWin());
        return new TreasureState(roseAt, Holder.PLAYER, playerWindow, windowEndsAt, at,
                holdEnds, at.plus(settings.firstRivalRaid()), rivalRaidsLaunched, 0, null, finale);
    }

    /** In the finale: when the countdown that started with the treasure rising ends; null in other chapters. */
    public Instant countdownEndsAt(ChapterSettings settings) {
        return settings.hasCountdown() && roseAt != null ? roseAt.plus(settings.countdown()) : null;
    }

    /**
     * Locked at {@code at} to whoever holds it, for good: a side treasure when its chapter's own
     * treasure rises, or the chapter's treasure when the rival has held it to the end. A treasure
     * still waiting at the altar goes to the rival, as when an altar window closes unclaimed.
     */
    TreasureState lockedAt(Instant at) {
        Holder keeper = holder == Holder.ALTAR ? Holder.RIVAL : holder;
        Instant since = holder == Holder.ALTAR ? at : heldSince;
        return new TreasureState(roseAt, keeper, playerWindow, windowEndsAt, since, null, null,
                rivalRaidsLaunched, rivalRaidsThisHold, at, finale);
    }

    /**
     * While the rival holds it: when the rival keeps it for good if nobody takes it first, given
     * how long a hold lasts. Only a chapter that lets the rival keep its treasure uses this.
     */
    public Instant rivalKeepsAt(java.time.Duration hold) {
        return holder == Holder.RIVAL && heldSince != null && wonAt == null ? heldSince.plus(hold) : null;
    }

    TreasureState afterRivalRaid(Instant at, boolean rivalWon, ChapterSettings settings) {
        if (rivalWon) {
            return new TreasureState(roseAt, Holder.RIVAL, playerWindow, windowEndsAt, at, null, null,
                    rivalRaidsLaunched + 1, 0, null, finale);
        }
        return new TreasureState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt,
                at.plus(settings.rivalRaidInterval()), rivalRaidsLaunched + 1, rivalRaidsThisHold + 1, null, finale);
    }

    TreasureState rivalWaits(Instant until) {
        return new TreasureState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, until,
                rivalRaidsLaunched, rivalRaidsThisHold, wonAt, finale);
    }

    /** An event ended at {@code at}, with {@code keeper} keeping what it leaves behind (null for nobody). */
    TreasureState endedAt(Instant at, Holder keeper) {
        return new TreasureState(roseAt, keeper, false, null, null, null, null, 0, 0, at);
    }

    TreasureState wonAt(Instant at) {
        return new TreasureState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, null,
                rivalRaidsLaunched, rivalRaidsThisHold, at, finale);
    }

    /**
     * In the finale, while the player holds the amrita and Svarbhanu hasn't come: when he comes, the
     * later of when they took it and {@link FinaleMoves#DISGUISE_COMES_WITH} before the countdown ends.
     * Null otherwise.
     */
    public Instant disguiseDueAt(ChapterSettings settings) {
        Instant ends = countdownEndsAt(settings);
        if (ends == null || holder != Holder.PLAYER || wonAt != null || finale.disguise() != FinaleMoves.Disguise.NOT_YET
                || heldSince == null) {
            return null;
        }
        Instant earliest = ends.minus(FinaleMoves.DISGUISE_COMES_WITH);
        return heldSince.isAfter(earliest) ? heldSince : earliest;
    }

    /** The player called Mohini at {@code at}. */
    TreasureState mohiniCalled(Instant at) {
        return new TreasureState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, nextRivalRaidAt,
                rivalRaidsLaunched, rivalRaidsThisHold, wonAt, finale.mohini(at));
    }

    /** Whether Mohini's spell holds at {@code now}: called within its time, and the rival still holding the amrita. */
    public boolean spellOn(Instant now) {
        return holder == Holder.RIVAL && wonAt == null && finale.spellOn(now);
    }

    /** Svarbhanu came at {@code at}. Caught, nothing else changes; missed, he takes the amrita to the rival. */
    TreasureState svarbhanu(boolean caught, Instant at) {
        if (caught) {
            return new TreasureState(roseAt, holder, playerWindow, windowEndsAt, heldSince, holdEndsAt, nextRivalRaidAt,
                    rivalRaidsLaunched, rivalRaidsThisHold, wonAt, finale.disguised(FinaleMoves.Disguise.CAUGHT, at));
        }
        return new TreasureState(roseAt, Holder.RIVAL, playerWindow, windowEndsAt, at, null, null,
                rivalRaidsLaunched, 0, null, finale.disguised(FinaleMoves.Disguise.MISSED, at));
    }
}
