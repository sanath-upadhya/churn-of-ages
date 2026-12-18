package com.churnofages.server.security;

import com.sanathupadhya.auth.AccountJwtConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sign-in comes from auth-starter (the poker app's published auth module): it serves
 * {@code /api/auth/*} (login, two-step sign-up with an emailed code, password reset) and signs
 * access tokens whose subject is the account id. Every game call needs one of those tokens as
 * {@code Authorization: Bearer ...}; the account id is the owner of the player's camp.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http, AccountJwtConverter accounts) throws Exception {
        return http
                // Tokens travel in a header, never a cookie, so there's nothing for CSRF to ride on.
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/catalog", "/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(accounts)))
                .build();
    }
}
