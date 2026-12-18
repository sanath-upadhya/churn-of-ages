package com.churnofages.server.churn;

import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChurnConfig {

    @Bean
    public ChurnCatalog churnCatalog() {
        return ChurnCatalog.standard();
    }

    @Bean
    public ChurnRules churnRules(ChurnCatalog catalog) {
        return new ChurnRules(catalog);
    }
}
