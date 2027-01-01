package com.churnofages.server.logging;

import org.slf4j.MDC;

/**
 * Who a log line is about. The player's account id goes on every line logged while the context is
 * open, libraries' lines included, so code that logs never adds {@code playerId} itself (the JSON
 * would hold it twice).
 */
public final class LogContext {

    public static final String PLAYER_ID = "playerId";

    private LogContext() {
    }

    /** Puts the player on this thread's log lines until closed. */
    public static MDC.MDCCloseable player(String playerId) {
        return MDC.putCloseable(PLAYER_ID, playerId);
    }

    /** Text from outside, made safe to log: one line, at most {@code max} characters. */
    public static String clean(String text, int max) {
        if (text == null) {
            return "";
        }
        String cut = text.length() > max ? text.substring(0, max) : text;
        return cut.replaceAll("\\p{Cntrl}+", " ").strip();
    }
}
