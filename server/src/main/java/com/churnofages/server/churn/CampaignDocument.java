package com.churnofages.server.churn;

import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.rival.Difficulty;
import com.churnofages.rules.rival.RivalMove;
import com.churnofages.server.camp.CampDocument.ArmyDoc;
import com.churnofages.server.camp.CampDocument.BuildingDoc;
import com.churnofages.server.camp.CampDocument.ResourceDoc;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * A single player campaign as stored in the {@code campaigns} collection: the shared churn
 * meter and the computer-run asura rival, with its camp. Both live in one document so a rival
 * turn changes its camp and the meter together, under one version check. The chapter and where
 * each treasure stands live here too, for the same reason: a rival raid for a treasure changes the
 * rival's camp and the chapter together.
 */
@Document("campaigns")
public class CampaignDocument {

    @Id
    private String id;

    /** The player whose campaign this is: the same id as their camp's owner. */
    @Indexed(unique = true)
    private String playerId;

    private ChurnDoc churn;
    /** The asura rival. Missing on campaigns saved before the rival existed; one is made on next load. */
    private RivalDoc rival;
    private Instant createdAt;
    /** The current chapter's number. Missing on campaigns saved before chapters: they are in chapter one. */
    private Integer chapter;
    /** Where each treasure that has risen stands, keyed by treasure (KAMADHENU and so on). */
    private Map<String, TreasureDoc> treasures;
    /** When the rival next weighs a raid on the player's camp for loot; missing until a chapter has them. */
    private Instant nextLootRaidAt;
    /** The rival's loot raids so far, for their seeds. */
    private int lootRaidsLaunched;
    /**
     * Chapter one's treasure as campaigns saved it before chapters existed. Read once and moved into
     * {@link #treasures}; never written again.
     */
    private TreasureDoc kamadhenu;
    /** Halahala, the poison, in chapter three. Missing until it rises. */
    private PoisonDoc poison;

    @Version
    private Long version;

    /** The meter, in points (100 points = 1%). Sides are keyed DEVA and ASURA. */
    /**
     * The poison: its tiles in each camp as [x, y] pairs, oldest first, each side's offerings, and
     * what happened while it was out (missing on poisons stored before that was kept).
     */
    public record PoisonDoc(Instant roseAt, Instant nextSpreadAt, int spreads, List<List<Integer>> playerTiles,
                            List<List<Integer>> rivalTiles, int playerOffered, int rivalOffered, Instant containedAt,
                            List<PoisonEventDoc> events) {
    }

    /** One {@code PoisonEvent}: its kind, count and the building it reached, if any. */
    public record PoisonEventDoc(Instant at, String kind, int count, String building) {
    }

    public record ChurnDoc(double progress, double limit, Instant asOf, Map<String, SideDoc> sides,
                           List<RisenDoc> risen) {
    }

    public record SideDoc(ShiftDoc shift, double pullSinceLastTreasure, double totalPull) {
    }

    public record ShiftDoc(int workers, double pullPerHour, Instant startedAt, Instant endsAt) {
    }

    public record RisenDoc(Treasure treasure, Instant roseAt, double devaPull, double asuraPull, Faction firstRaid) {
    }

    /**
     * The rival's brain (difficulty, seed, next turn, recent moves) and its camp. The camp's
     * fields match the {@code camps} collection's, so raids can read it the same way later.
     */
    public record RivalDoc(Difficulty difficulty, long seed, Instant nextTurnAt, long turnsTaken,
                           List<MoveDoc> recentMoves, RivalCampDoc camp) {
    }

    public record RivalCampDoc(Faction faction, int mapWidth, int mapHeight, int builders, long nextBuildingNumber,
                               List<BuildingDoc> buildings, Map<String, ResourceDoc> resources, ArmyDoc army,
                               List<Treasure> treasures, List<List<Integer>> poisoned) {
    }

    /**
     * See {@code TreasureState} in the rules for what each field means. {@code holder} is null before it
     * rises. {@code finale} holds the finale's one-time moves on the amrita; null for every other treasure.
     */
    public record TreasureDoc(Instant roseAt, String holder, boolean playerWindow, Instant windowEndsAt,
                               Instant heldSince, Instant holdEndsAt, Instant nextRivalRaidAt, int rivalRaidsLaunched,
                               int rivalRaidsThisHold, Instant wonAt, FinaleDoc finale) {

    }

    /** See {@code FinaleMoves} in the rules. {@code disguise} is NOT_YET, CAUGHT or MISSED. */
    public record FinaleDoc(String disguise, Instant disguiseAt, Instant mohiniAt) {
    }

    public record MoveDoc(Instant at, RivalMove.Kind kind, BuildingType building, Integer level, UnitType unit,
                          Integer count, Integer workers) {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public ChurnDoc getChurn() { return churn; }
    public void setChurn(ChurnDoc churn) { this.churn = churn; }
    public RivalDoc getRival() { return rival; }
    public void setRival(RivalDoc rival) { this.rival = rival; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Integer getChapter() { return chapter; }
    public void setChapter(Integer chapter) { this.chapter = chapter; }
    public Map<String, TreasureDoc> getTreasures() { return treasures; }
    public void setTreasures(Map<String, TreasureDoc> treasures) { this.treasures = treasures; }
    public PoisonDoc getPoison() { return poison; }
    public void setPoison(PoisonDoc poison) { this.poison = poison; }
    public Instant getNextLootRaidAt() { return nextLootRaidAt; }
    public void setNextLootRaidAt(Instant nextLootRaidAt) { this.nextLootRaidAt = nextLootRaidAt; }
    public int getLootRaidsLaunched() { return lootRaidsLaunched; }
    public void setLootRaidsLaunched(int lootRaidsLaunched) { this.lootRaidsLaunched = lootRaidsLaunched; }
    public TreasureDoc getKamadhenu() { return kamadhenu; }
    public void setKamadhenu(TreasureDoc kamadhenu) { this.kamadhenu = kamadhenu; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
