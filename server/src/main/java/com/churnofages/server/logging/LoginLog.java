package com.churnofages.server.logging;

import com.sanathupadhya.auth.LoginAttemptEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Logs how each sign-in attempt went, by account id and address; never the name or email typed. */
@Component
public class LoginLog {

    private static final Logger log = LoggerFactory.getLogger(LoginLog.class);

    @EventListener
    public void attempted(LoginAttemptEvent attempt) {
        LogEvent event = switch (attempt.outcome()) {
            case SUCCESS -> LogEvent.LOGIN_SUCCEEDED;
            case LOCKED, RATE_LIMITED -> LogEvent.LOGIN_BLOCKED;
            default -> LogEvent.LOGIN_FAILED;
        };
        if (attempt.accountId() == null) {
            write(event, attempt);
            return;
        }
        try (var ignored = LogContext.player(attempt.accountId())) {
            write(event, attempt);
        }
    }

    private static void write(LogEvent event, LoginAttemptEvent attempt) {
        event.on(log)
                .addKeyValue("outcome", attempt.outcome().tag())
                .addKeyValue("ip", attempt.ip())
                .log("Sign-in attempt: {}", attempt.outcome().tag());
    }
}
