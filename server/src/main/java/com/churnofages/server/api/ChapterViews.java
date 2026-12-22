package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.rules.chapter.ChapterSpec;
import com.churnofages.rules.chapter.TreasureState;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.UnitType;
import com.churnofages.server.chapter.ChapterService;
import com.churnofages.server.chapter.ChapterService.ChapterSnapshot;
import com.churnofages.server.raid.DefenseDocument;
import com.churnofages.server.raid.RaidDocument.ResultDoc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The JSON shapes for the current chapter's ending and the rival's raids on the player's camp. */
public final class ChapterViews {

    private ChapterViews() {
    }

    /**
     * GET /api/chapter, for the current chapter. {@code status} is NOT_RISEN, AT_ALTAR (waiting
     * at the shore altar), HELD_BY_YOU, HELD_BY_RIVAL, EVENT (an event such as the poison has risen
     * and not yet ended) or WON (held to the end, or the event ended: the chapter is complete).
     *
     * @param chapter      the current chapter's number
     * @param title        the current chapter's name
     * @param treasureKey  the treasure that ends it, as a key (KAMADHENU and so on)
     * @param treasure     the treasure's name
     * @param event        whether the chapter ends on an event, such as the poison, rather than a treasure
     * @param altarOpen    whether the player may raid the altar now
     * @param guards       who guards the altar, while it waits there
     * @param defenses     the rival's latest raids on the player's camp, newest first
     * @param completed    the chapters won so far, oldest first, each with the treasure kept for good
     * @param side         the chapter's side treasure, such as chapter five's Kaustubha gem; null in a
     *                     chapter without one. While it is being fought over, the fields above are its
     *                     own (treasureKey, status and so on), and it has no hold timer
     * @param rivalKeepsAt while the rival holds the chapter's treasure and may keep it (in chapter five,
     *                     once you keep the gem): when it keeps it and the chapter ends; null otherwise
     * @param astras       from chapter five: what tapas buys the champion in a raid; null before
     * @param countdownEndsAt in the finale, once the amrita has risen: when its countdown ends; null otherwise
     * @param outcome      once the finale is over: WON if the player held the amrita when the countdown
     *                     ended, LOST if the rival did; null until then
     * @param svarbhanu    in the finale: Svarbhanu's disguise, what became of it and the watchtower
     *                     level that sees through him; null in other chapters
     * @param mohini       in the finale: Mohini's ruse, whether it can be called and its spell; null in
     *                     other chapters
     */
    public record ChapterView(
            Instant serverTime,
            int chapter,
            String title,
            String treasureKey,
            String treasure,
            boolean event,
            String status,
            Instant roseAt,
            boolean playerWindow,
            Instant windowEndsAt,
            boolean altarOpen,
            boolean altarRaidUnderWay,
            Instant heldSince,
            Instant holdEndsAt,
            Instant nextRivalRaidAt,
            Instant wonAt,
            int grainBonusPercent,
            int raidSpeedPercent,
            int wallBonusPercent,
            long holdMinutes,
            List<GuardView> guards,
            List<DefenseView> defenses,
            List<CompletedView> completed,
            PoisonView poison,
            SideView side,
            Instant rivalKeepsAt,
            AstrasView astras,
            RaidWarningView raidWarning,
            int buildTimeCutPercent,
            Instant countdownEndsAt,
            String outcome,
            SvarbhanuView svarbhanu,
            MohiniView mohini,
            SummaryView summary) {

        static ChapterView of(ChapterSnapshot snapshot, List<DefenseDocument> defenses, Rules rules) {
            return of(snapshot, defenses, rules, null);
        }

        static ChapterView of(ChapterSnapshot snapshot, List<DefenseDocument> defenses, Rules rules,
                              ChapterService.FinaleSummary summary) {
            ChapterSpec chapter = snapshot.chapter();
            TreasureState s = snapshot.state();
            Treasure treasure = snapshot.active();
            boolean sideActive = treasure != chapter.treasure();
            Instant now = snapshot.serverTime();
            boolean altarOpen = s.altarOpen(now);
            List<GuardView> guards = new ArrayList<>();
            if (s.holder() == TreasureState.Holder.ALTAR) {
                snapshot.guards().forEach((type, n) -> guards.add(
                        new GuardView(type, rules.unitCatalog().spec(type).name(), n)));
            }
            return new ChapterView(now, chapter.number(), chapter.title(), treasure.name(),
                    treasure.displayName(), chapter.endsOnEvent(), status(s), s.roseAt(), s.playerWindow(),
                    s.windowEndsAt(), altarOpen, snapshot.altarRaidUnderWay(), s.heldSince(),
                    sideActive ? null : s.holdEndsAt(),
                    s.won() ? null : s.nextRivalRaidAt(), s.wonAt(), treasure.grainBonusPercent(),
                    treasure.raidSpeedPercent(), treasure.wallBonusPercent(),
                    chapter.settings().holdToWin().toMinutes(), guards,
                    defenses.stream().map(d -> DefenseView.of(d, rules)).toList(),
                    snapshot.won().stream().map(c -> CompletedView.of(c, snapshot)).toList(),
                    PoisonView.of(snapshot.progress().poison(), snapshot.poisonSettings()),
                    SideView.of(chapter, snapshot), snapshot.rivalKeepsAt(), AstrasView.of(chapter,
                            snapshot.progress().state(Treasure.KAUSTUBHA).playerHolds()),
                    RaidWarningView.of(snapshot.raidWarning()), treasure.buildTimeCutPercent(),
                    sideActive ? null : s.countdownEndsAt(chapter.settings()), outcome(chapter, s),
                    SvarbhanuView.of(chapter, s, snapshot), MohiniView.of(chapter, s, now), SummaryView.of(summary));
        }

        /** The campaign's result once the finale's countdown has ended; null before. */
        static String outcome(ChapterSpec chapter, TreasureState s) {
            if (!chapter.settings().hasCountdown() || !s.won()) {
                return null;
            }
            return s.playerHolds() ? "WON" : "LOST";
        }

        static String status(TreasureState s) {
            if (!s.risen()) {
                return "NOT_RISEN";
            }
            if (s.won()) {
                return "WON";
            }
            if (s.isEvent()) {
                return "EVENT";
            }
            return switch (s.holder()) {
                case ALTAR -> "AT_ALTAR";
                case PLAYER -> "HELD_BY_YOU";
                case RIVAL -> "HELD_BY_RIVAL";
            };
        }
    }

