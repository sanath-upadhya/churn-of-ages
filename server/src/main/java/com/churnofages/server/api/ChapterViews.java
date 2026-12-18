package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.rules.chapter.ChapterSettings;
import com.churnofages.rules.chapter.KamadhenuState;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.UnitType;
import com.churnofages.server.chapter.ChapterService.ChapterSnapshot;
import com.churnofages.server.raid.DefenseDocument;
import com.churnofages.server.raid.RaidDocument.ResultDoc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The JSON shapes for chapter one's ending and the rival's raids on the player's camp. */
public final class ChapterViews {

    private ChapterViews() {
    }

    /**
     * GET /api/chapter. {@code status} is NOT_RISEN, AT_ALTAR (waiting at the shore altar),
     * HELD_BY_YOU, HELD_BY_RIVAL or WON (held to the end: chapter one is complete).
     *
     * @param altarOpen    whether the player may raid the altar now
     * @param guards       who guards the altar, while it waits there
     * @param defenses     the rival's latest raids on the player's camp, newest first
     */
    public record ChapterView(
            Instant serverTime,
            String treasure,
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
            long holdMinutes,
            List<GuardView> guards,
            List<DefenseView> defenses) {

        static ChapterView of(ChapterSnapshot snapshot, ChapterSettings settings, List<DefenseDocument> defenses,
                              Rules rules) {
            KamadhenuState s = snapshot.state();
            Instant now = snapshot.serverTime();
            boolean altarOpen = s.altarOpen(now);
            List<GuardView> guards = new ArrayList<>();
            if (s.holder() == KamadhenuState.Holder.ALTAR) {
                snapshot.guards().forEach((type, n) -> guards.add(
                        new GuardView(type, rules.unitCatalog().spec(type).name(), n)));
            }
            return new ChapterView(now, Treasure.KAMADHENU.displayName(), status(s), s.roseAt(), s.playerWindow(),
                    s.windowEndsAt(), altarOpen, snapshot.altarRaidUnderWay(), s.heldSince(), s.holdEndsAt(),
                    s.won() ? null : s.nextRivalRaidAt(), s.wonAt(), Treasure.KAMADHENU.grainBonusPercent(),
                    settings.holdToWin().toMinutes(), guards,
                    defenses.stream().map(d -> DefenseView.of(d, rules)).toList());
        }

        private static String status(KamadhenuState s) {
            if (!s.risen()) {
                return "NOT_RISEN";
            }
            if (s.won()) {
                return "WON";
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
     * One rival raid on the player's camp. {@code held} is true when the player's camp held:
     * the rival lost. Losses are the player's own ({@code yourLosses}) and the rival's.
     */
    public record DefenseView(String id, Instant at, boolean held, boolean tookTreasure, int destructionPercent,
                              long lootGrain, long lootTimber, List<RaidViews.LossView> yourLosses,
                              List<RaidViews.LossView> theirLosses, boolean seen) {
        static DefenseView of(DefenseDocument d, Rules rules) {
            ResultDoc r = d.getResult();
            return new DefenseView(d.getId(), d.getAt(), !r.victory(), d.isTookTreasure(), r.destructionPercent(),
                    r.lootGrain(), r.lootTimber(), losses(r.defenderLosses(), rules), losses(r.attackerLosses(), rules),
                    d.isSeen());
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
