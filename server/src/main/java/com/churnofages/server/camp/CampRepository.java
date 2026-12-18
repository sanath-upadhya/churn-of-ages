package com.churnofages.server.camp;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface CampRepository extends MongoRepository<CampDocument, String> {

    Optional<CampDocument> findByOwnerId(String ownerId);
}
