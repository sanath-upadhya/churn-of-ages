package com.churnofages.server.churn;

import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnCommand;
import com.churnofages.rules.churn.ChurnCommand.RecallWorkers;
import com.churnofages.rules.churn.ChurnCommand.StartShift;
import com.churnofages.rules.churn.ChurnEvent;
import com.churnofages.rules.churn.ChurnResult;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.rival.Rival;
import com.churnofages.rules.rival.RivalTurns;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.camp.CampService.Snapshot;
import com.churnofages.server.logging.FollowUp;
import com.churnofages.server.logging.LogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Loads a player's campaign, runs the asura rival's due turns, settles the churn meter to now
 * and applies rope post commands through the churn rules. The player's camp is read and charged through {@link CampService},
 * so its timers and resources settle the same way as everywhere else.
 */
@Service
public class ChurnService {

    private static final Logger log = LoggerFactory.getLogger(ChurnService.class);
    private static final int MAX_ATTEMPTS = 3;

    private final CampaignRepository repository;
    private final CampService campService;
    private final ChurnRules rules;
    private final RivalTurns rivalTurns;
    private final RivalSettings rivalSettings;
    private final Clock clock;

    public ChurnService(CampaignRepository repository, CampService campService, ChurnRules rules,
                        RivalTurns rivalTurns, RivalSettings rivalSettings, Clock clock) {
        this.repository = repository;
        this.campService = campService;
        this.rules = rules;
        this.rivalTurns = rivalTurns;
        this.rivalSettings = rivalSettings;
        this.clock = clock;
    }

