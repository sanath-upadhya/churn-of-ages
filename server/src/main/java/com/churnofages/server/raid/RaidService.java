package com.churnofages.server.raid;

import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.AstraPower;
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
import com.churnofages.server.logging.FollowUp;
import com.churnofages.server.logging.LogEvent;
import com.churnofages.server.raid.RaidDocument.InputDoc;
import com.churnofages.server.raid.RaidDocument.Status;
import com.churnofages.server.raid.RaidDocument.Target;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.LongFunction;

/**
 * Live raids on the computer-run rival's camp, or on the shore altar while a treasure waits there
 * in the player's window. The battle runs on the server's clock, and the server alone decides
 * what happened.
 *
 * <p>The raid's record (its seed and the player's inputs, in MongoDB) is the truth. Each running
 * battle is also kept in memory and stepped forward from where it was, so a read doesn't replay
 * it from the start; whenever the memory copy doesn't match the record (a new input saved
 * elsewhere, a restart) the battle is rebuilt from the record. The live socket steps every running
 * raid on its own beat (api/LiveRaidFrames), so a raid finishes on time even with no tab open.
 *
 * <p>Reads and changes for one player take that player's lock, and callers turn the battle into
 * their view inside it (the {@code view} functions), because the stepping thread moves the same
 * battle forward.
 *
 * <p>When a raid ends, its losses and loot are applied to both camps once, by whichever request
 * saved it as finished first (the version check on the raid makes sure only one does).
 */
@Service
public class RaidService {

    private static final Logger log = LoggerFactory.getLogger(RaidService.class);
    private static final int MAX_ATTEMPTS = 3;

    private final RaidRepository repository;
    private final RaidRules rules;
    private final CampService campService;
    private final ChurnService churnService;
    private final ChapterService chapterService;
    private final RaidSeeds seeds;
    private final Clock clock;

    /** A battle kept in memory: the raid it belongs to, and how many of its inputs it has applied. */
    private record Running(String raidId, int inputs, Battle battle) {
    }

    private final Map<String, Running> battles = new ConcurrentHashMap<>();
    private final Set<String> running = ConcurrentHashMap.newKeySet();
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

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
     * gone back to their camp yet, or empty; turned into the caller's view.
     */
    public <T> Optional<T> current(String playerId, Function<RaidState, T> view) {
        synchronized (lockFor(playerId)) {
            return current(playerId).map(view);
        }
    }

    /** Players whose raid is running now, for the live socket to step and push. */
    public Set<String> runningFor() {
        return Set.copyOf(running);
    }

    /** After a restart: picks up every raid that was still running, so each finishes on time. */
    @EventListener(ApplicationReadyEvent.class)
    public void resumeRunningRaids() {
        List<RaidDocument> active = repository.findByStatus(Status.ACTIVE);
        active.forEach(doc -> running.add(doc.getPlayerId()));
        LogEvent.RAIDS_RESUMED.on(log).addKeyValue("raids", active.size()).log("Picked up the raids still running");
    }

    /** What a restart loses: every battle kept in memory and the list of running raids. Tests use it. */
    public void forgetAll() {
        battles.clear();
        running.clear();
    }

