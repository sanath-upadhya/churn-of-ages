package com.churnofages.server.raid;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface DefenseRepository extends MongoRepository<DefenseDocument, String> {

    /** The player's latest defenses, newest first. */
    List<DefenseDocument> findTop10ByPlayerIdOrderByAtDesc(String playerId);

    Optional<DefenseDocument> findByIdAndPlayerId(String id, String playerId);
}
