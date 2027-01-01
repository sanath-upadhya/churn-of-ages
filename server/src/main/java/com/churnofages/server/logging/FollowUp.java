package com.churnofages.server.logging;

import org.slf4j.Logger;

import java.util.Map;

/**
 * Runs a step that has to follow one already saved, such as paying out a raid saved as finished.
 * The two are separate documents with no transaction around them, so when the second fails the
 * player is left short. The caller may then treat the exception as an ordinary retry, so it is
 * logged here, where it's known what was lost, and thrown on unchanged.
 */
public final class FollowUp {

    private FollowUp() {
    }

    public static void run(Logger log, LogEvent onFailure, String step, Map<String, ?> fields, Runnable work) {
        try {
            work.run();
        } catch (RuntimeException e) {
            var line = onFailure.on(log).addKeyValue("step", step).setCause(e);
            fields.forEach(line::addKeyValue);
            line.log("Half done: the step before was saved, but {} failed", step);
            throw e;
        }
    }
}
