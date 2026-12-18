package com.churnofages.server.config;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class GameConfig {

    /** Millisecond ticks, because MongoDB stores times to the millisecond. */
    @Bean
    public Clock clock() {
        return Clock.tick(Clock.systemUTC(), Duration.ofMillis(1));
    }

    @Bean
    public BuildingCatalog buildingCatalog() {
        return BuildingCatalog.standard();
    }

    @Bean
    public UnitCatalog unitCatalog() {
        return UnitCatalog.standard();
    }

    @Bean
    public Rules rules(BuildingCatalog catalog, UnitCatalog unitCatalog) {
        return new Rules(catalog, unitCatalog);
    }
}
