package com.churnofages.server.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RepeatedFailuresTest {

    private static final Instant T0 = Instant.parse("2026-12-18T00:00:00Z");

    private final Logger log = (Logger) LoggerFactory.getLogger(RepeatedFailuresTest.class);
    private final ListAppender<ILoggingEvent> lines = new ListAppender<>();
    private final RepeatedFailures failures =
            new RepeatedFailures(log, LogEvent.RAID_STEP_FAILED, LogEvent.RAID_STEP_STUCK);

    @BeforeEach
    void listen() {
        lines.start();
        log.addAppender(lines);
    }

    @AfterEach
    void stop() {
        log.detachAppender(lines);
    }

    /** Fails five times a second, as a raid's beat would, for this long. */
    private void failFor(int seconds) {
        for (int beat = 0; beat <= seconds * 5; beat++) {
            failures.failed("p1", T0.plusMillis(beat * 200L), new IllegalStateException("no database"));
        }
    }

    private List<String> events() {
        return lines.list.stream().map(l -> l.getLevel() + " " + l.getKeyValuePairs().getFirst().value).toList();
    }

    @Test
    void aShortStreakIsOneWarning() {
        failFor(59);
        assertThat(events()).containsExactly("WARN raid_step_failed");
    }

    @Test
    void aLongStreakIsAnErrorOnceAMinute() {
        failFor(125);
        assertThat(events()).containsExactly("WARN raid_step_failed", "ERROR raid_step_stuck", "ERROR raid_step_stuck");
        assertThat(lines.list.getLast().getKeyValuePairs().toString()).contains("failures=\"601\"", "failing_seconds=\"120\"");
    }

    @Test
    void workingAgainOrLeavingStartsANewStreak() {
        failFor(1);
        failures.worked("p1");
        failFor(1);
        failures.keepOnly(Set.of("p2"));
        failFor(1);
        assertThat(events()).containsOnly("WARN raid_step_failed").hasSize(3);
    }
}