    private Optional<RaidState> current(String playerId) {
        for (int attempt = 1; ; attempt++) {
            Optional<RaidDocument> active = repository.findByActiveFor(playerId);
            if (active.isEmpty()) {
                running.remove(playerId);
                battles.remove(playerId);
                return lastUnseen(playerId);
            }
            RaidDocument doc = active.get();
            running.add(playerId);
            Instant now = clock.instant();
            Battle battle = battleAt(doc, rules.tickAt(doc.getStartedAt(), now));
            if (!battle.ended()) {
                return Optional.of(new RaidState(doc, battle, now));
            }
            try {
                finish(doc, battle);
                return Optional.of(new RaidState(doc, battle, now));
            } catch (OptimisticLockingFailureException e) {
                // Another request finished it first; read it again.
                battles.remove(playerId);
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** Starts a raid on the rival's camp. See {@link #start(String, Map, Target, Function)}. */
    public <T> T start(String playerId, Map<UnitType, Integer> troops, Function<RaidState, T> view) {
        return start(playerId, troops, Target.CAMP, view);
    }

    /**
     * Starts a raid with these troops on the rival's camp, or on the shore altar. The rival first
     * catches up to now, so the raid meets its camp (or its altar guards) as they stand.
     *
     * @throws RaidViolation if a raid is already running, the troops aren't the player's to bring,
     *                       or the altar isn't open to the player
     */
    public <T> T start(String playerId, Map<UnitType, Integer> troops, Target target, Function<RaidState, T> view) {
        synchronized (lockFor(playerId)) {
            return view.apply(start(playerId, troops, target));
        }
    }

    private RaidState start(String playerId, Map<UnitType, Integer> troops, Target target) {
        Optional<RaidState> underWay = current(playerId);
        if (underWay.isPresent() && !underWay.get().battle().ended()) {
            throw new RaidViolation(Reason.RAID_UNDER_WAY, "A raid is already under way");
        }
        dismiss(playerId);

        boolean altar = target == Target.ALTAR;
        ChapterSnapshot chapter = chapterService.state(playerId);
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
        // In the finale, while Mohini's spell holds, half the rival's troops and Durjaya sit spellbound.
        boolean spell = !altar && chapterService.spellOn(chapter, now);
        int spellbound = 0;
        if (spell) {
            Camp awake = chapterService.rules().spellbound(defender);
            spellbound = defender.army().units().values().stream().mapToInt(Integer::intValue).sum()
                    - awake.army().units().values().stream().mapToInt(Integer::intValue).sum();
            defender = awake;
        }

        RaidDocument doc = new RaidDocument();
        doc.setPlayerId(playerId);
        doc.setActiveFor(playerId);
        doc.setStatus(Status.ACTIVE);
        doc.setTarget(target);
        doc.setStartedAt(now);
        doc.setSeed(seeds.seeds().getAsLong());
        doc.setRaiderSpeedPercent(rules.speedPercent(raider));
        doc.setRaiderTree(raider.holds(com.churnofages.rules.churn.Treasure.PARIJATA) ? Boolean.TRUE : null);
        doc.setRaiderForge(com.churnofages.server.camp.CampMapper.toForgeDoc(raider.army().forge().levels()));
        // From chapter three Durjaya guards the asura Sabha when you raid their camp, and in the
        // finale the amrita's altar too.
        boolean guardsAltar = chapter.chapter().settings().hasCountdown();
        doc.setAsuraChampion(!spell && (!altar || guardsAltar) && chapter.chapter().settings().asuraChampion()
                ? Boolean.TRUE : null);
        doc.setSpellbound(spell ? spellbound : null);
        // From chapter five, tapas buys the champion extra astra blasts, paid when the raid ends.
        doc.setAstra(RaidMapper.toDoc(chapter.chapter().number() >= AstraPower.FROM_CHAPTER
                ? rules.astraPower(raider) : AstraPower.ONE));
        doc.setAttackers(RaidMapper.names(new RaidSetup(0, defender, troops).attackers()));
        doc.setDefender(RivalMapper.toCampDoc(defender));
        doc.setInputs(new ArrayList<>());
        try {
            doc = repository.insert(doc);
        } catch (DuplicateKeyException e) {
            throw new RaidViolation(Reason.RAID_UNDER_WAY, "A raid is already under way");
        }
        Battle battle = rules.start(RaidMapper.setup(doc));
        battles.put(playerId, new Running(doc.getId(), 0, battle));
        running.add(playerId);
        LogEvent.RAID_STARTED.on(log).addKeyValue("raidId", doc.getId()).addKeyValue("target", target)
                .log("A raid started");
        return new RaidState(doc, battle, now);
    }

    /**
     * Applies one of the player's actions at the raid's current tick: dropping troops or the
     * champion, firing the astra, or ending the raid.
     *
     * @param input makes the action for the tick the server gives it
     * @throws RaidViolation if there's no raid running or the action isn't allowed now
     */
    public <T> T input(String playerId, LongFunction<RaidInput> input, Function<RaidState, T> view) {
        synchronized (lockFor(playerId)) {
            return view.apply(input(playerId, input));
        }
    }

    private RaidState input(String playerId, LongFunction<RaidInput> input) {
        for (int attempt = 1; ; attempt++) {
            RaidDocument doc = repository.findByActiveFor(playerId)
                    .orElseThrow(() -> new RaidViolation(Reason.NO_RAID, "No raid is under way"));
            Instant now = clock.instant();
            long lastTick = doc.getInputs().isEmpty() ? 0 : doc.getInputs().getLast().tick();
            long tick = Math.max(lastTick, rules.tickAt(doc.getStartedAt(), now));
            Battle battle = battleAt(doc, tick);
            try {
                if (battle.ended()) {
                    finish(doc, battle);
                    throw new RaidViolation(Reason.RAID_OVER, "The raid is over");
                }
                RaidInput action = input.apply(tick);
                // A refused action throws here and leaves the battle as it was.
                battle.apply(action);
                doc.getInputs().add(RaidMapper.toDoc(action));
                if (battle.ended()) {
                    finish(doc, battle);
                } else {
                    repository.save(doc);
                    battles.put(playerId, new Running(doc.getId(), doc.getInputs().size(), battle));
                }
                return new RaidState(doc, battle, now);
            } catch (OptimisticLockingFailureException e) {
                battles.remove(playerId);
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
     * The running raid's battle at {@code tick}: the one kept in memory stepped forward, when it
     * belongs to this raid, has applied exactly the inputs on record and isn't past the tick;
     * otherwise rebuilt from the record (and kept from then on).
     */
    private Battle battleAt(RaidDocument doc, long tick) {
        Running kept = battles.get(doc.getPlayerId());
        if (kept != null && kept.raidId().equals(doc.getId()) && kept.inputs() == doc.getInputs().size()
                && kept.battle().tick() <= tick) {
            kept.battle().runTo(tick);
            return kept.battle();
        }
        Battle battle = replay(doc, tick);
        battles.put(doc.getPlayerId(), new Running(doc.getId(), doc.getInputs().size(), battle));
        return battle;
    }

    private Object lockFor(String playerId) {
        return locks.computeIfAbsent(playerId, id -> new Object());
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
        running.remove(playerId);
        battles.remove(playerId);
        payOut(doc, "raider_camp",
                () -> campService.change(playerId, (camp, now) -> rules.applyToRaider(camp, result, now)));
        payOut(doc, "rival_camp",
                () -> churnService.changeRivalCamp(playerId, (camp, now) -> rules.applyToDefender(camp, result, now)));
        if (result.victory()) {
            payOut(doc, "treasure",
                    () -> chapterService.raidWon(playerId, doc.getTarget() == Target.ALTAR, doc.getFinishedAt()));
        }
        LogEvent.RAID_FINISHED.on(log).addKeyValue("raidId", doc.getId()).addKeyValue("target", doc.getTarget())
                .addKeyValue("victory", result.victory()).log("A raid finished and was paid out");
    }

    /** One part of a finished raid's payout. The raid is already saved as finished, so nothing tries it again. */
    private static void payOut(RaidDocument doc, String step, Runnable work) {
        FollowUp.run(log, LogEvent.RAID_PAYOUT_FAILED, step, Map.of("raidId", doc.getId()), work);
    }

    /** A raid and its battle stepped to {@code serverTime} (or to its end, once it has ended). */
    public record RaidState(RaidDocument doc, Battle battle, Instant serverTime) {

        public List<InputDoc> inputs() {
            return doc.getInputs();
        }
    }
}
