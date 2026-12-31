package com.churnofages.server.camp;

import com.churnofages.rules.CommandResult;
import com.churnofages.rules.Rules;
import com.churnofages.rules.TrainingStatus;
import com.churnofages.rules.command.Command;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.server.logging.LogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.function.BiFunction;

/**
 * Loads a player's camp, settles it to now, applies commands through the rules and saves
 * the result. Every change to a camp goes through here.
 */
@Service
public class CampService {

    private static final Logger log = LoggerFactory.getLogger(CampService.class);
    private static final int MAX_ATTEMPTS = 3;

    private final CampRepository repository;
    private final Rules rules;
    private final Clock clock;

    public CampService(CampRepository repository, Rules rules, Clock clock) {
        this.repository = repository;
        this.rules = rules;
        this.clock = clock;
    }

    /** The player's camp settled to now, created on first visit. */
    public Snapshot state(String playerId) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampDocument doc = loadOrCreate(playerId, now);
            CommandResult settled = rules.settle(CampMapper.toCamp(doc), now);
            if (settled.events().isEmpty()) {
                // Only resources moved on, and those are recomputed on every read. Nothing to save.
                return new Snapshot(settled, now);
            }
            try {
                save(doc, settled.camp());
                return new Snapshot(settled, now);
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /** Settles the camp and applies the command, retrying if another change landed first. */
    public Snapshot execute(String playerId, Command command) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampDocument doc = loadOrCreate(playerId, now);
            CommandResult result = rules.apply(CampMapper.toCamp(doc), command, now);
            try {
                save(doc, result.camp());
                return new Snapshot(result, now);
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /**
     * Settles the camp, then applies a change worked out by other rules, such as the grain
     * a rope shift costs, and saves it. {@code change} gets the settled camp and the moment
     * it was settled to, and may run more than once if another change lands first.
     */
    public Snapshot change(String playerId, BiFunction<Camp, Instant, Camp> change) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampDocument doc = loadOrCreate(playerId, now);
            CommandResult settled = rules.settle(CampMapper.toCamp(doc), now);
            Camp changed = change.apply(settled.camp(), now);
            try {
                save(doc, changed);
                return new Snapshot(new CommandResult(changed, settled.events()), now);
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    /**
     * Applies a change worked out by other rules to the camp as it was last saved, before it is
     * settled to now, then settles and saves it. For changes that took effect at earlier moments,
     * such as the poison spreading while the player was away: {@code change} can settle the camp
     * up to each moment itself. It may run more than once if another change lands first.
     */
    public Snapshot changeBeforeSettling(String playerId, BiFunction<Camp, Instant, Camp> change) {
        for (int attempt = 1; ; attempt++) {
            Instant now = clock.instant();
            CampDocument doc = loadOrCreate(playerId, now);
            Camp changed = change.apply(CampMapper.toCamp(doc), now);
            CommandResult settled = rules.settle(changed, now);
            try {
                save(doc, settled.camp());
                return new Snapshot(settled, now);
            } catch (OptimisticLockingFailureException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
            }
        }
    }

    public long storageCap(Camp camp) {
        return rules.storageCap(camp);
    }

    /** The most tapas the camp can store: what its ritual grounds hold. */
    public long tapasCap(Camp camp) {
        return rules.storageCap(camp, com.churnofages.rules.model.Resource.TAPAS);
    }

    public TrainingStatus trainingStatus(Camp camp) {
        return rules.trainingStatus(camp);
    }

    /** Replaces the player's camp with a fresh deva camp, as a new campaign starts. */
    public Snapshot startOver(String playerId) {
        Instant now = clock.instant();
        CampDocument doc = loadOrCreate(playerId, now);
        Camp fresh = rules.newCamp(Faction.DEVA, now);
        doc.setCreatedAt(now);
        save(doc, fresh);
        return new Snapshot(rules.settle(fresh, now), now);
    }

    private CampDocument loadOrCreate(String playerId, Instant now) {
        return repository.findByOwnerId(playerId).orElseGet(() -> create(playerId, now));
    }

    private CampDocument create(String playerId, Instant now) {
        CampDocument doc = new CampDocument();
        doc.setOwnerId(playerId);
        doc.setCreatedAt(now);
        // The first playable version is devas against a computer-run asura side.
        CampMapper.copyInto(rules.newCamp(Faction.DEVA, now), doc);
        try {
            CampDocument created = repository.insert(doc);
            LogEvent.CAMP_CREATED.on(log).log("A new player's camp was created");
            return created;
        } catch (DuplicateKeyException e) {
            // Two first requests raced; use the camp the other one made.
            return repository.findByOwnerId(playerId).orElseThrow(() -> e);
        }
    }

    private void save(CampDocument doc, Camp camp) {
        CampMapper.copyInto(camp, doc);
        repository.save(doc);
    }

    /** A settled camp and the server time it was settled to. */
    public record Snapshot(CommandResult result, Instant serverTime) {
    }
}
