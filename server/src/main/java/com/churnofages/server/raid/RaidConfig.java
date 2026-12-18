package com.churnofages.server.raid;

import com.churnofages.rules.Rules;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ThreadLocalRandom;

/** Raids. All the battle numbers are placeholders in {@link RaidSettings#standard()}. */
@Configuration
public class RaidConfig {

    @Bean
    public RaidSettings raidSettings() {
        return RaidSettings.standard();
    }

    @Bean
    public RaidRules raidRules(Rules rules, RaidSettings settings) {
        return new RaidRules(rules, settings);
    }

    @Bean
    public RaidSeeds raidSeeds() {
        return new RaidSeeds(() -> ThreadLocalRandom.current().nextLong());
    }
}
