package com.churnofages.server.churn;

import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnCommand;
import com.churnofages.rules.churn.ChurnCommand.RecallWorkers;
import com.churnofages.rules.churn.ChurnCommand.StartShift;
import com.churnofages.rules.churn.ChurnResult;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.camp.CampService.Snapshot;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Loads a player's campaign, settles the churn meter to now and applies rope post commands
 * through the churn rules. The player's camp is read and charged through {@link CampService},
 * so its timers and resources settle the same way as everywhere else.
 */
@Service
public class ChurnService {

    private static final int MAX_ATTEMPTS = 3;

    private final CampaignRepository repository;
    private final CampService campService;
    private final ChurnRules rules;
    private final Clock clock;

    public ChurnService(CampaignRepository repository, CampService campService, ChurnRules rules, Clock clock) {
        this.repository = repository;
        this.campService = campService;
        this.rules = rules;
        this.clock = clock;
    }

    /** The meter and the player's camp, both settled to now. Both are created on first visit. */
    public ChurnSnapshot state(String playerId) {
        Snapshot camp = campService.state(playerId);
        for (int attempt = 1; ; attempt++) {
            Instant now = camp.serverTime();
            CampaignDocument doc = loadOrCreate(playerId, now);
            ChurnResult settled = rules.settle(ChurnMapper.toChurn(doc.getChurn()), now);
            if (settled.events().isEmpty()) {
                return new ChurnSnapshot(settled, camp);
            }
            try {
                save(doc, settled.churn());
                return new ChurnSnapshot(settled, camp);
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

    private ChurnSnapshot execute(String playerId, Function<Faction, ChurnCommand> command) {
        Applied[] applied = new Applied[1];
        // The camp is saved first, with its version check, so the grain is paid exactly once.
        Snapshot camp = campService.change(playerId, (settledCamp, now) -> {
            CampaignDocument doc = loadOrCreate(playerId, now);
            ChurnResult result = rules.apply(ChurnMapper.toChurn(doc.getChurn()), settledCamp,
                    command.apply(settledCamp.faction()), now);
            double grainSpent = grain(settledCamp) - grain(result.camp());
            applied[0] = new Applied(doc, result, grainSpent);
            return result.camp();
        });
        Applied done = applied[0];
        try {
            save(done.doc(), done.result().churn());
        } catch (OptimisticLockingFailureException e) {
            // Another rope command for this campaign landed first. Give the grain back and
            // let the player try again.
            if (done.grainSpent() > 0) {
                campService.change(playerId, (c, now) -> refund(c, done.grainSpent()));
            }
            throw e;
        }
        return new ChurnSnapshot(done.result(), camp);
    }

    private CampaignDocument loadOrCreate(String playerId, Instant now) {
        return repository.findByPlayerId(playerId).orElseGet(() -> create(playerId, now));
    }

    private CampaignDocument create(String playerId, Instant now) {
        CampaignDocument doc = new CampaignDocument();
        doc.setPlayerId(playerId);
        doc.setCreatedAt(now);
        doc.setChurn(ChurnMapper.toDoc(rules.newChurn(now)));
        try {
            return repository.insert(doc);
        } catch (DuplicateKeyException e) {
            return repository.findByPlayerId(playerId).orElseThrow(() -> e);
        }
    }

    private void save(CampaignDocument doc, Churn churn) {
        doc.setChurn(ChurnMapper.toDoc(churn));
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

    private record Applied(CampaignDocument doc, ChurnResult result, double grainSpent) {
    }

    /** The settled meter with the events it caused, and the player's camp at the same moment. */
    public record ChurnSnapshot(ChurnResult result, Snapshot camp) {

        public Instant serverTime() {
            return camp.serverTime();
        }
    }
}
