package com.churnofages.rules.raid;

/**
 * How many astra blasts a champion may fire in one raid, and what each blast after the first
 * costs. From chapter five, tapas buys extra blasts: the first stays free, each extra one is paid
 * in tapas when the raid ends, and a blast needs time to recharge before the next. Every number
 * in {@link #forTapas(long)} is a placeholder to tune in playtests.
 *
 * @param blasts         blasts allowed in the raid, the free one included; at least 1
 * @param rechargeTicks  battle steps between one blast and the next
 * @param tapasPerExtra  tapas paid for each blast after the first
 * @param gem            whether the champion wears the Kaustubha gem, which is what makes the
 *                       recharge and the cost lower; the raid map draws it on the champion
 */
public record AstraPower(int blasts, int rechargeTicks, long tapasPerExtra, boolean gem) {

    /** One free blast, as every raid had before chapter five. */
    public static final AstraPower ONE = new AstraPower(1, 0, 0);

    /** The chapter from which tapas buys extra blasts. */
    public static final int FROM_CHAPTER = 5;

    /** The most blasts in one raid, the free one included. */
    public static final int MAX_BLASTS = 3;

    /** Placeholder: tapas for each extra blast. */
    public static final long TAPAS_PER_EXTRA = 80;

    /** Placeholder: 30 seconds between blasts, at 100 ms a battle step. */
    public static final int RECHARGE_TICKS = 300;

    /**
     * What a camp may fire for its tapas, worn with the Kaustubha gem or not. The gem halves the
     * recharge and the tapas each extra blast costs (placeholders to tune).
     */
    public static AstraPower forTapas(long tapas, boolean gem) {
        if (!gem) {
            return forTapas(tapas);
        }
        AstraPower p = forTapas(tapas, RECHARGE_TICKS / 2, TAPAS_PER_EXTRA / 2);
        return new AstraPower(p.blasts(), p.rechargeTicks(), p.tapasPerExtra(), true);
    }

    /** Blasts, recharge and cost, without the gem. */
    public AstraPower(int blasts, int rechargeTicks, long tapasPerExtra) {
        this(blasts, rechargeTicks, tapasPerExtra, false);
    }

    public AstraPower {
        if (blasts < 1 || rechargeTicks < 0 || tapasPerExtra < 0) {
            throw new IllegalArgumentException("A champion has at least one blast, and costs can't be negative");
        }
    }

    /**
     * What a camp with {@code tapas} in store may fire in a raid: the free blast, and as many extra
     * blasts as its tapas pays for, up to {@link #MAX_BLASTS} in all.
     */
    public static AstraPower forTapas(long tapas) {
        return forTapas(tapas, RECHARGE_TICKS, TAPAS_PER_EXTRA);
    }

    /** As {@link #forTapas(long)}, with this recharge and cost, as a treasure can change them. */
    public static AstraPower forTapas(long tapas, int rechargeTicks, long tapasPerExtra) {
        long extra = tapasPerExtra <= 0 ? MAX_BLASTS - 1 : Math.max(0, tapas) / tapasPerExtra;
        int blasts = (int) Math.min(MAX_BLASTS, 1 + extra);
        return new AstraPower(blasts, rechargeTicks, tapasPerExtra);
    }

    /** Tapas owed for {@code fired} blasts: every one after the first. */
    public long tapasFor(int fired) {
        return Math.max(0, fired - 1) * tapasPerExtra;
    }
}
