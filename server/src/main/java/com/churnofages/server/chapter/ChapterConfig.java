package com.churnofages.server.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.chapter.ChapterSettings;
import com.churnofages.rules.chapter.KamadhenuRules;
import com.churnofages.rules.raid.RaidRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Chapter one's ending. All its numbers are placeholders in {@link ChapterSettings#standard()}. */
@Configuration
public class ChapterConfig {

    @Bean
    public ChapterSettings chapterSettings() {
        return ChapterSettings.standard();
    }

    @Bean
    public KamadhenuRules kamadhenuRules(Rules rules, RaidRules raidRules, ChapterSettings settings) {
        return new KamadhenuRules(rules, raidRules, settings);
    }
}
