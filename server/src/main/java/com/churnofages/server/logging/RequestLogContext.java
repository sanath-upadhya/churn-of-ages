package com.churnofages.server.logging;

import com.sanathupadhya.webbasics.RequestUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Puts the signed-in player on every line logged while their API call runs, its errors included, and
 * on web-basics' request line. That line is written after sign-in has been cleared away, so the
 * player is left on the request for it.
 */
@Configuration
public class RequestLogContext implements WebMvcConfigurer, HandlerInterceptor {

    private static final String PLAYER = RequestLogContext.class.getName() + ".player";

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Authentication who = SecurityContextHolder.getContext().getAuthentication();
        if (who != null && !(who instanceof AnonymousAuthenticationToken) && who.getName() != null) {
            MDC.put(LogContext.PLAYER_ID, who.getName());
            request.setAttribute(PLAYER, who.getName());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        MDC.remove(LogContext.PLAYER_ID);
    }

    /** Whom web-basics' request line names. */
    @Bean
    static RequestUserResolver requestLogPlayer() {
        return request -> (String) request.getAttribute(PLAYER);
    }
}
