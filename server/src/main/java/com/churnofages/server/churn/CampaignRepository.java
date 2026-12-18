package com.churnofages.server.churn;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface CampaignRepository extends MongoRepository<CampaignDocument, String> {

    Optional<CampaignDocument> findByPlayerId(String playerId);
}
