package com.churnofages.rules.chapter;

import com.churnofages.rules.rival.Difficulty;

import java.time.Duration;
import java.time.Instant;

/**
 * The finale's one-time moves on the amrita, kept with its treasure state. Svarbhanu's disguise is
 * the rival's: once in the finale, the first time the player holds the amrita with
 * {@link #DISGUISE_COMES_WITH} or less of the countdown left, an asura in deva dress walks up to
 * their pavilion. The player's watchtower sees through him if its level is at least the
 * difficulty's {@link #disguiseStrength}; if not, he walks off with the amrita, with no battle.
 *
 * <p>Mohini's ruse is the player's: once in the finale, while the rival holds the amrita, they can
 * call her for {@link #MOHINI_TAPAS} tapas. For {@link #MOHINI_SPELL} after, or until the rival loses
 * the amrita, half of each kind of its troops and Durjaya sit spellbound when the player raids its camp.
 *
 * @param disguise   what became of Svarbhanu's disguise so far
 * @param disguiseAt when he came; null until he does
 * @param mohiniAt   when the player called Mohini; null until they do
 */
public record FinaleMoves(Disguise disguise, Instant disguiseAt, Instant mohiniAt) {

    public static final FinaleMoves NONE = new FinaleMoves(Disguise.NOT_YET, null, null);

    /** What calling Mohini costs, in tapas. A placeholder to tune. */
    public static final long MOHINI_TAPAS = 100;

    /** How long Mohini's spell lasts. A placeholder to tune. */
    public static final Duration MOHINI_SPELL = Duration.ofMinutes(10);

    /** Before Mohini's ruse, the moves were only Svarbhanu's. */
    public FinaleMoves(Disguise disguise, Instant disguiseAt) {
        this(disguise, disguiseAt, null);
    }

    /** When Mohini's spell ends, if she was called; it may end earlier, when the rival loses the amrita. */
    public Instant spellEndsAt() {
        return mohiniAt == null ? null : mohiniAt.plus(MOHINI_SPELL);
    }

    /** Whether Mohini's spell holds at {@code now}, on the clock alone. */
    public boolean spellOn(Instant now) {
        return mohiniAt != null && !now.isBefore(mohiniAt) && now.isBefore(spellEndsAt());
    }

    /** How much of the countdown is left when Svarbhanu comes, at the earliest. A placeholder to tune. */
    public static final Duration DISGUISE_COMES_WITH = Duration.ofMinutes(15);

    public enum Disguise {
        /** He hasn't come yet. */
        NOT_YET,
        /** The player's watchtower saw through him; the amrita stayed theirs. */
        CAUGHT,
        /** He got past the watchtower and took the amrita. */
        MISSED
    }

    public FinaleMoves {
        disguise = disguise == null ? Disguise.NOT_YET : disguise;
    }

    /**
     * The watchtower level that sees through Svarbhanu at this difficulty: 1 on easy, 2 on normal,
     * 3 on hard. A camp with no finished watchtower never catches him.
     */
    public static int disguiseStrength(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 1;
            case NORMAL -> 2;
            case HARD -> 3;
        };
    }

    FinaleMoves disguised(Disguise outcome, Instant at) {
        return new FinaleMoves(outcome, at, mohiniAt);
    }

    FinaleMoves mohini(Instant at) {
        return new FinaleMoves(disguise, disguiseAt, at);
    }
}
