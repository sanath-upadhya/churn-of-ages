package com.churnofages.server.chapter;

import com.churnofages.rules.RuleViolation;
import com.churnofages.rules.chapter.Poison;
import com.churnofages.rules.chapter.PoisonRules;
import com.churnofages.rules.model.Tile;
import java.util.Set;

import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.chapter.ChapterRules;
import com.churnofages.rules.chapter.ChapterRules.Advance;
import com.churnofages.rules.chapter.ChapterRules.LootRaids;
import com.churnofages.rules.chapter.ChapterRules.RivalRaid;
import com.churnofages.rules.chapter.ChapterSpec;
import com.churnofages.rules.chapter.RaidWarning;
import com.churnofages.rules.chapter.Chapters;
import com.churnofages.rules.chapter.TreasureState;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidViolation;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.churn.ChurnService.Outcome;
import com.churnofages.server.logging.FollowUp;
import com.churnofages.server.logging.LogEvent;
import com.churnofages.server.raid.DefenseService;
import com.churnofages.server.raid.RaidDocument;
import com.churnofages.server.raid.RaidDocument.Target;
import com.churnofages.server.raid.RaidRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * The current chapter's ending: its treasure rising at the shore altar, being claimed, raided for
 * and held. Every read works out what fell due since the last one through {@link ChapterRules},
 * saves the campaign under its version check, then stores the rival's raids on the player's camp
 * and applies them to it. The player's camp holds each treasure (and gets its bonus) exactly while
 * the campaign says the player has it.
 */
@Service
public class ChapterService {

    private static final Logger log = LoggerFactory.getLogger(ChapterService.class);

    private final ChurnService churnService;
    private final CampService campService;
    private final ChapterRules rules;
    private final Chapters chapters;
    private final RaidRules raidRules;
    private final RaidRepository raids;
    private final DefenseService defenses;
    private final PoisonRules poisonRules;

    public ChapterService(ChurnService churnService, CampService campService, ChapterRules rules, Chapters chapters,
                          RaidRules raidRules, RaidRepository raids, DefenseService defenses, PoisonRules poisonRules) {
        this.churnService = churnService;
        this.campService = campService;
        this.rules = rules;
        this.chapters = chapters;
        this.raidRules = raidRules;
        this.raids = raids;
        this.defenses = defenses;
        this.poisonRules = poisonRules;
    }

    public ChapterRules rules() {
        return rules;
    }

