package com.churnofages.server.raid;

import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidInput;
import com.churnofages.rules.raid.RaidResult;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSetup;
import com.churnofages.rules.raid.RaidViolation;
import com.churnofages.rules.raid.RaidViolation.Reason;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.chapter.ChapterService;
import com.churnofages.server.chapter.ChapterService.ChapterSnapshot;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.churn.ChurnService.ChurnSnapshot;
import com.churnofages.server.churn.RivalMapper;
import com.churnofages.server.raid.RaidDocument.InputDoc;
import com.churnofages.server.raid.RaidDocument.Status;
import com.churnofages.server.raid.RaidDocument.Target;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongFunction;

/**
 * Live raids on the computer-run rival's camp, or on the shore altar while a treasure waits there
 * in the player's window. The battle runs on the server's clock: every
 * request replays it from its seed and inputs up to now, so the server alone decides what
 * happened. A raid that ran out of time while nobody was looking is finished on the next request.
 *
 * <p>When a raid ends, its losses and loot are applied to both camps once, by whichever request
 * saved it as finished first (the version check on the raid makes sure only one does).
 */
@Service
public class RaidService {

    private static final int MAX_ATTEMPTS = 3;

    private final RaidRepository repository;
    private final RaidRules rules;
    private final CampService campService;
    private final ChurnService churnService;
    private final ChapterService chapterService;
    private final RaidSeeds seeds;
    private final Clock clock;

    public RaidService(RaidRepository repository, RaidRules rules, CampService campService,
                       ChurnService churnService, ChapterService chapterService, RaidSeeds seeds, Clock clock) {
        this.repository = repository;
        this.rules = rules;
        this.campService = campService;
        this.churnService = churnService;
        this.chapterService = chapterService;
        this.seeds = seeds;
        this.clock = clock;
    }

    public RaidRules rules() {
        return rules;
    }

