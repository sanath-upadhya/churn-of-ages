package com.churnofages.server.logging;

import org.slf4j.Logger;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logs failures of a job that runs again and again for each player (up to five times a second),
 * without flooding the log: the first failure of a streak at once, then one line a minute while it
 * goes on. The first is a blip until proven otherwise; the later ones use the {@code stuck} event.
 */
public final class RepeatedFailures {

    static final Duration REPEAT_EVERY = Duration.ofMinutes(1);

    private record Streak(Instant since, Instant lastLogged, long failures) {
    }

    private final Logger log;
    private final LogEvent first;
    private final LogEvent stuck;
    private final Map<String, Streak> streaks = new ConcurrentHashMap<>();

    public RepeatedFailures(Logger log, LogEvent first, LogEvent stuck) {
        this.log = log;
        this.first = first;
        this.stuck = stuck;
    }

    /** The job failed for this player. Call it with the player's {@link LogContext} open. */
    public void failed(String playerId, Instant now, RuntimeException e) {
        Streak before = streaks.get(playerId);
        if (before == null) {
            streaks.put(playerId, new Streak(now, now, 1));
            first.on(log).setCause(e).log("Failed for this player; trying again");
            return;
        }
        long failures = before.failures() + 1;
        boolean due = !now.isBefore(before.lastLogged().plus(REPEAT_EVERY));
        streaks.put(playerId, new Streak(before.since(), due ? now : before.lastLogged(), failures));
        if (due) {
            stuck.on(log)
                    .addKeyValue("failures", failures)
                    .addKeyValue("failing_seconds", Duration.between(before.since(), now).toSeconds())
                    .setCause(e)
                    .log("Still failing for this player");
        }
    }

    /** The job worked for this player, so the next failure starts a new streak. */
    public void worked(String playerId) {
        streaks.remove(playerId);
    }

    /** Forgets players the job no longer runs for. */
    public void keepOnly(Set<String> playerIds) {
        streaks.keySet().retainAll(playerIds);
    }
}