    /** Where the current chapter's treasure stands now, after everything that fell due since the last visit. */
    public ChapterSnapshot state(String playerId) {
        Camp player = campService.state(playerId).result().camp();
        Optional<RaidDocument> activeRaid = raids.findByActiveFor(playerId);
        boolean altarRaid = activeRaid.map(d -> d.getTarget() == Target.ALTAR).orElse(false);
        Worked worked = churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            ChapterSpec chapter = chapters.chapter(progress.chapter());
            Churn churn = rules.churnFor(chapter, campaign.churn());
            Camp rivalCamp = rules.campFor(chapter, campaign.rival().camp());
            // A side treasure, such as chapter five's gem, first: it locks when the chapter's own rises.
            boolean sideActive = chapter.active(progress) != chapter.treasure();
            Advance side = rules.advanceSide(chapter, chapter.side().map(progress::state).orElse(TreasureState.NOT_RISEN),
                    churn, rivalCamp, campaign.rival().seed(), player, now, altarRaid && sideActive);
            ChapterProgress afterSide = chapter.side().map(t -> progress.with(t, side.state())).orElse(progress);
            Camp playerForMain = player;
            for (RivalRaid raid : side.raids()) {
                playerForMain = raidRules.applyToDefender(playerForMain, raid.planned().result(), now);
            }
            // The player needs to keep only one of a chapter's two treasures, so once they keep the
            // side treasure the rival may keep the chapter's own.
            boolean rivalMayKeep = chapter.side().map(afterSide::state)
                    .map(t -> t.won() && t.playerHolds()).orElse(false);
            // In the finale, a raid on the rival's camp while it holds the amrita also plays out
            // before the countdown can end.
            boolean treasureRaid = altarRaid || (chapter.settings().hasCountdown() && activeRaid.isPresent()
                    && afterSide.state(chapter.treasure()).rivalHolds());
            Advance a = rules.advance(chapter, afterSide.state(chapter.treasure()), churn, side.rivalCamp(),
                    campaign.rival().seed(), playerForMain, now, treasureRaid && !sideActive, rivalMayKeep,
                    campaign.rival().difficulty());
            ChapterProgress next = afterSide.with(chapter.treasure(), a.state());
            Camp rivalAfter = a.rivalCamp();
            ChapterSpec current = chapter;
            Optional<ChapterSpec> following = a.state().won() ? chapters.next(chapter) : Optional.empty();
            if (following.isPresent()) {
                // Held to the end: the next chapter starts at once, with the meter running on to its treasure.
                current = following.get();
                next = next.inChapter(current.number());
                churn = rules.churnFor(current, churn);
                rivalAfter = rules.campFor(current, rivalAfter);
            }
            // The poison, in a chapter that ends on it: it rises with the event and spreads from then on.
            List<PoisonRules.Step> spreads = List.of();
            Poison poison = next.poison();
            TreasureState event = next.state(current.treasure());
            if (current.endsOnEvent() && event.risen() && !event.won()) {
                Poison before = poison != null ? poison : poisonRules.rise(event.roseAt(), player, rivalAfter);
                PoisonRules.Spread spread = poisonRules.spread(before, player, rivalAfter, campaign.rival().seed(), now);
                rivalAfter = rules.withPoison(rivalAfter, Set.copyOf(before.rivalTiles()), before.roseAt());
                for (PoisonRules.Step step : spread.steps()) {
                    rivalAfter = rules.withPoison(rivalAfter, step.rivalTiles(), step.at());
                }
                spreads = poison == null ? withRising(before, spread.steps()) : spread.steps();
                // Note each of the player's fields and timber yards the poison has just reached.
                Poison spreadPoison = rules.noteReached(spread.poison(),
                        poison == null ? List.of() : before.playerTiles(), spreads, player);
                // The rival makes the offerings it owes, and cleanses under its fields.
                ChapterRules.RivalContainment rc = rules.rivalContains(poisonRules, spreadPoison, rivalAfter,
                        poisonRules.settings().match(campaign.rival().difficulty()), now);
                rivalAfter = rc.rivalCamp();
                rivalAfter = rules.withPoison(rivalAfter, Set.copyOf(rc.poison().rivalTiles()), now);
                poison = rc.poison();
                next = next.withPoison(poison);
                if (poison.contained()) {
                    // Contained: the chapter is won, and the side that offered more keeps the blessing.
                    TreasureState.Holder keeper = poison.playerOffered() >= poison.rivalOffered()
                            ? TreasureState.Holder.PLAYER : TreasureState.Holder.RIVAL;
                    next = next.with(current.treasure(), rules.endEvent(current, event, poison.containedAt(), keeper));
                    rivalAfter = rules.withPoison(rivalAfter, Set.of(), poison.containedAt());
                    rivalAfter = rules.withTreasure(rivalAfter, current.treasure(), keeper == TreasureState.Holder.RIVAL, now);
                }
            }
            // Then the rival's raids for loot, against the player's camp as the treasure raids left it.
            Camp playerAfter = playerForMain;
            for (RivalRaid raid : a.raids()) {
                playerAfter = raidRules.applyToDefender(playerAfter, raid.planned().result(), now);
            }
            LootRaids loot = rules.lootRaids(current, next, rivalAfter, campaign.rival().seed(), playerAfter, now);
            next = loot.progress();
            rivalAfter = loot.rivalCamp();
            List<RivalRaid> raids = new ArrayList<>(side.raids());
            raids.addAll(a.raids());
            raids.addAll(loot.raids());
            boolean changed = side.changed() || a.changed() || !next.equals(progress) || churn != campaign.churn()
                    || rivalAfter != campaign.rival().camp();
            // What the player's watchtower sees coming, against the camps as the raids left them.
            RaidWarning warning = rules.raidWarning(current, next, rivalAfter, loot.playerCamp(), now);
            return new Outcome<>(churn, campaign.rival().withCamp(rivalAfter), next, changed,
                    new Worked(current, next, a, List.copyOf(raids), rivalAfter, now, spreads, warning,
                            campaign.rival().difficulty(), progress.chapter()));
        });
        Advance a = worked.advance();
        ChapterSpec chapter = worked.chapter();
        List<RivalRaid> raids = worked.raids();
        FollowUp.run(log, LogEvent.RIVAL_RAID_APPLY_FAILED, "player_camp", Map.of("raids", raids.size()),
                () -> applyToPlayer(playerId, player, worked));
        if (worked.fromChapter() != chapter.number()) {
            LogEvent.CHAPTER_ADVANCED.on(log).addKeyValue("chapter", chapter.number()).log("A player reached a new chapter");
        }
        if (!raids.isEmpty()) {
            LogEvent.RIVAL_RAIDS_PLAYED.on(log).addKeyValue("raids", raids.size()).log("The rival raided a player's camp");
        }
        return new ChapterSnapshot(chapter, worked.progress().state(chapter.active(worked.progress())), worked.now(),
                rules.guards(chapter, chapter.active(worked.progress()), worked.progress(), worked.rivalCamp()), altarRaid,
                worked.progress(), chapters,
                poisonRules.settings(), worked.warning(), worked.difficulty(),
                com.churnofages.rules.catalog.Watchtower.level(player));
    }

    /** Brings the player's camp in line with the campaign just saved: the rival's raids, the poison and the treasures. */
    private void applyToPlayer(String playerId, Camp player, Worked worked) {
        ChapterSpec chapter = worked.chapter();
        List<RivalRaid> raids = worked.raids();
        if (!raids.isEmpty()) {
            defenses.record(playerId, raids);
        }
        Poison poison = worked.progress().poison();
        Set<Tile> playerPoison = poison == null ? Set.of() : Set.copyOf(poison.playerTiles());
        if (!worked.spreads().isEmpty() || !player.poisoned().equals(playerPoison)) {
            // Each spread counts from its own moment, so fields on the poison made half from then on.
            campService.changeBeforeSettling(playerId, (camp, now) -> {
                Camp after = camp;
                for (PoisonRules.Step step : worked.spreads()) {
                    after = rules.withPoison(after, step.playerTiles(), step.at());
                }
                return rules.withPoison(after, playerPoison, now);
            });
        }
        if (!raids.isEmpty() || !holdsAsCampaignSays(player, worked.progress())
                || player.builders() < chapter.builders()) {
            campService.change(playerId, (camp, now) -> {
                Camp after = camp;
                for (RivalRaid raid : raids) {
                    after = raidRules.applyToDefender(after, raid.planned().result(), now);
                }
                return rules.campFor(chapter, withTreasuresHeld(after, worked.progress(), now));
            });
        }
    }

    /**
     * The player won a raid at {@code at}: on the shore altar, or on the rival's camp. If that
     * claims the current chapter's treasure, the rival loses it and the player's camp gets it,
     * with its bonus.
     *
     * @return whether the raid claimed the treasure
     */
    public boolean raidWon(String playerId, boolean onAltar, Instant at) {
        // Bring the chapter up to date first: the treasure may have risen since anyone last looked.
        ChapterSpec chapter = state(playerId).chapter();
        Treasure claimed = churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            // The side treasure while it is still being fought over, then the chapter's own.
            Treasure treasure = chapter.active(progress);
            TreasureState before = progress.state(treasure);
            TreasureState after = rules.claim(chapter, treasure, before, onAltar, at);
            boolean changed = after != before;
            Camp rivalCamp = changed ? rules.withTreasure(campaign.rival().camp(), treasure, false, now)
                    : campaign.rival().camp();
            return new Outcome<>(campaign.rival().withCamp(rivalCamp), progress.with(treasure, after), changed,
                    changed ? treasure : null);
        });
        if (claimed != null) {
            campService.change(playerId, (camp, now) -> rules.withTreasure(camp, claimed, true, now));
            LogEvent.TREASURE_CLAIMED.on(log).addKeyValue("treasure", claimed).log("A player claimed a treasure");
        }
        return claimed != null;
    }

    /**
     * The player makes {@code count} offerings to contain the poison, paid from their camp's grain
     * and tapas. If that brings the two sides to the goal, the poison is contained and the chapter won.
     *
     * @throws RuleViolation if there's no poison to contain, the count is out of range, or the camp
     *                       can't afford it
     */
    public ChapterSnapshot offer(String playerId, int count) {
        ChapterSnapshot before = state(playerId);
        Poison poison = before.progress().poison();
        if (!before.chapter().endsOnEvent() || poison == null || poison.contained()) {
            throw new RuleViolation(RuleViolation.Reason.NO_POISON, "There's no poison to contain right now");
        }
        int most = poisonRules.settings().maxOffering();
        if (count < 1 || count > most) {
            throw new RuleViolation(RuleViolation.Reason.BAD_COUNT, "Make 1 to " + most + " offerings at a time");
        }
        campService.change(playerId, (camp, now) -> rules.pay(camp, poisonRules.settings().offering().times(count), now));
        afterPaying("offering", () -> churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            Poison p = progress.poison();
            if (p == null || p.contained()) {
                return new Outcome<>(campaign.rival(), progress, false, false);
            }
            return new Outcome<>(campaign.rival(), progress.withPoison(poisonRules.offer(p, true, count, now)), true, true);
        }));
        return state(playerId);
    }

    /**
     * The player calls Mohini in the finale, while the asuras hold the amrita: paid from their tapas,
     * once. For the next 10 minutes, raids on the rival's camp meet half its troops and no Durjaya.
     *
     * @throws RuleViolation if it isn't the finale, the asuras don't hold the amrita, Mohini was
     *                       already called, or the camp lacks the tapas
     */
    public ChapterSnapshot callMohini(String playerId) {
        ChapterSnapshot before = state(playerId);
        ChapterSpec chapter = before.chapter();
        rules.callMohini(chapter, before.progress().state(chapter.treasure()), before.serverTime());
        campService.change(playerId, (camp, now) -> rules.pay(camp,
                new com.churnofages.rules.model.Cost(0, 0, com.churnofages.rules.chapter.FinaleMoves.MOHINI_TAPAS), now));
        afterPaying("mohini", () -> churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            TreasureState s = progress.state(chapter.treasure());
            if (s.finale().mohiniAt() != null || !s.rivalHolds() || s.won()) {
                return new Outcome<>(campaign.rival(), progress, false, false);
            }
            return new Outcome<>(campaign.rival(), progress.with(chapter.treasure(), rules.callMohini(chapter, s, now)),
                    true, true);
        }));
        return state(playerId);
    }

    /**
     * The asuras won the finale and the player tries it again: the meter goes back to 90% and the
     * countdown, Svarbhanu and Mohini start afresh, with both camps as they are.
     *
     * @throws RuleViolation unless the asuras won the finale
     * @throws RaidViolation while one of the player's raids is under way
     */
    public ChapterSnapshot retryFinale(String playerId) {
        noRaidUnderWay(playerId);
        state(playerId);
        churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterSpec chapter = chapters.chapter(campaign.chapter().chapter());
            ChapterRules.Retry retry = rules.retryFinale(chapter, campaign.chapter(), campaign.churn(),
                    campaign.rival().camp(), now);
            return new Outcome<>(retry.churn(), campaign.rival().withCamp(retry.rivalCamp()), retry.progress(), true,
                    true);
        });
        return state(playerId);
    }

    /**
     * Once the finale is over, won or lost, the player starts a new campaign against a rival on
     * {@code difficulty}: a fresh camp, the meter at zero and chapter one.
     *
     * @throws RuleViolation unless the finale is over
     * @throws RaidViolation while one of the player's raids is under way
     */
    public ChapterSnapshot startOver(String playerId, com.churnofages.rules.rival.Difficulty difficulty) {
        noRaidUnderWay(playerId);
        ChapterSnapshot before = state(playerId);
        if (ChapterSnapshot.outcome(before) == null) {
            throw new RuleViolation(RuleViolation.Reason.FINALE_NOT_OVER,
                    "You can start a new campaign once the finale is over");
        }
        churnService.startOver(playerId, difficulty);
        FollowUp.run(log, LogEvent.CAMPAIGN_RESTART_INCOMPLETE, "camp", Map.of(), () -> {
            campService.startOver(playerId);
            // Results of the last campaign's raids that were never dismissed don't carry over.
            List<RaidDocument> unseen = raids.findByPlayerIdAndStatusAndSeenFalseOrderByStartedAtDesc(playerId,
                    RaidDocument.Status.FINISHED);
            unseen.forEach(d -> d.setSeen(true));
            raids.saveAll(unseen);
        });
        LogEvent.CAMPAIGN_RESTARTED.on(log).addKeyValue("difficulty", difficulty).log("A player started a new campaign");
        return state(playerId);
    }

    /**
     * How the campaign went, once the finale is over: null before. Raids count from the campaign's
     * start, so a new campaign starts its tally from zero.
     */
    public FinaleSummary summary(String playerId, ChapterSnapshot snapshot) {
        String outcome = ChapterSnapshot.outcome(snapshot);
        if (outcome == null) {
            return null;
        }
        Instant since = churnService.startedAt(playerId).orElse(Instant.EPOCH);
        int risen = 0;
        int kept = 0;
        for (Map.Entry<Treasure, TreasureState> e : snapshot.progress().treasures().entrySet()) {
            Treasure t = e.getKey();
            if (t == snapshot.chapter().treasure() || t.isEvent() || !e.getValue().risen()) {
                continue;
            }
            risen++;
            if (e.getValue().playerHolds()) {
                kept++;
            }
        }
        DefenseService.Tally defended = defenses.tally(playerId);
        TreasureState amrita = snapshot.progress().state(snapshot.chapter().treasure());
        return new FinaleSummary(outcome, snapshot.difficulty(), since.equals(Instant.EPOCH) ? null : since,
                amrita.wonAt(), kept, risen,
                raids.countByPlayerIdAndStartedAtGreaterThanEqualAndResultVictoryTrue(playerId, since),
                raids.countByPlayerIdAndStartedAtGreaterThanEqualAndResultIsNotNull(playerId, since),
                defended.heldOff(), defended.raids(), amrita.finale().disguise().name());
    }

    /**
     * How a finished campaign went. {@code startedAt} is null on campaigns saved before that was
     * kept; {@code svarbhanu} is CAUGHT, MISSED or NOT_YET.
     */
    public record FinaleSummary(String outcome, com.churnofages.rules.rival.Difficulty difficulty, Instant startedAt,
                                Instant endedAt, int treasuresKept, int treasuresRisen, long raidsWon,
                                long raidsFought, long raidsHeldOff, long raidsDefended, String svarbhanu) {
    }

    /** Does what the camp has just paid for. {@code change} says whether it took effect. */
    private static void afterPaying(String step, BooleanSupplier change) {
        FollowUp.run(log, LogEvent.PAID_WITHOUT_EFFECT, step, Map.of(), () -> {
            if (!change.getAsBoolean()) {
                LogEvent.PAID_WITHOUT_EFFECT.on(log).addKeyValue("step", step)
                        .log("The camp paid, but by then there was nothing left to pay for");
            }
        });
    }

    private void noRaidUnderWay(String playerId) {
        if (raids.findByActiveFor(playerId).isPresent()) {
            throw new RaidViolation(RaidViolation.Reason.RAID_UNDER_WAY, "Finish the raid under way first");
        }
    }

    /** Whether Mohini's spell holds now on the rival's camp: the finale, the asuras holding the amrita. */
    public boolean spellOn(ChapterSnapshot snapshot, Instant now) {
        return snapshot.chapter().settings().hasCountdown()
                && snapshot.progress().state(snapshot.chapter().treasure()).spellOn(now);
    }

    /**
     * The player cleanses one poisoned tile of their camp, paid from its grain and tapas. It stays
     * clear until the poison spreads back to it.
     *
     * @throws RuleViolation if there's no poison, the tile isn't poisoned, or the camp can't afford it
     */
    public ChapterSnapshot cleanse(String playerId, Tile tile) {
        ChapterSnapshot before = state(playerId);
        Poison poison = before.progress().poison();
        if (!before.chapter().endsOnEvent() || poison == null || poison.contained()) {
            throw new RuleViolation(RuleViolation.Reason.NO_POISON, "There's no poison to cleanse right now");
        }
        if (!poison.playerTiles().contains(tile)) {
            throw new RuleViolation(RuleViolation.Reason.NOT_POISONED, "The poison doesn't cover that tile");
        }
        campService.change(playerId, (camp, now) -> rules.pay(camp, poisonRules.settings().cleansing(), now));
        afterPaying("cleansing", () -> churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            Poison p = progress.poison();
            if (p == null || p.contained()) {
                return new Outcome<>(campaign.rival(), progress, false, false);
            }
            return new Outcome<>(campaign.rival(), progress.withPoison(poisonRules.cleanse(p, true, tile)), true, true);
        }));
        return state(playerId);
    }

    /** The camp for a raid on the shore altar in the current chapter, guarded by the rival. */
    public Camp altarCamp(ChapterSnapshot snapshot, Camp rivalCamp, Instant now) {
        return rules.altarCamp(snapshot.chapter(), snapshot.active(), snapshot.progress(), rivalCamp, now);
    }

    private static boolean holdsAsCampaignSays(Camp camp, ChapterProgress progress) {
        return progress.treasures().entrySet().stream()
                .allMatch(e -> camp.holds(e.getKey()) == e.getValue().playerHolds());
    }

    private Camp withTreasuresHeld(Camp camp, ChapterProgress progress, Instant now) {
        Camp after = camp;
        for (Map.Entry<Treasure, TreasureState> e : progress.treasures().entrySet()) {
            after = rules.withTreasure(after, e.getKey(), e.getValue().playerHolds(), now);
        }
        return after;
    }

    private record Worked(ChapterSpec chapter, ChapterProgress progress, Advance advance, List<RivalRaid> raids,
                          Camp rivalCamp, Instant now, List<PoisonRules.Step> spreads, RaidWarning warning,
                          com.churnofages.rules.rival.Difficulty difficulty, int fromChapter) {
    }

    /** The poison's first tiles as a step of their own, at the moment it rose, before its spreads. */
    private static List<PoisonRules.Step> withRising(Poison risen, List<PoisonRules.Step> spreads) {
        List<PoisonRules.Step> all = new ArrayList<>();
        all.add(new PoisonRules.Step(risen.roseAt(), Set.copyOf(risen.playerTiles()), Set.copyOf(risen.rivalTiles())));
        all.addAll(spreads);
        return List.copyOf(all);
    }

    /**
     * Where the current chapter's treasure stands at {@code serverTime}, who guards the altar,
     * whether the player is raiding the altar right now, and the whole campaign's progress, for
     * the chapters already won, and the raid the player's watchtower sees coming, if any. In the
     * finale, the rival's difficulty and the player's watchtower level say whether Svarbhanu is caught.
     */
    public record ChapterSnapshot(ChapterSpec chapter, TreasureState state, Instant serverTime,
                                  Map<UnitType, Integer> guards, boolean altarRaidUnderWay, ChapterProgress progress,
                                  Chapters chapters, com.churnofages.rules.chapter.PoisonSettings poisonSettings,
                                  RaidWarning raidWarning, com.churnofages.rules.rival.Difficulty difficulty,
                                  int towerLevel) {

        /** WON or LOST once the finale's countdown has ended; null before, and in every other chapter. */
        public static String outcome(ChapterSnapshot s) {
            TreasureState amrita = s.progress().state(s.chapter().treasure());
            if (!s.chapter().settings().hasCountdown() || !amrita.won()) {
                return null;
            }
            return amrita.playerHolds() ? "WON" : "LOST";
        }

        /** The chapters won so far, oldest first. */
        public List<ChapterSpec> won() {
            return chapters.all().stream().filter(c -> progress.state(c.treasure()).won()).toList();
        }

        /** The treasure being fought over now: a chapter's side treasure until it locks, then its own. */
        public Treasure active() {
            return chapter.active(progress);
        }

        /**
         * While the rival holds the chapter's treasure and may keep it (in chapter five, once you
         * have kept the gem): when it keeps it, ending the chapter, unless you take it first.
         */
        public Instant rivalKeepsAt() {
            if (chapter.sideTreasure() == null || active() != chapter.treasure()) {
                return null;
            }
            TreasureState side = progress.state(chapter.sideTreasure());
            if (!side.won() || !side.playerHolds()) {
                return null;
            }
            return state.rivalKeepsAt(chapter.settings().holdToWin());
        }
    }
}
