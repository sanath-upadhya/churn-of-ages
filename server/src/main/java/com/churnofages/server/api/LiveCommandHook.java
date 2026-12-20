package com.churnofages.server.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * After a signed-in player's command (any POST to the game API), asks the live clock to look at
 * them again on its next tick, because the command may have changed what's due next.
 */
@Configuration
public class LiveCommandHook implements WebMvcConfigurer, HandlerInterceptor {

    private final LivePlayerClock clock;

    public LiveCommandHook(LivePlayerClock clock) {
        this.clock = clock;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**").excludePathPatterns("/api/auth/**");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        if (!"POST".equals(request.getMethod()) || response.getStatus() >= 400) {
            return;
        }
        Authentication signedIn = SecurityContextHolder.getContext().getAuthentication();
        if (signedIn != null && signedIn.isAuthenticated() && signedIn.getName() != null) {
            clock.lookSoon(signedIn.getName());
        }
    }
}
