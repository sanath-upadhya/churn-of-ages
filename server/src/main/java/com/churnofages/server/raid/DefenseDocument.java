package com.churnofages.server.raid;

import com.churnofages.server.churn.CampaignDocument.RivalCampDoc;
import com.churnofages.server.raid.RaidDocument.InputDoc;
import com.churnofages.server.raid.RaidDocument.ResultDoc;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * A raid by the computer-run rival on the player's camp, as stored in the {@code defenses}
 * collection. The server plays the whole raid out at once; like a player's raid, the seed, the
 * camp that was attacked and the inputs replay it exactly, so the player can watch it afterwards.
 */
@Document("defenses")
public class DefenseDocument {

    @Id
    private String id;

    /** The player whose camp was raided. */
    @Indexed
    private String playerId;

    /** When the raid happened in the campaign's time. */
    private Instant at;
    private long seed;
    /** The raider's speed bonus in percent while it held the horse; null (older raids) means none. */
    private Integer raiderSpeedPercent;
    /** Whether Durjaya, the asura champion, was in the raid. Missing on raids from before chapter three. */
    private Boolean asuraChampion;
    /** Whether the raider held the Parijata tree when the raid began (chapter five); null if not. */
    private Boolean raiderTree;
    /** Durjaya's gusts in this raid, from chapter five; null for the one free gust. */
    private RaidDocument.AstraDoc astra;
    /** The raider's forge levels (chapter six); null for none. */
    private com.churnofages.server.camp.CampDocument.ForgeDoc raiderForge;
    /** Troops the rival brought, by unit type name. */
    private Map<String, Integer> attackers;
    /** The player's camp as it was when the raid began, in the same stored shape as a rival's camp. */
    private RivalCampDoc defender;
    private List<InputDoc> inputs;
    private ResultDoc result;
    /** The rival won and took the treasure the player held. */
    private boolean tookTreasure;
    /** The player has looked at the result. */
    private boolean seen;

    @Version
    private Long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public Instant getAt() { return at; }
    public void setAt(Instant at) { this.at = at; }
    public long getSeed() { return seed; }
    public void setSeed(long seed) { this.seed = seed; }
    public int getRaiderSpeedPercent() { return raiderSpeedPercent == null ? 0 : raiderSpeedPercent; }
    public void setRaiderSpeedPercent(Integer raiderSpeedPercent) { this.raiderSpeedPercent = raiderSpeedPercent; }
    public boolean isAsuraChampion() { return asuraChampion != null && asuraChampion; }
    public void setAsuraChampion(Boolean asuraChampion) { this.asuraChampion = asuraChampion; }
    public boolean isRaiderTree() { return raiderTree != null && raiderTree; }
    public void setRaiderTree(Boolean raiderTree) { this.raiderTree = raiderTree; }
    public com.churnofages.server.camp.CampDocument.ForgeDoc getRaiderForge() { return raiderForge; }
    public void setRaiderForge(com.churnofages.server.camp.CampDocument.ForgeDoc raiderForge) { this.raiderForge = raiderForge; }
    public RaidDocument.AstraDoc getAstra() { return astra; }
    public void setAstra(RaidDocument.AstraDoc astra) { this.astra = astra; }
    public Map<String, Integer> getAttackers() { return attackers; }
    public void setAttackers(Map<String, Integer> attackers) { this.attackers = attackers; }
    public RivalCampDoc getDefender() { return defender; }
    public void setDefender(RivalCampDoc defender) { this.defender = defender; }
    public List<InputDoc> getInputs() { return inputs; }
    public void setInputs(List<InputDoc> inputs) { this.inputs = inputs; }
    public ResultDoc getResult() { return result; }
    public void setResult(ResultDoc result) { this.result = result; }
    public boolean isTookTreasure() { return tookTreasure; }
    public void setTookTreasure(boolean tookTreasure) { this.tookTreasure = tookTreasure; }
    public boolean isSeen() { return seen; }
    public void setSeen(boolean seen) { this.seen = seen; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