    public record GuardView(UnitType type, String name, int count) {
    }

    /**
     * Mohini's ruse in the finale. {@code canCall} is true while the asuras hold the amrita and she
     * hasn't been called; {@code calledAt} and {@code spellEndsAt} once she has; {@code spellOn}
     * while her spell holds; {@code tapas} is what she costs and {@code spellMinutes} how long it lasts.
     */
    /**
     * How the campaign went, once the finale is over. {@code startedAt} is null on campaigns saved
     * before that was kept. {@code svarbhanu} is CAUGHT, MISSED or NOT_YET.
     */
    public record SummaryView(String outcome, String difficulty, Instant startedAt, Instant endedAt, int treasuresKept,
                              int treasuresRisen, long raidsWon, long raidsFought, long raidsHeldOff,
                              long raidsDefended, String svarbhanu) {
        static SummaryView of(ChapterService.FinaleSummary s) {
            if (s == null) {
                return null;
            }
            return new SummaryView(s.outcome(), s.difficulty() == null ? null : s.difficulty().name(), s.startedAt(),
                    s.endedAt(), s.treasuresKept(), s.treasuresRisen(), s.raidsWon(), s.raidsFought(), s.raidsHeldOff(),
                    s.raidsDefended(), s.svarbhanu());
        }
    }

    public record MohiniView(boolean canCall, Instant calledAt, Instant spellEndsAt, boolean spellOn, long tapas,
                             long spellMinutes) {
        static MohiniView of(ChapterSpec chapter, TreasureState s, Instant now) {
            if (!chapter.settings().hasCountdown()) {
                return null;
            }
            var m = s.finale();
            return new MohiniView(s.rivalHolds() && !s.won() && m.mohiniAt() == null, m.mohiniAt(), m.spellEndsAt(),
                    s.spellOn(now), com.churnofages.rules.chapter.FinaleMoves.MOHINI_TAPAS,
                    com.churnofages.rules.chapter.FinaleMoves.MOHINI_SPELL.toMinutes());
        }
    }

    /**
     * Svarbhanu's disguise in the finale. {@code status} is NOT_YET, CAUGHT (your watchtower saw
     * through him) or MISSED (he took the amrita); {@code at} is when he came; {@code needLevel} is the
     * watchtower level that sees through him at this difficulty and {@code towerLevel} your highest.
     */
    public record SvarbhanuView(String status, Instant at, int needLevel, int towerLevel, String difficulty) {
        static SvarbhanuView of(ChapterSpec chapter, TreasureState s, ChapterSnapshot snapshot) {
            if (!chapter.settings().hasCountdown() || snapshot.difficulty() == null) {
                return null;
            }
            return new SvarbhanuView(s.finale().disguise().name(), s.finale().disguiseAt(),
                    com.churnofages.rules.chapter.FinaleMoves.disguiseStrength(snapshot.difficulty()),
                    snapshot.towerLevel(), snapshot.difficulty().name());
        }
    }