    /**
     * The player's running raid stepped to now, or the last one that ended if they haven't
     * gone back to their camp yet, or empty.
     */
    public Optional<RaidState> current(String playerId) {
        for (int attempt = 1; ; attempt++) {
            Optional<RaidDocument> active = repository.findByActiveFor(playerId);
            if (active.isEmpty()) {
                return lastUnseen(playerId);
            }
            RaidDocument doc = active.get();
            Instant now = clock.instant();
            Battle battle = replay(doc, rules.tickAt(doc.getStartedAt(), now));
            if (!battle.ended()) {
                return Optional.of(new RaidState(doc, battle, now));
            }
            try {
                finish(doc, battle);
                return Optional.of(new RaidState(doc, battle, now));
            } catch (OptimisticLockingFailureException e) {
                // Another request finished it first; read it again.
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** Starts a raid on the rival's camp. See {@link #start(String, Map, Target)}. */
    public RaidState start(String playerId, Map<UnitType, Integer> troops) {
        return start(playerId, troops, Target.CAMP);
    }

    /**
     * Starts a raid with these troops on the rival's camp, or on the shore altar. The rival first
     * catches up to now, so the raid meets its camp (or its altar guards) as they stand.
     *
     * @throws RaidViolation if a raid is already running, the troops aren't the player's to bring,
     *                       or the altar isn't open to the player
     */
    public RaidState start(String playerId, Map<UnitType, Integer> troops, Target target) {
        Optional<RaidState> running = current(playerId);
        if (running.isPresent() && !running.get().battle().ended()) {
            throw new RaidViolation(Reason.RAID_UNDER_WAY, "A raid is already under way");
        }
        dismiss(playerId);

        boolean altar = target == Target.ALTAR;
        ChapterSnapshot chapter = altar ? chapterService.state(playerId) : null;
        boolean altarOpen = altar && chapter.state().altarOpen(clock.instant());
        ChurnSnapshot snapshot = churnService.state(playerId);
        Camp raider = snapshot.camp().result().camp();
        Instant now = snapshot.serverTime();
        rules.checkStart(raider, troops);
        if (altar && !altarOpen) {
            throw new RaidViolation(Reason.ALTAR_CLOSED, "The shore altar isn't yours to raid right now");
        }
        Camp defender = altar ? chapterService.altarCamp(chapter, snapshot.rival().camp(), now)
                : snapshot.rival().camp();

        RaidDocument doc = new RaidDocument();
        doc.setPlayerId(playerId);
        doc.setActiveFor(playerId);
        doc.setStatus(Status.ACTIVE);
        doc.setTarget(target);
        doc.setStartedAt(now);
        doc.setSeed(seeds.seeds().getAsLong());
        doc.setRaiderSpeedPercent(rules.speedPercent(raider));
        doc.setAttackers(RaidMapper.names(new RaidSetup(0, defender, troops).attackers()));
        doc.setDefender(RivalMapper.toCampDoc(defender));
        doc.setInputs(new ArrayList<>());
        try {
            doc = repository.insert(doc);
        } catch (DuplicateKeyException e) {
            throw new RaidViolation(Reason.RAID_UNDER_WAY, "A raid is already under way");
        }
        return new RaidState(doc, rules.start(RaidMapper.setup(doc)), now);
    }

    /**
     * Applies one of the player's actions at the raid's current tick: dropping troops or the
     * champion, firing the astra, or ending the raid.
     *
     * @param input makes the action for the tick the server gives it
     * @throws RaidViolation if there's no raid running or the action isn't allowed now
     */
    public RaidState input(String playerId, LongFunction<RaidInput> input) {
        for (int attempt = 1; ; attempt++) {
            RaidDocument doc = repository.findByActiveFor(playerId)
                    .orElseThrow(() -> new RaidViolation(Reason.NO_RAID, "No raid is under way"));
            Instant now = clock.instant();
            long lastTick = doc.getInputs().isEmpty() ? 0 : doc.getInputs().getLast().tick();
            long tick = Math.max(lastTick, rules.tickAt(doc.getStartedAt(), now));
            Battle battle = replay(doc, tick);
            try {
                if (battle.ended()) {
                    finish(doc, battle);
                    throw new RaidViolation(Reason.RAID_OVER, "The raid is over");
                }
                RaidInput action = input.apply(tick);
                battle.apply(action);
                doc.getInputs().add(RaidMapper.toDoc(action));
                if (battle.ended()) {
                    finish(doc, battle);
                } else {
                    repository.save(doc);
                }
                return new RaidState(doc, battle, now);
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** The player has seen how their last raid went and gone back to their camp. */
    public void dismiss(String playerId) {
        for (RaidDocument doc : repository.findByPlayerIdAndStatusAndSeenFalseOrderByStartedAtDesc(playerId,
                Status.FINISHED)) {
            doc.setSeen(true);
            try {
                repository.save(doc);
            } catch (OptimisticLockingFailureException ignored) {
                // Someone else changed it; nothing on a finished raid but this flag can change.
            }
        }
    }

    private Optional<RaidState> lastUnseen(String playerId) {
        List<RaidDocument> finished = repository.findByPlayerIdAndStatusAndSeenFalseOrderByStartedAtDesc(playerId,
                Status.FINISHED);
        if (finished.isEmpty()) {
            return Optional.empty();
        }
        RaidDocument doc = finished.getFirst();
        return Optional.of(new RaidState(doc, replay(doc, doc.getResult().endTick()), clock.instant()));
    }

    private Battle replay(RaidDocument doc, long tick) {
        return rules.replay(RaidMapper.setup(doc), RaidMapper.inputs(doc), tick);
    }

    /**
     * Saves the raid as finished, then applies its losses and loot to both camps. The altar's
     * guards are the rival's own troops, so their losses come off the rival's camp too. A win
     * on the altar, or on the rival's camp while it holds the chapter's treasure, claims the treasure.
     */
    private void finish(RaidDocument doc, Battle battle) {
        RaidResult result = battle.result();
        doc.setStatus(Status.FINISHED);
        doc.setActiveFor(null);
        doc.setResult(RaidMapper.toDoc(result));
        doc.setFinishedAt(doc.getStartedAt().plusMillis(result.endTick() * rules.settings().tickMillis()));
        repository.save(doc);
        String playerId = doc.getPlayerId();
        campService.change(playerId, (camp, now) -> rules.applyToRaider(camp, result, now));
        churnService.changeRivalCamp(playerId, (camp, now) -> rules.applyToDefender(camp, result, now));
        if (result.victory()) {
            chapterService.raidWon(playerId, doc.getTarget() == Target.ALTAR, doc.getFinishedAt());
        }
    }

    /** A raid and its battle stepped to {@code serverTime} (or to its end, once it has ended). */
    public record RaidState(RaidDocument doc, Battle battle, Instant serverTime) {

        public List<InputDoc> inputs() {
            return doc.getInputs();
        }
    }
}
