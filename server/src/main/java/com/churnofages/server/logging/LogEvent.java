package com.churnofages.server.logging;

import org.slf4j.Logger;
import org.slf4j.event.Level;
import org.slf4j.spi.LoggingEventBuilder;

import java.util.Locale;

/**
 * Every named thing the server logs, with the level it is always logged at. Alerts key on the
 * {@code event} field these write ({@link #id}), so renaming one breaks the alerts built on it;
 * the wording of the message is free to change. docs/logging.md lists them all (a test checks that).
 *
 * <ul>
 *   <li>ERROR: something is broken or a player lost something. Each one deserves a look.</li>
 *   <li>WARN: something failed but was retried, refused or got by. Worth a look when it keeps happening.</li>
 *   <li>INFO: the game working as it should.</li>
 * </ul>
 */
public enum LogEvent {

    // Something a player paid for or won didn't reach them. Nothing retries these.
    RAID_PAYOUT_FAILED(Level.ERROR),
    RIVAL_RAID_APPLY_FAILED(Level.ERROR),
    PAID_WITHOUT_EFFECT(Level.ERROR),
    GRAIN_REFUND_FAILED(Level.ERROR),
    CAMPAIGN_RESTART_INCOMPLETE(Level.ERROR),

    // The server's own beats: WARN on the first failure, ERROR once it has lasted a minute.
    RAID_STEP_FAILED(Level.WARN),
    RAID_STEP_STUCK(Level.ERROR),
    LIVE_PUSH_FAILED(Level.WARN),
    LIVE_PUSH_STUCK(Level.ERROR),

    // The live socket.
    SOCKET_ERROR(Level.ERROR),
    SOCKET_REFUSED(Level.INFO),
    SOCKET_OPENED(Level.INFO),
    SOCKET_CLOSED(Level.INFO),

    // Requests the game turned down.
    SAVE_CONFLICT(Level.WARN),
    COMMAND_REFUSED(Level.INFO),
    BAD_REQUEST(Level.INFO),

    // Sign-in.
    LOGIN_BLOCKED(Level.WARN),
    LOGIN_FAILED(Level.INFO),
    LOGIN_SUCCEEDED(Level.INFO),

    /** A crash in a player's browser. Never ERROR: the browser writes it, so it can't be trusted that far. */
    CLIENT_ERROR(Level.WARN),

    // The game going about its business; alerts can watch for these stopping.
    SERVER_STARTED(Level.INFO),
    SERVER_STOPPING(Level.INFO),
    RAIDS_RESUMED(Level.INFO),
    CAMP_CREATED(Level.INFO),
    CAMPAIGN_CREATED(Level.INFO),
    CAMPAIGN_RESTARTED(Level.INFO),
    CHAPTER_ADVANCED(Level.INFO),
    TREASURE_CLAIMED(Level.INFO),
    RAID_STARTED(Level.INFO),
    RAID_FINISHED(Level.INFO),
    RIVAL_RAIDS_PLAYED(Level.INFO);

    private final Level level;

    LogEvent(Level level) {
        this.level = level;
    }

    /** The value of the {@code event} field, for example {@code raid_payout_failed}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Level level() {
        return level;
    }

    /** Starts a log line for this event, at its level. Add fields, then call {@code log(message)}. */
    public LoggingEventBuilder on(Logger log) {
        return log.atLevel(level).addKeyValue("event", id());
    }
}