    /**
     * The rival's raid the player's watchtower sees coming, from chapter six: when it lands, LOOT
     * or TREASURE, roughly how many troops, for a TREASURE raid which treasure it comes for, and
     * the rival's forge levels.
     */
    public record RaidWarningView(Instant at, String kind, int troops, String treasure, int weapons, int armor) {
        static RaidWarningView of(com.churnofages.rules.chapter.RaidWarning w) {
            if (w == null) {
                return null;
            }
            return new RaidWarningView(w.at(), w.kind().name(), w.troops(),
                    w.treasure() == null ? null : w.treasure().displayName(), w.forge().weapons(), w.forge().armor());
        }
    }

    /**
     * What tapas buys the champion in a raid, from chapter five: the first astra blast is free, and
     * each one after it, up to {@code maxBlasts} in all, costs {@code tapasPerExtra}, paid when the
     * raid ends. A blast needs {@code rechargeSeconds} before the next. {@code gem} is true while
     * the player holds the Kaustubha gem, which halves both.
     */
    public record AstrasView(int maxBlasts, long tapasPerExtra, int rechargeSeconds, boolean gem) {
        static AstrasView of(ChapterSpec chapter, boolean gem) {
            if (chapter.number() < com.churnofages.rules.raid.AstraPower.FROM_CHAPTER) {
                return null;
            }
            long tickMillis = com.churnofages.rules.raid.RaidSettings.standard().tickMillis();
            com.churnofages.rules.raid.AstraPower power =
                    com.churnofages.rules.raid.AstraPower.forTapas(0, gem);
            return new AstrasView(com.churnofages.rules.raid.AstraPower.MAX_BLASTS, power.tapasPerExtra(),
                    (int) (power.rechargeTicks() * tickMillis / 1000), gem);
        }
    }

    /**
     * A chapter's side treasure, such as chapter five's Kaustubha gem. {@code status} is NOT_RISEN,
     * AT_ALTAR, HELD_BY_YOU or HELD_BY_RIVAL while it is fought over, then KEPT_BY_YOU or
     * KEPT_BY_RIVAL once it locks, when the chapter's own treasure ({@code locksWith}) rises.
     *
     * @param active          whether it is the treasure being fought over now
     * @param risesAtPercent  where it rises on the meter
     * @param locksAtPercent  where the chapter's own treasure rises and locks it
     */
    public record SideView(String treasureKey, String treasure, String status, boolean active, int risesAtPercent,
                           String locksWithKey, String locksWith, int locksAtPercent) {
        static SideView of(ChapterSpec chapter, ChapterSnapshot snapshot) {
            Treasure side = chapter.sideTreasure();
            if (side == null) {
                return null;
            }
            TreasureState s = snapshot.progress().state(side);
            String status = s.won() ? (s.playerHolds() ? "KEPT_BY_YOU" : "KEPT_BY_RIVAL") : ChapterView.status(s);
            return new SideView(side.name(), side.displayName(), status, snapshot.active() == side,
                    percent(side), chapter.treasure().name(), chapter.treasure().displayName(),
                    percent(chapter.treasure()));
        }

        private static int percent(Treasure t) {
            return (int) Math.round(100.0 * t.points() / com.churnofages.rules.churn.ChurnCatalog.METER_FULL);
        }
    }

    /**
     * Halahala, the poison, in chapter three; null until it rises. Containment is out of
     * {@code goal} points from both sides together.
     *
     * @param yourTiles      tiles it covers in your camp
     * @param rivalTiles     tiles it covers in the rival's camp
     * @param nextSpreadAt   when it next spreads one tile further in each camp; null once contained
     * @param percent        containment so far, from 0 to 100
     * @param slowAtPercent  containment from which it spreads half as often
     */
    public record PoisonView(Instant roseAt, int yourTiles, int rivalTiles, Instant nextSpreadAt, int yourOffered,
                             int rivalOffered, int goal, int percent, int slowAtPercent, Instant containedAt,
                             CostView offering, int maxOffering, CostView cleansing, int blessingPercent,
                             List<PoisonEventView> events) {
        static PoisonView of(com.churnofages.rules.chapter.Poison p, com.churnofages.rules.chapter.PoisonSettings s) {
            if (p == null) {
                return null;
            }
            return new PoisonView(p.roseAt(), p.playerTiles().size(), p.rivalTiles().size(), p.nextSpreadAt(),
                    p.playerOffered(), p.rivalOffered(), s.goal(), s.percent(p.offered()), s.slowAtPercent(),
                    p.containedAt(), CostView.of(s.offering()), s.maxOffering(), CostView.of(s.cleansing()),
                    com.churnofages.rules.churn.Treasure.HALAHALA.pullBonusPercent(),
                    p.events().reversed().stream().map(PoisonEventView::of).toList());
        }
    }

