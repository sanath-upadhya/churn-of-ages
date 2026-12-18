package com.churnofages.server.churn;

import com.churnofages.rules.Rules;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.rival.Difficulty;
import com.churnofages.rules.rival.RivalPacing;
import com.churnofages.rules.rival.RivalTurns;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ThreadLocalRandom;

/**
 * The computer-run rival. Its pacing numbers are all in {@link RivalPacing} (placeholders to
 * tune); this only picks the difficulty new campaigns start on.
 */
@Configuration
public class RivalConfig {

    @Bean
    public RivalTurns rivalTurns(Rules rules, ChurnRules churnRules) {
        return new RivalTurns(rules, churnRules, RivalPacing::standard);
    }

    /** Difficulty for new campaigns: EASY, NORMAL or HARD. Set with RIVAL_DIFFICULTY. */
    @Bean
    public RivalSettings rivalSettings(@Value("${game.rival.difficulty:NORMAL}") Difficulty difficulty) {
        return new RivalSettings(difficulty, () -> ThreadLocalRandom.current().nextLong());
    }
}
