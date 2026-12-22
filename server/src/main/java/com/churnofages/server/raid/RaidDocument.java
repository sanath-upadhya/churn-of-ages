package com.churnofages.server.raid;

import com.churnofages.server.churn.CampaignDocument.RivalCampDoc;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One raid, as stored in the {@code raids} collection. The battle itself is never stored: the
 * seed, the camp that was attacked and the inputs replay it exactly, so the server works it out
 * again on every request.
 */
@Document("raids")
public class RaidDocument {

    public enum Status { ACTIVE, FINISHED }

    public enum Target { CAMP, ALTAR }

    @Id
    private String id;

    /** The raiding player. */
    @Indexed
    private String playerId;

    /**
     * The player's id while the raid runs, missing once it ends. The unique index on it lets
     * each player have only one raid running at a time.
     */
    @Indexed(unique = true, sparse = true)
    private String activeFor;

    private Status status;
    /** What was raided: the rival's camp, or the shore altar while a treasure waits there. */
    private Target target = Target.CAMP;
    private Instant startedAt;
    private long seed;
    /** The raider's speed bonus in percent while it held the horse; null (older raids) means none. */
    private Integer raiderSpeedPercent;
    /** Whether Durjaya, the asura champion, was in the raid. Missing on raids from before chapter three. */
    private Boolean asuraChampion;
    /** Whether the raider held the Parijata tree when the raid began (chapter five); null if not. */
    private Boolean raiderTree;

    /** In the finale: how many of the rival's troops sat out under Mohini's spell; null for none. */
    private Integer spellbound;
    /** The champion's astra blasts and what extra ones cost. Missing on raids from before chapter five: one free blast. */
    private AstraDoc astra;
    /** The raider's forge levels (chapter six); null for none. */
    private com.churnofages.server.camp.CampDocument.ForgeDoc raiderForge;
    /** Troops brought, by unit type name. */
    private Map<String, Integer> attackers;
    /** The rival's camp as it was when the raid began. */
    private RivalCampDoc defender;
    private List<InputDoc> inputs = new ArrayList<>();
    private ResultDoc result;
    private Instant finishedAt;
    /** The player has seen the result and gone back to their camp. */
    private boolean seen;

    @Version
    private Long version;

    /** One thing the player did, at the tick the server received it. */
    public record InputDoc(String kind, long tick, String unit, Integer count, Double x, Double y) {
    }

    public record ResultDoc(String reason, long endTick, int destructionPercent, boolean sabhaDestroyed,
                            boolean victory, long lootGrain, long lootTimber, Map<String, Integer> attackerLosses,
                            Map<String, Integer> defenderLosses, boolean championFell, long lootTapas,
                            List<String> wallsBroken, Long astraTapas, Map<String, Integer> attackerReturned,
                            Map<String, Integer> defenderReturned, Long lootOre) {

        /** Ore taken; 0 on raids from before chapter six. */
        public long lootOreTaken() {
            return lootOre == null ? 0 : lootOre;
        }

        /** Tapas paid for extra astra blasts; 0 on raids from before chapter five. */
        public long astraTapasPaid() {
            return astraTapas == null ? 0 : astraTapas;
        }
    }

    /**
     * How many astra blasts the champion may fire, the recharge between them and the tapas for each
     * extra one; {@code gem} is true when the champion wears the Kaustubha gem (null before it).
     */
    public record AstraDoc(int blasts, int rechargeTicks, long tapasPerExtra, Boolean gem) {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public String getActiveFor() { return activeFor; }
    public void setActiveFor(String activeFor) { this.activeFor = activeFor; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public long getSeed() { return seed; }
    public void setSeed(long seed) { this.seed = seed; }
    public int getRaiderSpeedPercent() { return raiderSpeedPercent == null ? 0 : raiderSpeedPercent; }
    public void setRaiderSpeedPercent(Integer raiderSpeedPercent) { this.raiderSpeedPercent = raiderSpeedPercent; }
    public boolean isAsuraChampion() { return asuraChampion != null && asuraChampion; }
    public void setAsuraChampion(Boolean asuraChampion) { this.asuraChampion = asuraChampion; }
    public boolean isRaiderTree() { return raiderTree != null && raiderTree; }
    public void setRaiderTree(Boolean raiderTree) { this.raiderTree = raiderTree; }
    public int getSpellbound() { return spellbound == null ? 0 : spellbound; }
    public void setSpellbound(Integer spellbound) { this.spellbound = spellbound; }
    public com.churnofages.server.camp.CampDocument.ForgeDoc getRaiderForge() { return raiderForge; }
    public void setRaiderForge(com.churnofages.server.camp.CampDocument.ForgeDoc raiderForge) { this.raiderForge = raiderForge; }

    public AstraDoc getAstra() { return astra; }
    public void setAstra(AstraDoc astra) { this.astra = astra; }
    public Map<String, Integer> getAttackers() { return attackers; }
    public void setAttackers(Map<String, Integer> attackers) { this.attackers = attackers; }
    public RivalCampDoc getDefender() { return defender; }
    public void setDefender(RivalCampDoc defender) { this.defender = defender; }
    public List<InputDoc> getInputs() { return inputs; }
    public void setInputs(List<InputDoc> inputs) { this.inputs = inputs; }
    public ResultDoc getResult() { return result; }
    public void setResult(ResultDoc result) { this.result = result; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
    /** Raids saved before altar raids existed were all on the rival's camp. */
    public Target getTarget() { return target == null ? Target.CAMP : target; }
    public void setTarget(Target target) { this.target = target; }
    public boolean isSeen() { return seen; }
    public void setSeen(boolean seen) { this.seen = seen; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
