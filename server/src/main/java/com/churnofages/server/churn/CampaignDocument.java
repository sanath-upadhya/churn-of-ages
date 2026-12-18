package com.churnofages.server.churn;

import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Faction;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * A single player campaign as stored in the {@code campaigns} collection. For now it holds
 * the shared churn meter; the rival camp's id, the chapter and treasure holders come with
 * the rival and Kamadhenu work.
 */
@Document("campaigns")
public class CampaignDocument {

    @Id
    private String id;

    /** The player whose campaign this is: the same id as their camp's owner. */
    @Indexed(unique = true)
    private String playerId;

    private ChurnDoc churn;
    private Instant createdAt;

    @Version
    private Long version;

    /** The meter, in points (100 points = 1%). Sides are keyed DEVA and ASURA. */
    public record ChurnDoc(double progress, double limit, Instant asOf, Map<String, SideDoc> sides,
                           List<RisenDoc> risen) {
    }

    public record SideDoc(ShiftDoc shift, double pullSinceLastTreasure, double totalPull) {
    }

    public record ShiftDoc(int workers, double pullPerHour, Instant startedAt, Instant endsAt) {
    }

    public record RisenDoc(Treasure treasure, Instant roseAt, double devaPull, double asuraPull, Faction firstRaid) {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }
    public ChurnDoc getChurn() { return churn; }
    public void setChurn(ChurnDoc churn) { this.churn = churn; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
