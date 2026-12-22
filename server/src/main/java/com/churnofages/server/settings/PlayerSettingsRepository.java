package com.churnofages.server.settings;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface PlayerSettingsRepository extends MongoRepository<PlayerSettingsDocument, String> {
}
