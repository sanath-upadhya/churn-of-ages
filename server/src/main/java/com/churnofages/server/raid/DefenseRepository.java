package com.churnofages.server.raid;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DefenseRepository extends MongoRepository<DefenseDocument, String> {

    /** The player's latest defenses, newest first. */
    List<DefenseDocument> findTop10ByPlayerIdOrderByAtDesc(String playerId);

    Optional<DefenseDocument> findByIdAndPlayerId(String id, String playerId);

    /** The player's latest defenses since {@code since}, newest first. */
    List<DefenseDocument> findTop10ByPlayerIdAndAtGreaterThanEqualOrderByAtDesc(String playerId, Instant since);

    /** The rival's raids on the player's camp since {@code since}. */
    long countByPlayerIdAndAtGreaterThanEqual(String playerId, Instant since);

    /** The rival's raids since {@code since} that the player's camp held off. */
    long countByPlayerIdAndAtGreaterThanEqualAndResultVictoryFalse(String playerId, Instant since);
}
