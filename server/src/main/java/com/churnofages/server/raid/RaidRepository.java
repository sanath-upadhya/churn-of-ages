package com.churnofages.server.raid;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RaidRepository extends MongoRepository<RaidDocument, String> {

    Optional<RaidDocument> findByActiveFor(String playerId);

    /** Finished raids the player hasn't dismissed yet, newest first. */
    List<RaidDocument> findByPlayerIdAndStatusAndSeenFalseOrderByStartedAtDesc(String playerId,
                                                                               RaidDocument.Status status);
}
