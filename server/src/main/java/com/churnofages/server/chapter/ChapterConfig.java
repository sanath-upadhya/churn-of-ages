package com.churnofages.server.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.chapter.ChapterRules;
import com.churnofages.rules.chapter.ChapterSettings;
import com.churnofages.rules.chapter.Chapters;
import com.churnofages.rules.chapter.PoisonRules;
import com.churnofages.rules.chapter.PoisonSettings;
import com.churnofages.rules.raid.RaidRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The campaign's chapters. All their numbers are placeholders in {@link ChapterSettings#standard()}. */
@Configuration
public class ChapterConfig {

    @Bean
    public Chapters chapters() {
        return Chapters.standard();
    }

    @Bean
    public PoisonRules poisonRules() {
        return new PoisonRules(PoisonSettings.standard());
    }

    @Bean
    public ChapterRules chapterRules(Rules rules, RaidRules raidRules) {
        return new ChapterRules(rules, raidRules);
    }
}
