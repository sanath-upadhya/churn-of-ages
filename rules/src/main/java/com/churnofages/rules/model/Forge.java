package com.churnofages.rules.model;

import java.time.Instant;
import java.util.Objects;

/**
 * What a camp's forge has done for its troops (chapter six): the level each line has reached,
 * and the one job it is working on, if any. Levels apply to every troop and siege unit the camp
 * sends or defends with, never to its champion.
 *
 * @param weapons        weapons level reached, 0 to 3
 * @param armor          armour level reached, 0 to 3
 * @param job            the line being worked on; null when the forge is idle
 * @param jobFinishesAt  when that job is done; null when idle
 */
public record Forge(int weapons, int armor, ForgeLine job, Instant jobFinishesAt) {

    /** A camp whose forge has done nothing: every camp before chapter six. */
    public static final Forge NONE = new Forge(0, 0, null, null);

    public Forge {
        if (weapons < 0 || armor < 0) {
            throw new IllegalArgumentException("Forge levels can't be negative");
        }
        if ((job == null) != (jobFinishesAt == null)) {
            throw new IllegalArgumentException("A forge job needs both its line and its finish time");
        }
    }

    /** A forge with these levels and no job running. */
    public static Forge of(int weapons, int armor) {
        return new Forge(weapons, armor, null, null);
    }

    public boolean busy() {
        return job != null;
    }

    public int level(ForgeLine line) {
        return line == ForgeLine.WEAPONS ? weapons : armor;
    }

    /** The level this line's job will reach, or the next level when idle. */
    public int nextLevel(ForgeLine line) {
        return level(line) + 1;
    }

    /** This forge working on {@code line} until {@code finishesAt}. */
    public Forge started(ForgeLine line, Instant finishesAt) {
        return new Forge(weapons, armor, Objects.requireNonNull(line), Objects.requireNonNull(finishesAt));
    }

    /** This forge with its job done: the line one level up, and idle. */
    public Forge finished() {
        if (job == null) {
            return this;
        }
        return job == ForgeLine.WEAPONS
                ? new Forge(weapons + 1, armor, null, null)
                : new Forge(weapons, armor + 1, null, null);
    }

    /** Just the levels, with any running job left out: what a raid takes with it. */
    public Forge levels() {
        return busy() ? of(weapons, armor) : this;
    }
}
