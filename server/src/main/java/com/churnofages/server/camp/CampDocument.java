package com.churnofages.server.camp;

import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.UnitType;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** A camp as stored in the {@code camps} collection. */
@Document("camps")
public class CampDocument {

    @Id
    private String id;

    /** The player who owns the camp. Later, rival camps will have their own owner ids. */
    @Indexed(unique = true)
    private String ownerId;

    private Faction faction;
    private int mapWidth;
    private int mapHeight;
    private int builders;
    private long nextBuildingNumber;
    private List<BuildingDoc> buildings;
    /** Keyed by resource name: GRAIN, TIMBER. */
    private Map<String, ResourceDoc> resources;
    private Instant createdAt;
    /** Trained units and the training queue. Missing on camps saved before training existed. */
    private ArmyDoc army;
    /** Treasures the camp holds, such as Kamadhenu. Missing on camps saved before treasures existed. */
    private List<Treasure> treasures;
    /** Tiles Halahala's poison covers, as [x, y] pairs. Missing on camps saved before the poison. */
    private List<List<Integer>> poisoned;

    /** Stops a rival turn and a player command from overwriting each other. */
    @Version
    private Long version;

    /** job: the shared builder job this build is part of (a run of walls), or null; absent in older saves. */
    public record BuildingDoc(String id, BuildingType type, int x, int y, int level, Instant upgradeFinishesAt, String job) {
    }

    public record ResourceDoc(double amount, double ratePerHour, Instant asOf) {
    }

    /** Units keyed by unit type name: GUARDIAN, SKY_ARCHER. */
    public record ArmyDoc(Map<String, Integer> units, List<BatchDoc> queue, long nextBatchNumber, ForgeDoc forge) {
    }

    /** What the camp's forge has done (chapter six); null for camps saved before it. */
    public record ForgeDoc(int weapons, int armor, com.churnofages.rules.model.ForgeLine job, Instant jobFinishesAt) {
    }

    public record BatchDoc(String id, UnitType type, int count, int delivered, Instant startsAt, Instant finishesAt) {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }
    public Faction getFaction() { return faction; }
    public void setFaction(Faction faction) { this.faction = faction; }
    public int getMapWidth() { return mapWidth; }
    public void setMapWidth(int mapWidth) { this.mapWidth = mapWidth; }
    public int getMapHeight() { return mapHeight; }
    public void setMapHeight(int mapHeight) { this.mapHeight = mapHeight; }
    public int getBuilders() { return builders; }
    public void setBuilders(int builders) { this.builders = builders; }
    public long getNextBuildingNumber() { return nextBuildingNumber; }
    public void setNextBuildingNumber(long nextBuildingNumber) { this.nextBuildingNumber = nextBuildingNumber; }
    public List<BuildingDoc> getBuildings() { return buildings; }
    public void setBuildings(List<BuildingDoc> buildings) { this.buildings = buildings; }
    public Map<String, ResourceDoc> getResources() { return resources; }
    public void setResources(Map<String, ResourceDoc> resources) { this.resources = resources; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public ArmyDoc getArmy() { return army; }
    public void setArmy(ArmyDoc army) { this.army = army; }
    public List<List<Integer>> getPoisoned() { return poisoned; }
    public void setPoisoned(List<List<Integer>> poisoned) { this.poisoned = poisoned; }
    public List<Treasure> getTreasures() { return treasures; }
    public void setTreasures(List<Treasure> treasures) { this.treasures = treasures; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