    /**
     * The meter, the player's camp and the asura rival, all settled to now. The rival first
     * takes every turn that fell due since the last visit, so the meter shows both sides' pull.
     * Everything is created on first visit.
     */
    public ChurnSnapshot state(String playerId) {
        Snapshot camp = campService.state(playerId);
        for (int attempt = 1; ; attempt++) {
            Instant now = camp.serverTime();
            CampaignDocument doc = loadOrCreate(playerId, now);
            boolean hadRival = doc.getRival() != null;
            RivalTurns.Progress progress = catchUp(doc, now);
            ChurnResult settled = new ChurnResult(progress.churn(), null, progress.churnEvents());
            if (hadRival && progress.turnsRun() == 0 && progress.churnEvents().isEmpty()) {
                return new ChurnSnapshot(settled, camp, progress.rival());
            }
            try {
                save(doc, progress.churn(), progress.rival());
                return new ChurnSnapshot(settled, camp, progress.rival());
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** Stations workers at the player's rope post for one shift, paying their grain. */
    public ChurnSnapshot startShift(String playerId, int workers) {
        return execute(playerId, side -> new StartShift(side, workers));
    }

    /** Brings the player's workers home early. */
    public ChurnSnapshot recallWorkers(String playerId) {
        return execute(playerId, RecallWorkers::new);
    }

    public ChurnRules rules() {
        return rules;
    }

    /**
     * Throws the player's campaign away and starts a fresh one now, against a new rival on
     * {@code difficulty}: the meter at zero, chapter one, no treasures, no poison.
     */
    public void startOver(String playerId, com.churnofages.rules.rival.Difficulty difficulty) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampaignDocument doc = loadOrCreate(playerId, now);
            doc.setCreatedAt(now);
            doc.setChurn(ChurnMapper.toDoc(rules.newChurn(now)));
            doc.setRival(RivalMapper.toDoc(rivalTurns.newRival(difficulty, rivalSettings.seeds().getAsLong(), now)));
            doc.setChapter(null);
            doc.setTreasures(null);
            doc.setNextLootRaidAt(null);
            doc.setLootRaidsLaunched(0);
            doc.setKamadhenu(null);
            doc.setPoison(null);
            try {
                repository.save(doc);
                return;
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** When the player's current campaign began; empty for campaigns saved before that was kept. */
    public java.util.Optional<Instant> startedAt(String playerId) {
        return repository.findByPlayerId(playerId).map(CampaignDocument::getCreatedAt);
    }

    /**
     * Changes the rival's camp with rules from elsewhere, such as what a raid took. The rival
     * first catches up to now, so {@code change} gets its camp settled to that moment. Retries,
     * and may call {@code change} again, if another change to the campaign lands first.
     */
    public Rival changeRivalCamp(String playerId, BiFunction<Camp, Instant, Camp> change) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampaignDocument doc = loadOrCreate(playerId, now);
            RivalTurns.Progress progress = catchUp(doc, now);
            Rival changed = progress.rival().withCamp(change.apply(progress.rival().camp(), now));
            try {
                save(doc, progress.churn(), changed);
                return changed;
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /**
     * Works out a change to the whole campaign (the rival, the chapter and its treasures) with rules
     * from elsewhere, and saves it under the campaign's version check. The rival first catches up
     * to now. {@code change} must have no side effects: it runs again if another change to the
     * campaign lands first. Nothing is saved if it reports no change and the rival took no turn.
     */
    public <T> T changeCampaign(String playerId, CampaignChange<T> change) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampaignDocument doc = loadOrCreate(playerId, now);
            RivalTurns.Progress progress = catchUp(doc, now);
            Campaign campaign = new Campaign(progress.churn(), progress.rival(), ChapterMapper.toProgress(doc));
            Outcome<T> outcome = change.apply(campaign, now);
            if (!outcome.changed() && progress.turnsRun() == 0 && progress.churnEvents().isEmpty()) {
                return outcome.value();
            }
            ChapterMapper.store(doc, outcome.chapter());
            try {
                save(doc, outcome.churn() != null ? outcome.churn() : progress.churn(), outcome.rival());
                return outcome.value();
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** The campaign caught up to a moment: the meter, the rival, and how far the chapters have come. */
    public record Campaign(Churn churn, Rival rival, ChapterProgress chapter) {
    }

    /**
     * What a {@link CampaignChange} decided: the campaign's new meter, rival and chapter progress,
     * and a value for the caller. A null {@code churn} keeps the meter as it was.
     */
    public record Outcome<T>(Churn churn, Rival rival, ChapterProgress chapter, boolean changed, T value) {

        public Outcome(Rival rival, ChapterProgress chapter, boolean changed, T value) {
            this(null, rival, chapter, changed, value);
        }
    }

    @FunctionalInterface
    public interface CampaignChange<T> {
        Outcome<T> apply(Campaign campaign, Instant now);
    }

    private ChurnSnapshot execute(String playerId, Function<Faction, ChurnCommand> command) {
        Applied[] applied = new Applied[1];
        // The camp is saved first, with its version check, so the grain is paid exactly once.
        Snapshot camp = campService.change(playerId, (settledCamp, now) -> {
            CampaignDocument doc = loadOrCreate(playerId, now);
            // The rival's turns due by now come first, so its pull is on the meter before the player's command.
            RivalTurns.Progress progress = catchUp(doc, now);
            ChurnResult applied1 = rules.apply(progress.churn(), settledCamp, command.apply(settledCamp.faction()), now);
            List<ChurnEvent> events = new ArrayList<>(progress.churnEvents());
            events.addAll(applied1.events());
            ChurnResult result = new ChurnResult(applied1.churn(), applied1.camp(), events);
            double grainSpent = grain(settledCamp) - grain(result.camp());
            applied[0] = new Applied(doc, result, progress.rival(), grainSpent);
            return result.camp();
        });
        Applied done = applied[0];
        try {
            save(done.doc(), done.result().churn(), done.rival());
        } catch (OptimisticLockingFailureException e) {
            // Another rope command for this campaign landed first. Give the grain back and
            // let the player try again.
            if (done.grainSpent() > 0) {
                FollowUp.run(log, LogEvent.GRAIN_REFUND_FAILED, "refund", Map.of("grain", done.grainSpent()),
                        () -> campService.change(playerId, (c, now) -> refund(c, done.grainSpent())));
            }
            throw e;
        } catch (RuntimeException e) {
            // Not a lost race, so there's no telling whether a refund would be right (or would work).
            if (done.grainSpent() > 0) {
                LogEvent.PAID_WITHOUT_EFFECT.on(log)
                        .addKeyValue("step", "rope_shift")
                        .addKeyValue("grain", done.grainSpent())
                        .setCause(e)
                        .log("The camp paid for a rope shift, but the shift wasn't saved");
            }
            throw e;
        }
        return new ChurnSnapshot(done.result(), camp, done.rival());
    }

    /**
     * Runs the rival's due turns against the stored meter, settling both to {@code now}. A
     * campaign saved before the rival existed gets a fresh rival here, starting now.
     */
    private RivalTurns.Progress catchUp(CampaignDocument doc, Instant now) {
        Rival rival = doc.getRival() != null
                ? RivalMapper.toRival(doc.getRival())
                : rivalTurns.newRival(rivalSettings.difficulty(), rivalSettings.seeds().getAsLong(), now);
        int chapter = ChapterMapper.toProgress(doc).chapter();
        return rivalTurns.catchUp(rival, ChurnMapper.toChurn(doc.getChurn()), now, chapter);
    }

    private CampaignDocument loadOrCreate(String playerId, Instant now) {
        return repository.findByPlayerId(playerId).orElseGet(() -> create(playerId, now));
    }

    private CampaignDocument create(String playerId, Instant now) {
        CampaignDocument doc = new CampaignDocument();
        doc.setPlayerId(playerId);
        doc.setCreatedAt(now);
        doc.setChurn(ChurnMapper.toDoc(rules.newChurn(now)));
        doc.setRival(RivalMapper.toDoc(
                rivalTurns.newRival(rivalSettings.difficulty(), rivalSettings.seeds().getAsLong(), now)));
        try {
            CampaignDocument created = repository.insert(doc);
            LogEvent.CAMPAIGN_CREATED.on(log).log("A new player's campaign was created");
            return created;
        } catch (DuplicateKeyException e) {
            return repository.findByPlayerId(playerId).orElseThrow(() -> e);
        }
    }

    private void save(CampaignDocument doc, Churn churn, Rival rival) {
        doc.setChurn(ChurnMapper.toDoc(churn));
        doc.setRival(RivalMapper.toDoc(rival));
        repository.save(doc);
    }

    private static double grain(Camp camp) {
        return camp.stock(Resource.GRAIN).amount();
    }

    private static Camp refund(Camp camp, double grain) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(camp.resources());
        ResourceStock stock = camp.stock(Resource.GRAIN);
        resources.put(Resource.GRAIN, new ResourceStock(stock.amount() + grain, stock.ratePerHour(), stock.asOf()));
        return camp.withResources(resources);
    }

    private record Applied(CampaignDocument doc, ChurnResult result, Rival rival, double grainSpent) {
    }

    /**
     * The settled meter with the events it caused (the rival's rope shifts included), the
     * player's camp and the asura rival, all at the same moment.
     */
    public record ChurnSnapshot(ChurnResult result, Snapshot camp, Rival rival) {

        public Instant serverTime() {
            return camp.serverTime();
        }
    }
}
