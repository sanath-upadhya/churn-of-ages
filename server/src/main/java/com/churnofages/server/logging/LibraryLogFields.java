package com.churnofages.server.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.springframework.boot.json.JsonWriter;
import org.springframework.boot.logging.structured.StructuredLoggingJsonMembersCustomizer;

import java.util.function.BiConsumer;

/**
 * Gives log lines written by libraries the same fields as the game's own, in the JSON format: an
 * {@code event} for the failures worth alerting on, and web-basics' request line
 * ({@code GET /api/state 200 12ms user=... ip=...}) taken apart into fields. Without this those
 * could only be alerted on by matching their wording. Set in application.yml
 * ({@code logging.structured.json.customizer}).
 */
public class LibraryLogFields implements StructuredLoggingJsonMembersCustomizer<ILoggingEvent> {

    static final String REQUESTS = "churnofages.requests";

    @Override
    public void customize(JsonWriter.Members<ILoggingEvent> members) {
        members.add().usingPairs(LibraryLogFields::fields);
    }

    private static void fields(ILoggingEvent line, BiConsumer<String, Object> json) {
        String logger = line.getLoggerName();
        if (logger.equals(REQUESTS)) {
            request(line, json);
            return;
        }
        if (!line.getLevel().isGreaterOrEqual(Level.WARN)) {
            return;
        }
        String event = switch (logger) {
            case "com.sanathupadhya.webbasics.ProblemDetailsAdvice" -> "unhandled_error";
            case "com.sanathupadhya.auth.AuthProblemsAdvice" -> "email_failed";
            case "org.springframework.scheduling.support.TaskUtils$LoggingErrorHandler" -> "scheduled_job_failed";
            case "org.springframework.boot.SpringApplication",
                 "org.springframework.boot.diagnostics.LoggingFailureAnalysisReporter" -> "server_start_failed";
            default -> logger.startsWith("org.springframework.boot.") && logger.endsWith("HealthIndicator")
                    ? "health_check_failed" : null;
        };
        if (event != null) {
            json.accept("event", event);
        }
    }

    /** The filter's arguments: method, path, status, milliseconds, user, address. */
    private static void request(ILoggingEvent line, BiConsumer<String, Object> json) {
        json.accept("event", "http_request");
        Object[] args = line.getArgumentArray();
        if (args == null || args.length < 6) {
            return;
        }
        json.accept("method", args[0]);
        json.accept("path", args[1]);
        json.accept("status", args[2]);
        json.accept("duration_ms", args[3]);
        if (!"-".equals(args[4])) {
            json.accept(LogContext.PLAYER_ID, args[4]);
        }
        json.accept("ip", args[5]);
    }
}