    /**
     * Something that happened while the poison was out, newest first: RIVAL_OFFERED ({@code count}
     * offerings), RIVAL_CLEANSED, or REACHED_YOUR_BUILDING ({@code building} names it).
     */
    public record PoisonEventView(Instant at, String kind, int count, String building) {
        static PoisonEventView of(com.churnofages.rules.chapter.PoisonEvent e) {
            return new PoisonEventView(e.at(), e.kind().name(), e.count(),
                    e.building() == null ? null : e.building().name());
        }
    }

    /** What something costs in grain, timber, tapas and ore. */
    public record CostView(long grain, long timber, long tapas, long ore) {
        static CostView of(com.churnofages.rules.model.Cost c) {
            return new CostView(c.grain(), c.timber(), c.tapas(), c.ore());
        }
    }

    /**
     * A chapter the player has won: its treasure is theirs for good, or, for a chapter that ends on
     * an event, the event is over.
     */
    public record CompletedView(int chapter, String title, String treasureKey, String treasure, boolean event,
                                Instant wonAt, int grainBonusPercent, int raidSpeedPercent, int pullBonusPercent,
                                int wallBonusPercent, boolean yours, String sideTreasureKey, String sideTreasure,
                                Boolean sideYours, int buildTimeCutPercent) {
        static CompletedView of(ChapterSpec c, ChapterSnapshot snapshot) {
            TreasureState s = snapshot.progress().state(c.treasure());
            Treasure side = c.sideTreasure();
            return new CompletedView(c.number(), c.title(), c.treasure().name(), c.treasure().displayName(), c.endsOnEvent(),
                    s.wonAt(), c.treasure().grainBonusPercent(), c.treasure().raidSpeedPercent(),
                    c.treasure().pullBonusPercent(), c.treasure().wallBonusPercent(), s.playerHolds(),
                    side == null ? null : side.name(), side == null ? null : side.displayName(),
                    side == null ? null : snapshot.progress().state(side).playerHolds(),
                    c.treasure().buildTimeCutPercent());
        }
    }

    /**
     * One rival raid on the player's camp. {@code held} is true when the player's camp held:
     * the rival lost. Losses are the player's own ({@code yourLosses}) and the rival's.
     * {@code champion} names the asura champion if he led it (chapter three on), and {@code astra}
     * names his astra if he fired it; both are null otherwise. {@code wallsBroken} counts the
     * player's walls it broke, which stay broken until laid again.
     */
    public record DefenseView(String id, Instant at, boolean held, boolean tookTreasure, int destructionPercent,
                              long lootGrain, long lootTimber, long lootTapas, List<RaidViews.LossView> yourLosses,
                              List<RaidViews.LossView> theirLosses, boolean seen, String champion, String astra,
                              boolean championFell, int wallsBroken, List<RaidViews.LossView> yourReturned,
                              int astrasFired, long astraTapas, long lootOre) {
        static DefenseView of(DefenseDocument d, Rules rules) {
            ResultDoc r = d.getResult();
            boolean led = d.isAsuraChampion() && d.getInputs() != null
                    && d.getInputs().stream().anyMatch(i -> "DROP_CHAMPION".equals(i.kind()));
            int astras = led ? (int) d.getInputs().stream().filter(i -> "FIRE_ASTRA".equals(i.kind())).count() : 0;
            boolean fired = astras > 0;
            com.churnofages.rules.raid.RaidSettings settings = com.churnofages.rules.raid.RaidSettings.standard();
            com.churnofages.rules.model.Faction asura = com.churnofages.rules.model.Faction.ASURA;
            return new DefenseView(d.getId(), d.getAt(), !r.victory(), d.isTookTreasure(), r.destructionPercent(),
                    r.lootGrain(), r.lootTimber(), r.lootTapas(), losses(r.defenderLosses(), rules), losses(r.attackerLosses(), rules),
                    d.isSeen(), led ? settings.champion(asura).name() : null,
                    fired ? settings.astra(asura).name() : null, led && r.championFell(),
                    r.wallsBroken() == null ? 0 : r.wallsBroken().size(), losses(r.defenderReturned(), rules),
                    astras, r.astraTapasPaid(), r.lootOreTaken());
        }
    }

    private static List<RaidViews.LossView> losses(Map<String, Integer> losses, Rules rules) {
        List<RaidViews.LossView> out = new ArrayList<>();
        if (losses == null) {
            return out;
        }
        for (UnitType type : UnitType.values()) {
            int n = losses.getOrDefault(type.name(), 0);
            if (n > 0) {
                out.add(new RaidViews.LossView(type, rules.unitCatalog().spec(type).name(), n));
            }
        }
        return out;
    }
}
