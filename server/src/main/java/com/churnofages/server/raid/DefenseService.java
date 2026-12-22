package com.churnofages.server.raid;

import com.churnofages.rules.chapter.ChapterRules.RivalRaid;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidInput;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSetup;
import com.churnofages.server.churn.RivalMapper;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * The rival's raids on the player's camp: kept so the player can see how each went and watch
 * it back. The chapter rules decide when the rival raids and play each raid out; this only
 * stores and replays them.
 */
@Service
public class DefenseService {

    private final DefenseRepository repository;
    private final RaidRules rules;
    private final com.churnofages.server.churn.CampaignRepository campaigns;

    public DefenseService(DefenseRepository repository, RaidRules rules,
                          com.churnofages.server.churn.CampaignRepository campaigns) {
        this.repository = repository;
        this.rules = rules;
        this.campaigns = campaigns;
    }

    /** When the player's current campaign began: the rival raids before it belong to an earlier one. */
    private java.time.Instant since(String playerId) {
        return campaigns.findByPlayerId(playerId)
                .map(com.churnofages.server.churn.CampaignDocument::getCreatedAt)
                .orElse(java.time.Instant.EPOCH);
    }

    /** How many times the rival raided the player's camp in this campaign, and how many it held off. */
    public Tally tally(String playerId) {
        java.time.Instant since = since(playerId);
        return new Tally(repository.countByPlayerIdAndAtGreaterThanEqual(playerId, since),
                repository.countByPlayerIdAndAtGreaterThanEqualAndResultVictoryFalse(playerId, since));
    }

    /** The rival's raids on the player's camp in this campaign, and how many the camp held off. */
    public record Tally(long raids, long heldOff) {
    }

    /** Stores rival raids that the chapter rules just played out. */
    public void record(String playerId, List<RivalRaid> raids) {
        for (RivalRaid raid : raids) {
            RaidSetup setup = raid.planned().setup();
            DefenseDocument doc = new DefenseDocument();
            doc.setPlayerId(playerId);
            doc.setAt(raid.at());
            doc.setSeed(setup.seed());
            doc.setRaiderSpeedPercent(setup.raiderSpeedPercent());
            doc.setAsuraChampion(setup.asuraChampion() ? Boolean.TRUE : null);
            doc.setRaiderTree(setup.raiderTree() ? Boolean.TRUE : null);
            doc.setRaiderForge(com.churnofages.server.camp.CampMapper.toForgeDoc(setup.raiderForge()));
            doc.setAstra(RaidMapper.toDoc(setup.astra()));
            doc.setAttackers(RaidMapper.names(setup.attackers()));
            doc.setDefender(RivalMapper.toCampDoc(setup.defender()));
            doc.setInputs(raid.planned().inputs().stream().map(RaidMapper::toDoc).toList());
            doc.setResult(RaidMapper.toDoc(raid.planned().result()));
            doc.setTookTreasure(raid.tookTreasure());
            repository.insert(doc);
        }
    }

    /** The player's latest defenses, newest first. */
    public List<DefenseDocument> recent(String playerId) {
        return repository.findTop10ByPlayerIdAndAtGreaterThanEqualOrderByAtDesc(playerId, since(playerId));
    }

    /**
     * One of the player's defenses replayed to {@code tick} (capped at its end), for watching it back.
     *
     * @throws DefenseNotFound if the player has no defense with that id
     */
    public Replay replay(String playerId, String id, long tick) {
        DefenseDocument doc = find(playerId, id);
        long end = doc.getResult().endTick();
        long at = Math.max(0, Math.min(tick, end));
        RaidSetup setup = new RaidSetup(doc.getSeed(), RivalMapper.toCamp(doc.getDefender()),
                RaidMapper.units(doc.getAttackers()), doc.getRaiderSpeedPercent(), doc.isAsuraChampion(),
                RaidMapper.astra(doc.getAstra()), doc.isRaiderTree(),
                com.churnofages.server.camp.CampMapper.toForge(doc.getRaiderForge()));
        Battle battle = rules.replay(setup, doc.getInputs().stream().map(RaidMapper::toInput)
                .filter(input -> input.tick() <= at).toList(), at);
        return new Replay(doc, battle);
    }

    /**
     * The whole battle as frames, every {@code every} ticks from the start to its end (the end
     * always included), each turned into the caller's view as the battle passes it. One pass over
     * the battle, instead of a replay from the start for each frame.
     */
    public <T> List<T> replayFrames(String playerId, String id, int every, BiFunction<DefenseDocument, Battle, T> view) {
        DefenseDocument doc = find(playerId, id);
        long end = doc.getResult().endTick();
        RaidSetup setup = new RaidSetup(doc.getSeed(), RivalMapper.toCamp(doc.getDefender()),
                RaidMapper.units(doc.getAttackers()), doc.getRaiderSpeedPercent(), doc.isAsuraChampion(),
                RaidMapper.astra(doc.getAstra()), doc.isRaiderTree(),
                com.churnofages.server.camp.CampMapper.toForge(doc.getRaiderForge()));
        List<RaidInput> inputs = doc.getInputs().stream().map(RaidMapper::toInput).toList();
        Battle battle = rules.start(setup);
        List<T> frames = new ArrayList<>();
        int next = 0;
        for (long at = 0; ; at = Math.min(end, at + every)) {
            // The same order as RaidRules.replay: each input at its tick, then on to the frame's tick.
            while (next < inputs.size() && inputs.get(next).tick() <= at) {
                battle.runTo(inputs.get(next).tick());
                if (!battle.ended()) {
                    battle.apply(inputs.get(next));
                }
                next++;
            }
            battle.runTo(at);
            frames.add(view.apply(doc, battle));
            if (at >= end) {
                return frames;
            }
        }
    }

    /** The player has looked at how this defense went. */
    public void markSeen(String playerId, String id) {
        DefenseDocument doc = find(playerId, id);
        if (doc.isSeen()) {
            return;
        }
        doc.setSeen(true);
        try {
            repository.save(doc);
        } catch (OptimisticLockingFailureException ignored) {
            // Only this flag changes on a stored defense, so whoever won set it too.
        }
    }

    private DefenseDocument find(String playerId, String id) {
        return repository.findByIdAndPlayerId(id, playerId).orElseThrow(() -> new DefenseNotFound(id));
    }

    /** A stored defense and its battle replayed to some tick. */
    public record Replay(DefenseDocument doc, Battle battle) {
    }

    /** No defense with this id belongs to the player. */
    public static final class DefenseNotFound extends RuntimeException {
        public DefenseNotFound(String id) {
            super("No such defense: " + id);
        }
    }
}
