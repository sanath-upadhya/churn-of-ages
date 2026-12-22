package com.churnofages.server.raid;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RaidRepository extends MongoRepository<RaidDocument, String> {

    Optional<RaidDocument> findByActiveFor(String playerId);

    /** Raids in one state, e.g. every raid still running after a restart. */
    List<RaidDocument> findByStatus(RaidDocument.Status status);

    /** Finished raids the player hasn't dismissed yet, newest first. */
    List<RaidDocument> findByPlayerIdAndStatusAndSeenFalseOrderByStartedAtDesc(String playerId,
                                                                               RaidDocument.Status status);

    /** The player's raids since {@code since} that have finished. */
    long countByPlayerIdAndStartedAtGreaterThanEqualAndResultIsNotNull(String playerId, Instant since);

    /** The player's raids since {@code since} that they won. */
    long countByPlayerIdAndStartedAtGreaterThanEqualAndResultVictoryTrue(String playerId, Instant since);
}
