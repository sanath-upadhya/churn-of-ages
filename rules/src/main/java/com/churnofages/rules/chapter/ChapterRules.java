package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.chapter.TreasureState.Holder;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.RisenTreasure;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.AstraPower;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.rival.Difficulty;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * How a chapter ends, as plain rules, for any chapter: its treasure (Kamadhenu in chapter one)
 * rises when the churn meter reaches it. The
 * side that pulled more since the start gets the first raid window at the shore altar: if
 * that's the player, they raid the altar to claim it, and if their window closes unclaimed the
 * rival takes it. If the rival had the window, it takes the treasure home at once. A treasure in
 * the rival's camp is stolen by winning a raid on that camp.
 *
 * <p>While the player holds the treasure its bonus applies to their camp, and the rival raids their
 * camp for it: soon after the claim, then every so often while it is strong enough. If the
 * player still holds it when the hold timer ends, the chapter is won and they keep it for good.
 *
 * <p>Like the rest of the rules, nothing here ticks: {@link #advance} works out everything that
 * fell due up to a moment, in time order.
 */
public final class ChapterRules {

    /** Safety stop for {@link #advance}: far more steps than a real campaign can reach between visits. */
    private static final int MAX_STEPS = 200;

    private final Rules rules;
    private final RaidRules raidRules;
    private final RivalRaidPlanner planner;

    public ChapterRules(Rules rules, RaidRules raidRules) {
        this.rules = rules;
        this.raidRules = raidRules;
        this.planner = new RivalRaidPlanner(raidRules, rules.unitCatalog());
    }

    public RivalRaidPlanner planner() {
        return planner;
    }

    /**
     * Everything that fell due up to {@code now} for the chapter's treasure: it rising, the
     * player's altar window closing, the rival's raids on the player's camp, and the hold timer
     * running out.
     *
     * @param chapter          the chapter being played; its treasure and settings decide everything here
     * @param rivalCamp        the rival's camp, caught up to {@code now}
     * @param rivalSeed        the rival's seed, so its raids play out the same on every replay
     * @param playerCamp       the player's camp settled to {@code now}; the rival raids this camp
     * @param altarRaidUnderWay whether the player is raiding the altar right now: their window
     *                         stays open until that raid ends
     */
    public Advance advance(ChapterSpec chapter, TreasureState state, Churn churn, Camp rivalCamp, long rivalSeed,
                           Camp playerCamp, Instant now, boolean altarRaidUnderWay) {
        return advance(chapter, state, churn, rivalCamp, rivalSeed, playerCamp, now, altarRaidUnderWay, false);
    }

    /**
     * As {@link #advance(ChapterSpec, TreasureState, Churn, Camp, long, Camp, Instant, boolean)}, and
     * with {@code rivalMayKeep} the rival can keep the chapter's treasure too: if it holds it to the
     * end of a hold, the chapter ends with the treasure the rival's for good. Chapter five allows
     * that once the player has kept its side treasure, since the player needs to keep only one.
     */
    public Advance advance(ChapterSpec chapter, TreasureState state, Churn churn, Camp rivalCamp, long rivalSeed,
                           Camp playerCamp, Instant now, boolean altarRaidUnderWay, boolean rivalMayKeep) {
        return advance(chapter, state, churn, rivalCamp, rivalSeed, playerCamp, now, altarRaidUnderWay, rivalMayKeep, null);
    }

    /**
     * As {@link #advance(ChapterSpec, TreasureState, Churn, Camp, long, Camp, Instant, boolean, boolean)},
     * at the rival's {@code difficulty}: in the finale that decides which watchtower level sees through
     * Svarbhanu's disguise. With null difficulty Svarbhanu never comes.
     */
    public Advance advance(ChapterSpec chapter, TreasureState state, Churn churn, Camp rivalCamp, long rivalSeed,
                           Camp playerCamp, Instant now, boolean altarRaidUnderWay, boolean rivalMayKeep,
                           Difficulty difficulty) {
        Treasure treasure = chapter.treasure();
        if (chapter.endsOnEvent()) {
            return advanceEvent(treasure, state, churn, rivalCamp);
        }
        return advanceTreasure(treasure, chapter.settings(), chapter.number(), chapter.number(), true, rivalMayKeep,
                state, churn, rivalCamp, rivalSeed, playerCamp, now, altarRaidUnderWay, difficulty);
    }

    /**
     * The side treasure of a chapter that has one, such as the Kaustubha gem in chapter five, up to
     * {@code now}: it rises, waits at the altar, is claimed, held and raided for like any treasure,
     * but with no hold timer. When the chapter's own treasure rises, the side treasure locks to
     * whoever holds it at that moment, for good. A chapter with no side treasure, or one whose side
     * treasure has locked, is left alone.
     */
    public Advance advanceSide(ChapterSpec chapter, TreasureState state, Churn churn, Camp rivalCamp, long rivalSeed,
                               Camp playerCamp, Instant now, boolean altarRaidUnderWay) {
        if (chapter.sideTreasure() == null || state.won()) {
            return new Advance(state, rivalCamp, List.of(), false);
        }
        Treasure side = chapter.sideTreasure();
        Instant locksAt = churn.risen().stream().filter(r -> r.treasure() == chapter.treasure())
                .map(RisenTreasure::roseAt).findFirst().orElse(null);
        boolean locks = locksAt != null && !locksAt.isAfter(now);
        Instant until = locks ? locksAt : now;
        Advance a = advanceTreasure(side, chapter.settings(), chapter.number(), SIDE_SEEDS + chapter.number(), false, false,
                state, churn, rivalCamp, rivalSeed, playerCamp, until, altarRaidUnderWay && !locks, null);
        if (!locks || !a.state().risen()) {
            return a;
        }
        TreasureState locked = a.state().lockedAt(locksAt);
        Camp rival = a.rivalCamp();
        if (rival.holds(side) != locked.rivalHolds()) {
            rival = rules.withTreasures(rival, withOrWithout(rival.treasures(), side, locked.rivalHolds()), now);
        }
        return new Advance(locked, rival, a.raids(), true);
    }

    /** Side treasures' rival raids get seeds of their own, apart from the chapter treasure's. */
    private static final int SIDE_SEEDS = 100;

    /**
     * One treasure's story up to {@code now}: it rising, the player's altar window closing, the
     * rival's raids for it while the player holds it, and, when {@code timed}, the player's hold
     * timer running out. With {@code rivalMayKeep}, the rival holding it to the end of a hold keeps
     * it too.
     */
    private Advance advanceTreasure(Treasure treasure, ChapterSettings settings, int chapterNumber, int seedChapter,
                                    boolean timed,
                                    boolean rivalMayKeep, TreasureState state, Churn churn, Camp rivalCamp,
                                    long rivalSeed, Camp playerCamp, Instant now, boolean altarRaidUnderWay,
                                    Difficulty difficulty) {
        TreasureState s = state;
        if (!s.risen()) {
            Optional<RisenTreasure> risen = churn.risen().stream()
                    .filter(r -> r.treasure() == treasure).findFirst();
            if (risen.isEmpty()) {
                return new Advance(state, rivalCamp, List.of(), false);
            }
            s = rise(risen.get(), playerCamp.faction(), settings);
        }

        Camp rival = rivalCamp;
        Camp player = playerCamp;
        List<RivalRaid> raids = new ArrayList<>();
        for (int step = 0; step < MAX_STEPS && !s.won(); step++) {
            if (s.holder() == Holder.ALTAR) {
                if (now.isBefore(s.windowEndsAt()) || altarRaidUnderWay) {
                    break;
                }
                s = s.takenBy(Holder.RIVAL, s.windowEndsAt());
                continue;
            }
            if (s.holder() == Holder.RIVAL) {
                Instant keeps = rivalMayKeep ? s.rivalKeepsAt(settings.holdToWin()) : null;
                if (timed && settings.hasCountdown()) {
                    // The finale: the rival holding the amrita when the countdown ends wins it,
                    // once any raid the player has under way for it has played out.
                    keeps = altarRaidUnderWay ? null : s.countdownEndsAt(settings);
                }
                if (keeps != null && !keeps.isAfter(now)) {
                    s = s.lockedAt(keeps);
                }
                break;
            }
            if (s.holder() != Holder.PLAYER) {
                break;
            }
            Instant raidAt = s.nextRivalRaidAt();
            Instant holdEnds = timed ? s.holdEndsAt() : null;
            // The finale: Svarbhanu comes once, in deva dress, if he is due before the next raid.
            Instant disguiseAt = timed && difficulty != null ? s.disguiseDueAt(settings) : null;
            if (disguiseAt != null && !disguiseAt.isAfter(now) && (holdEnds == null || disguiseAt.isBefore(holdEnds))
                    && !disguiseAt.isAfter(raidAt)) {
                boolean caught = com.churnofages.rules.catalog.Watchtower.level(player)
                        >= FinaleMoves.disguiseStrength(difficulty);
                s = s.svarbhanu(caught, disguiseAt);
                continue;
            }
            if (holdEnds != null && !holdEnds.isAfter(raidAt)) {
                if (holdEnds.isAfter(now)) {
                    break;
                }
                // A claim that landed after the finale's countdown ended (its raid was under way at
                // zero) wins when it landed.
                s = s.wonAt(s.heldSince() != null && s.heldSince().isAfter(holdEnds) ? s.heldSince() : holdEnds);
                break;
            }
            if (raidAt.isAfter(now)) {
                break;
            }
            Map<UnitType, Integer> party = planner.share(rival, settings.rivalRaidShare());
            boolean first = s.rivalRaidsThisHold() == 0;
            if (!planner.raids(party, player, settings.rivalRaidMargin(), first)) {
                s = s.rivalWaits(raidAt.plus(settings.rivalRaidInterval()));
                continue;
            }
            RivalRaidPlanner.Planned planned = planner.plan(raidSeed(rivalSeed, seedChapter, s.rivalRaidsLaunched()), player, party,
                    raidRules.speedPercent(rival), settings.asuraChampion(), rival.holds(Treasure.PARIJATA),
                    rivalAstra(chapterNumber, settings, rival), rival.army().forge());
            RaidResult result = planned.result();
            rival = raidRules.applyToRaider(rival, result, now);
            player = raidRules.applyToDefender(player, result, now);
            raids.add(new RivalRaid(raidAt, planned, result.victory()));
            s = s.afterRivalRaid(raidAt, result.victory(), settings);
        }

        boolean rivalShouldHold = s.rivalHolds();
        if (rival.holds(treasure) != rivalShouldHold) {
            rival = rules.withTreasures(rival, withOrWithout(rival.treasures(), treasure, rivalShouldHold), now);
        }
        boolean changed = !s.equals(state) || rival != rivalCamp;
        return new Advance(s, rival, List.copyOf(raids), changed);
    }

    /**
     * A chapter that ends on an event: the event rises when the meter reaches it, and nobody claims
     * or holds it. It ends through {@link #endEvent}, when its goal is met.
     */
    private static Advance advanceEvent(Treasure event, TreasureState state, Churn churn, Camp rivalCamp) {
        if (state.risen()) {
            return new Advance(state, rivalCamp, List.of(), false);
        }
        Optional<RisenTreasure> risen = churn.risen().stream().filter(r -> r.treasure() == event).findFirst();
        return risen.map(r -> new Advance(TreasureState.eventRose(r.roseAt()), rivalCamp, List.of(), true))
                .orElseGet(() -> new Advance(state, rivalCamp, List.of(), false));
    }

    /**
     * The chapter's event ended at {@code at}: its goal was met, so the chapter is won. A chapter
     * that ends on a treasure, or an event that hasn't risen or has already ended, is left alone.
     */
    public TreasureState endEvent(ChapterSpec chapter, TreasureState state, Instant at) {
        return endEvent(chapter, state, at, null);
    }

    /**
     * The chapter's event ended at {@code at}, and {@code keeper} keeps what it leaves behind, as
     * the side that did more to contain the poison keeps Neelakantha's blessing. Null for nobody.
     */
    public TreasureState endEvent(ChapterSpec chapter, TreasureState state, Instant at, Holder keeper) {
        if (!chapter.endsOnEvent() || !state.risen() || state.won()) {
            return state;
        }
        return state.endedAt(at, keeper);
    }

    /**
     * The player won a raid that claims the chapter's treasure: on the shore altar while it waits there, or
     * on the rival's camp while the rival holds it. The hold timer starts again from {@code at}.
     * Anything else changes nothing.
     *
     * @param onAltar whether the raid was on the altar (else on the rival's camp)
     */
    public TreasureState claim(ChapterSpec chapter, TreasureState state, boolean onAltar, Instant at) {
        return claim(chapter, chapter.treasure(), state, onAltar, at);
    }

    /**
     * As {@link #claim(ChapterSpec, TreasureState, boolean, Instant)}, for one of the chapter's
     * treasures: its own, or its side treasure, which has no hold timer.
     */
    public TreasureState claim(ChapterSpec chapter, Treasure treasure, TreasureState state, boolean onAltar, Instant at) {
        if (chapter.endsOnEvent() || !state.risen() || state.won()) {
            return state;
        }
        boolean claims = onAltar ? state.holder() == Holder.ALTAR : state.holder() == Holder.RIVAL;
        boolean timed = treasure != chapter.sideTreasure();
        return claims ? state.claimedByPlayer(at, chapter.settings(), timed) : state;
    }

    /**
     * The finale's countdown ended with the asuras holding the amrita, and the player tries it again
     * at {@code now}: the meter goes back to where the chapter before left it (90%), the amrita has
     * not risen yet, and its countdown, Svarbhanu and Mohini start afresh. Both camps stay as they
     * are, but for the rival no longer holding the amrita.
     *
     * @throws com.churnofages.rules.RuleViolation unless this is the finale and the asuras won it
     */
    public Retry retryFinale(ChapterSpec chapter, ChapterProgress progress, Churn churn, Camp rivalCamp, Instant now) {
        Treasure amrita = chapter.treasure();
        TreasureState s = progress.state(amrita);
        if (!chapter.settings().hasCountdown() || !s.won() || !s.rivalHolds()) {
            throw new com.churnofages.rules.RuleViolation(com.churnofages.rules.RuleViolation.Reason.NO_RETRY,
                    "You can try the finale again only after the asuras win it");
        }
        List<RisenTreasure> before = churn.risen().stream().filter(r -> r.treasure() != amrita).toList();
        double from = before.stream().mapToDouble(r -> r.treasure().points()).max().orElse(0);
        Churn again = new Churn(Math.min(from, churn.progress()), churn.limit(), now, churn.sides(), before);
        return new Retry(progress.with(amrita, TreasureState.NOT_RISEN), again,
                withTreasure(rivalCamp, amrita, false, now));
    }

    /** The finale set up to be played again: see {@link #retryFinale}. */
    public record Retry(ChapterProgress progress, Churn churn, Camp rivalCamp) {
    }

    /**
     * The player calls Mohini at {@code at}: once in the finale, while the rival holds the amrita
     * and the countdown runs. The caller pays {@link FinaleMoves#MOHINI_TAPAS} tapas.
     *
     * @throws com.churnofages.rules.RuleViolation if it isn't the finale, the rival doesn't hold the
     *                                             amrita, or Mohini was already called
     */
    public TreasureState callMohini(ChapterSpec chapter, TreasureState state, Instant at) {
        if (!chapter.settings().hasCountdown() || !state.rivalHolds() || state.won()) {
            throw new com.churnofages.rules.RuleViolation(com.churnofages.rules.RuleViolation.Reason.NO_MOHINI,
                    "Mohini can be called only while the asuras hold the amrita");
        }
        if (state.finale().mohiniAt() != null) {
            throw new com.churnofages.rules.RuleViolation(com.churnofages.rules.RuleViolation.Reason.MOHINI_USED,
                    "Mohini has already been called in this finale");
        }
        return state.mohiniCalled(at);
    }

    /**
     * The rival's camp as the player meets it in a raid while Mohini's spell holds: half of each kind
     * of its troops, rounded down, sit spellbound and take no part. Durjaya sits out too (the caller
     * leaves him out of the raid).
     */
    public Camp spellbound(Camp rivalCamp) {
        Map<UnitType, Integer> awake = new EnumMap<>(UnitType.class);
        rivalCamp.army().units().forEach((type, n) -> awake.put(type, n - n / 2));
        Army a = rivalCamp.army();
        return rivalCamp.withArmy(new Army(awake, a.queue(), a.nextBatchNumber(), a.forge()));
    }

    /**
     * Where the snare stakes stand round the shore dais, in tiles from the dais's top corner. The
     * first is to the west, the second to the north-east, the third to the south, so raiders from
     * any edge meet one first.
     */
    static final int[][] SNARE_SPOTS = {{-3, 1}, {4, -2}, {1, 5}};

    /**
     * The map of a treasure raid, guarded by a share of the rival's army. In chapter one the
     * treasure waits on the warded shore altar in the middle. In a chapter with snares it stands
     * on the shore dais, held by snare stakes round it. It holds no grain or timber, so the raid
     * brings no loot.
     */
    public Camp altarCamp(ChapterSpec chapter, Camp rivalCamp, Instant now) {
        return altarCamp(chapter, chapter.treasure(), rivalCamp, now);
    }

    /**
     * Where the seal stones stand round the gem's altar, in tiles from the altar's top corner:
     * west, north-east and south, like the horse's snares.
     */
    static final int[][] SEAL_SPOTS = {{-3, 0}, {3, -2}, {1, 4}};

    /** How many seal stones bind the Kaustubha gem. */
    public static final int SEAL_STONES = 3;

    /**
     * Where the asura fire braziers stand round the Kalpavriksha's altar, in tiles from the altar's
     * top corner: north-west, north-east, south-east and south-west.
     */
    static final int[][] BRAZIER_SPOTS = {{-4, -1}, {5, -1}, {4, 4}, {-3, 4}};

    /**
     * As {@link #altarCamp(ChapterSpec, Camp, Instant)}, for one of the chapter's treasures. The
     * side treasure (the Kaustubha gem in chapter five) floats on its own altar, bound by
     * {@link #SEAL_STONES} seal stones round it: break them all to claim it. The Parijata tree grows
     * from its altar inside an asura thorn hedge, a lighter stockade with one gate.
     */
    public Camp altarCamp(ChapterSpec chapter, Treasure treasure, Camp rivalCamp, Instant now) {
        return altarCamp(chapter, treasure, null, rivalCamp, now);
    }

    /**
     * As {@link #altarCamp(ChapterSpec, Treasure, Camp, Instant)}, with the campaign's progress, so
     * the guards are as many as {@link #guardShare} says.
     */
    public Camp altarCamp(ChapterSpec chapter, Treasure treasure, ChapterProgress progress, Camp rivalCamp, Instant now) {
        boolean gem = treasure != null && treasure == chapter.sideTreasure();
        boolean tree = treasure == Treasure.PARIJATA;
        boolean kalpa = treasure == Treasure.KALPAVRIKSHA;
        boolean amrita = treasure == Treasure.AMRITA;
        int snares = gem || tree || kalpa || amrita ? 0 : chapter.settings().snares();
        BuildingType middle = gem ? BuildingType.GEM_ALTAR : tree ? BuildingType.TREE_ALTAR
                : kalpa ? BuildingType.KALPA_ALTAR : amrita ? BuildingType.AMRITA_ALTAR
                : snares > 0 ? BuildingType.DAIS : BuildingType.ALTAR;
        int width = rules.catalog().spec(middle).width();
        int height = rules.catalog().spec(middle).height();
        int x = (rivalCamp.mapWidth() - width) / 2;
        int y = (rivalCamp.mapHeight() - height) / 2;
        List<Building> buildings = new ArrayList<>();
        buildings.add(new Building(gem ? "gem-altar" : tree ? "tree-altar" : kalpa ? "kalpa-altar"
                : amrita ? "amrita-altar" : snares > 0 ? "dais" : "altar", middle, x, y, 1, null));
        if (kalpa) {
            for (int i = 0; i < BRAZIER_SPOTS.length; i++) {
                int[] spot = BRAZIER_SPOTS[i];
                buildings.add(new Building("brazier-" + (i + 1), BuildingType.FIRE_BRAZIER, x + spot[0], y + spot[1], 1, null));
            }
        }
        for (int i = 0; i < snares; i++) {
            int[] spot = SNARE_SPOTS[i % SNARE_SPOTS.length];
            buildings.add(new Building("snare-" + (i + 1), BuildingType.SNARE, x + spot[0], y + spot[1], 1, null));
        }
        if (gem) {
            for (int i = 0; i < SEAL_STONES; i++) {
                int[] spot = SEAL_SPOTS[i];
                buildings.add(new Building("seal-" + (i + 1), BuildingType.SEAL_STONE, x + spot[0], y + spot[1], 1, null));
            }
        }
        if (tree) {
            buildings.addAll(ring(x, y, width, height, BuildingType.THORN_HEDGE, BuildingType.THORN_GATE, "thorn-"));
        } else if (chapter.settings().stockade() && snares == 0 && !gem && !kalpa) {
            buildings.addAll(stockade(x, y, width, height));
        }
        Map<Resource, ResourceStock> resources = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            resources.put(r, new ResourceStock(0, 0, now));
        }
        return new Camp(rivalCamp.faction(), rivalCamp.mapWidth(), rivalCamp.mapHeight(), 0, 1, List.copyOf(buildings),
                resources, new Army(guards(chapter, treasure, progress, rivalCamp), List.of(), 1,
                        rivalCamp.army().forge().levels()));
    }

    /** Tiles of clear ground between the altar and its stockade. */
    static final int STOCKADE_GAP = 1;

    /**
     * The stockade round the altar at ({@code x}, {@code y}): a closed ring of stakes
     * {@link #STOCKADE_GAP} tile out from it, with its gate in the middle of the south side.
     */
    static List<Building> stockade(int x, int y, int width, int height) {
        return ring(x, y, width, height, BuildingType.STOCKADE, BuildingType.STOCKADE_GATE, "stake-");
    }

    /**
     * A closed ring of {@code piece} round the altar, {@link #STOCKADE_GAP} tile out from it, with
     * one {@code gate} in the middle of the south side: Airavata's stockade, or the tree's thorn hedge.
     */
    static List<Building> ring(int x, int y, int width, int height, BuildingType piece, BuildingType gateType,
                               String prefix) {
        int x0 = x - STOCKADE_GAP - 1;
        int y0 = y - STOCKADE_GAP - 1;
        int x1 = x + width + STOCKADE_GAP;
        int y1 = y + height + STOCKADE_GAP;
        int gateX = (x0 + x1 + 1) / 2;
        List<Building> stakes = new ArrayList<>();
        int n = 1;
        for (int tx = x0; tx <= x1; tx++) {
            for (int ty = y0; ty <= y1; ty++) {
                boolean border = tx == x0 || tx == x1 || ty == y0 || ty == y1;
                if (!border) {
                    continue;
                }
                boolean gate = ty == y1 && tx == gateX;
                stakes.add(gate
                        ? new Building("gate", gateType, tx, ty, 1, null)
                        : new Building(prefix + n++, piece, tx, ty, 1, null));
            }
        }
        return stakes;
    }

    /** The share of the rival's troops that guard the altar. */
    public Map<UnitType, Integer> guards(ChapterSpec chapter, Camp rivalCamp) {
        return planner.share(rivalCamp, chapter.settings().guardShare());
    }

    /**
     * The share of its army the rival guards a treasure's altar with once it has its heart set on
     * it: in chapter five, the Parijata tree when the player kept the gem. A placeholder to tune.
     */
    public static final double FOCUS_GUARD_SHARE = 0.7;

    /**
     * The share of the rival's army that guards {@code treasure}'s altar. The rival goes for the
     * treasure the player doesn't hold: once the player has kept the chapter's side treasure, it
     * guards the chapter's own treasure with {@link #FOCUS_GUARD_SHARE}. Otherwise the chapter's share.
     */
    public double guardShare(ChapterSpec chapter, Treasure treasure, ChapterProgress progress) {
        Treasure side = chapter.sideTreasure();
        if (side != null && progress != null && treasure == chapter.treasure()) {
            TreasureState kept = progress.state(side);
            if (kept.won() && kept.playerHolds()) {
                return Math.max(chapter.settings().guardShare(), FOCUS_GUARD_SHARE);
            }
        }
        return chapter.settings().guardShare();
    }

    /** The rival's troops that guard {@code treasure}'s altar, as {@link #guardShare} says. */
    public Map<UnitType, Integer> guards(ChapterSpec chapter, Treasure treasure, ChapterProgress progress, Camp rivalCamp) {
        return planner.share(rivalCamp, guardShare(chapter, treasure, progress));
    }

    /** Most gusts Durjaya fires in one raid, the free one included. */
    public static final int RIVAL_MAX_BLASTS = 2;

    /**
     * What Durjaya may fire in the rival's raids: from chapter five, a second gust when the rival
     * has the tapas for it, faster and cheaper while it holds the Kaustubha gem. One gust before.
     */
    AstraPower rivalAstra(int chapterNumber, ChapterSettings settings, Camp rival) {
        if (chapterNumber < AstraPower.FROM_CHAPTER || !settings.asuraChampion()) {
            return AstraPower.ONE;
        }
        AstraPower p = raidRules.astraPower(rival);
        return new AstraPower(Math.min(RIVAL_MAX_BLASTS, p.blasts()), p.rechargeTicks(), p.tapasPerExtra(), p.gem());
    }

    /**
     * A camp holding this treasure or not, as the chapter says it should, with its bonus
     * rate to match. {@code camp} should be settled to {@code now}.
     */
    public Camp withTreasure(Camp camp, Treasure treasure, boolean holds, Instant now) {
        if (camp.holds(treasure) == holds) {
            return camp;
        }
        return rules.withTreasures(camp, withOrWithout(camp.treasures(), treasure, holds), now);
    }

    /**
     * The rival's raids on the player's camp for grain and timber that fell due by {@code now},
     * in chapters that have them. Every {@link ChapterSettings#lootRaidInterval()} the rival weighs
     * a raid, and goes only when its raiding party beats the player's army by its margin. While the
     * player holds the chapter's treasure the rival raids for that instead, so it skips these.
     *
     * @param playerCamp the player's camp settled to {@code now}, after any treasure raids
     */
    public LootRaids lootRaids(ChapterSpec chapter, ChapterProgress progress, Camp rivalCamp, long rivalSeed,
                               Camp playerCamp, Instant now) {
        Duration every = chapter.settings().lootRaidInterval();
        if (every == null) {
            return new LootRaids(progress, rivalCamp, playerCamp, List.of());
        }
        if (progress.nextLootRaidAt() == null) {
            return new LootRaids(progress.withLootRaids(now.plus(every), progress.lootRaidsLaunched()), rivalCamp,
                    playerCamp, List.of());
        }
        ChapterSettings settings = chapter.settings();
        TreasureState treasure = progress.state(chapter.active(progress));
        Instant next = progress.nextLootRaidAt();
        int launched = progress.lootRaidsLaunched();
        Camp rival = rivalCamp;
        Camp player = playerCamp;
        List<RivalRaid> raids = new ArrayList<>();
        for (int step = 0; step < MAX_STEPS && !next.isAfter(now); step++) {
            Instant at = next;
            next = at.plus(every);
            if (treasure.playerHolds() || treasure.won() || (settings.hasCountdown() && treasure.risen() && !at.isBefore(treasure.roseAt()))) {
                continue;
            }
            Map<UnitType, Integer> party = planner.share(rival, settings.rivalRaidShare());
            if (!planner.raids(party, player, settings.rivalRaidMargin(), false)) {
                continue;
            }
            RivalRaidPlanner.Planned planned = planner.plan(lootSeed(rivalSeed, chapter.number(), launched), player, party,
                    raidRules.speedPercent(rival), chapter.settings().asuraChampion(), rival.holds(Treasure.PARIJATA),
                    rivalAstra(chapter.number(), chapter.settings(), rival), rival.army().forge());
            rival = raidRules.applyToRaider(rival, planned.result(), now);
            player = raidRules.applyToDefender(player, planned.result(), now);
            raids.add(new RivalRaid(at, planned, false));
            launched++;
        }
        return new LootRaids(progress.withLootRaids(next, launched), rival, player, List.copyOf(raids));
    }

    /**
     * What the player's watchtower sees: the rival's next raid on their camp, if it lands within
     * the tower's reach of {@code now} and the rival's raiding party is strong enough to go as
     * things stand. Null without a finished tower, or when no raid is coming that soon. The
     * rival's strength can still change before the raid, so this is a warning, not a promise.
     *
     * @param playerCamp the player's camp settled to {@code now}
     * @param rivalCamp  the rival's camp settled to {@code now}
     */
    public RaidWarning raidWarning(ChapterSpec chapter, ChapterProgress progress, Camp rivalCamp, Camp playerCamp,
                                   Instant now) {
        Duration reach = WATCHTOWER.warning(playerCamp);
        if (reach.isZero()) {
            return null;
        }
        ChapterSettings settings = chapter.settings();
        TreasureState treasure = progress.state(chapter.active(progress));
        Instant at = null;
        RaidWarning.Kind kind = null;
        boolean first = false;
        if (treasure.playerHolds() && !treasure.won() && treasure.nextRivalRaidAt() != null) {
            Instant holdEnds = treasure.holdEndsAt();
            if (holdEnds == null || holdEnds.isAfter(treasure.nextRivalRaidAt())) {
                at = treasure.nextRivalRaidAt();
                kind = RaidWarning.Kind.TREASURE;
                first = treasure.rivalRaidsThisHold() == 0;
            }
        } else if (settings.lootRaidInterval() != null && !treasure.won() && progress.nextLootRaidAt() != null
                && !(settings.hasCountdown() && treasure.risen())) {
            at = progress.nextLootRaidAt();
            kind = RaidWarning.Kind.LOOT;
        }
        if (at == null || at.isBefore(now) || at.isAfter(now.plus(reach))) {
            return null;
        }
        Map<UnitType, Integer> party = planner.share(rivalCamp, settings.rivalRaidShare());
        if (!planner.raids(party, playerCamp, settings.rivalRaidMargin(), first)) {
            return null;
        }
        int troops = party.values().stream().mapToInt(Integer::intValue).sum();
        return new RaidWarning(at, kind, troops, kind == RaidWarning.Kind.TREASURE ? chapter.active(progress) : null,
                rivalCamp.army().forge());
    }

    /** How far ahead watchtowers see. */
    static final com.churnofages.rules.catalog.Watchtower WATCHTOWER = com.churnofages.rules.catalog.Watchtower.standard();

    /** Loot raids get their own seeds, apart from the treasure raids'. */
    static long lootSeed(long rivalSeed, int chapter, int raidNumber) {
        return rivalSeed ^ (0xD1B54A32D192ED03L * (raidNumber + 1L)) ^ (0xC2B2AE3D27D4EB4FL * chapter);
    }

    /**
     * What {@link #lootRaids} worked out: the progress with the next loot raid's time, the camps
     * after the raids, and the raids, oldest first.
     */
    public record LootRaids(ChapterProgress progress, Camp rivalCamp, Camp playerCamp, List<RivalRaid> raids) {
    }

    /**
     * The meter as a chapter needs it: running up to the chapter's treasure. It never lowers the
     * limit, so a meter that is already past it is left alone.
     */
    public Churn churnFor(ChapterSpec chapter, Churn churn) {
        double limit = chapter.treasure().points();
        return churn.limit() >= limit ? churn : churn.withLimit(limit);
    }

    /**
     * The rival's part in containing the poison, at {@code now}: it makes the offerings it owes,
     * paying for as many as its stores allow, and cleanses one poisoned tile under one of its
     * fields or timber yards if it can afford to.
     */
    public RivalContainment rivalContains(PoisonRules poisonRules, Poison poison, Camp rivalCamp, double match,
                                          Instant now) {
        PoisonSettings s = poisonRules.settings();
        PoisonRules.Owed owed = poisonRules.rivalOwes(poison, match, now);
        Camp rival = rivalCamp;
        Poison p = poison;
        int made = 0;
        for (int i = 0; i < owed.total(); i++) {
            if (rules.canAfford(rival, s.offering())) {
                rival = rules.pay(rival, s.offering(), now);
            } else if (i >= owed.paced()) {
                break;
            }
            made++;
        }
        if (made > 0) {
            p = poisonRules.offer(p, false, made, now).withEvents(List.of(PoisonEvent.rivalOffered(now, made)));
        }
        if (!p.contained() && rules.canAfford(rival, s.cleansing())) {
            Optional<com.churnofages.rules.model.Tile> under = tileUnderProducer(rival, p.rivalTiles());
            if (under.isPresent()) {
                rival = rules.pay(rival, s.cleansing(), now);
                p = poisonRules.cleanse(p, false, under.get()).withEvents(List.of(PoisonEvent.rivalCleansed(now)));
            }
        }
        return new RivalContainment(p, rival, made);
    }

    /**
     * The poison with a note for each of the player's fields and timber yards that a spread reached:
     * one that stood clear before the spread and has a poisoned tile after it.
     *
     * @param before the player's poisoned tiles before these spreads
     */
    public Poison noteReached(Poison poison, java.util.Collection<com.churnofages.rules.model.Tile> before,
                              List<PoisonRules.Step> steps, Camp player) {
        List<PoisonEvent> events = new java.util.ArrayList<>();
        java.util.Set<com.churnofages.rules.model.Tile> was = java.util.Set.copyOf(before);
        for (PoisonRules.Step step : steps) {
            for (Building b : player.buildings()) {
                if (b.type() != BuildingType.FIELDS && b.type() != BuildingType.TIMBER_YARD) {
                    continue;
                }
                if (!under(b, was) && under(b, step.playerTiles())) {
                    events.add(PoisonEvent.reached(step.at(), b.type()));
                }
            }
            was = step.playerTiles();
        }
        return poison.withEvents(events);
    }

    private boolean under(Building b, java.util.Set<com.churnofages.rules.model.Tile> tiles) {
        var spec = rules.catalog().spec(b.type());
        for (com.churnofages.rules.model.Tile t : tiles) {
            if (t.x() >= b.x() && t.x() < b.x() + spec.width() && t.y() >= b.y() && t.y() < b.y() + spec.height()) {
                return true;
            }
        }
        return false;
    }

    /** A poisoned tile under one of the camp's fields or timber yards, if any, oldest building first. */
    private Optional<com.churnofages.rules.model.Tile> tileUnderProducer(Camp camp, List<com.churnofages.rules.model.Tile> tiles) {
        for (Building b : camp.buildings()) {
            if (b.type() != BuildingType.FIELDS && b.type() != BuildingType.TIMBER_YARD) {
                continue;
            }
            var spec = rules.catalog().spec(b.type());
            for (com.churnofages.rules.model.Tile t : tiles) {
                if (t.x() >= b.x() && t.x() < b.x() + spec.width() && t.y() >= b.y() && t.y() < b.y() + spec.height()) {
                    return Optional.of(t);
                }
            }
        }
        return Optional.empty();
    }

    /** What {@link #rivalContains} worked out: the poison and the rival's camp after, and the offerings made. */
    public record RivalContainment(Poison poison, Camp rivalCamp, int offerings) {
    }

    /**
     * The camp settled to {@code now} with {@code cost} paid from its stores.
     *
     * @throws com.churnofages.rules.RuleViolation if it can't afford it
     */
    public Camp pay(Camp camp, com.churnofages.rules.model.Cost cost, Instant now) {
        return rules.pay(camp, cost, now);
    }

    /** The camp with these tiles poisoned from {@code at}, its production rates to match. */
    public Camp withPoison(Camp camp, java.util.Set<com.churnofages.rules.model.Tile> tiles, Instant at) {
        return rules.withPoison(camp, tiles, at);
    }

    /** A camp with at least the chapter's builders: a second one joins in chapter two. */
    public Camp campFor(ChapterSpec chapter, Camp camp) {
        return camp.builders() >= chapter.builders() ? camp : camp.withBuilders(chapter.builders());
    }

    private static TreasureState rise(RisenTreasure risen, Faction playerFaction, ChapterSettings settings) {
        Instant at = risen.roseAt();
        // A tie goes to the player.
        boolean playerWindow = risen.firstRaid() == null || risen.firstRaid() == playerFaction;
        if (playerWindow) {
            return new TreasureState(at, Holder.ALTAR, true, at.plus(settings.altarWindow()), null, null, null,
                    0, 0, null);
        }
        return new TreasureState(at, Holder.RIVAL, false, null, at, null, null, 0, 0, null);
    }

    private static Set<Treasure> withOrWithout(Set<Treasure> treasures, Treasure treasure, boolean with) {
        Set<Treasure> next = treasures.isEmpty() ? EnumSet.noneOf(Treasure.class) : EnumSet.copyOf(treasures);
        if (with) {
            next.add(treasure);
        } else {
            next.remove(treasure);
        }
        return next;
    }

    /**
     * Each rival raid gets its own seed from the rival's, so its battle replays the same. Chapter
     * one's seeds are the ones it always had; later chapters mix in their number so their raids differ.
     */
    static long raidSeed(long rivalSeed, int chapter, int raidNumber) {
        long seed = rivalSeed ^ (0x9E3779B97F4A7C15L * (raidNumber + 1L));
        return chapter <= 1 ? seed : seed ^ (0xC2B2AE3D27D4EB4FL * chapter);
    }

    /**
     * What {@link #advance} worked out.
     *
     * @param rivalCamp the rival's camp after its raids, holding the treasure or not as {@code state} says
     * @param raids     the rival's raids on the player's camp, oldest first. Their losses and loot are
     *                  already in {@code rivalCamp}; the player's camp still needs them
     * @param changed   whether anything needs saving
     */
    public record Advance(TreasureState state, Camp rivalCamp, List<RivalRaid> raids, boolean changed) {
    }

    /** One rival raid on the player's camp, and whether it took the treasure. */
    public record RivalRaid(Instant at, RivalRaidPlanner.Planned planned, boolean tookTreasure) {
    }
}
