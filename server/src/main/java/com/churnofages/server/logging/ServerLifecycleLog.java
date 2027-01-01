package com.churnofages.server.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Marks each start and orderly stop, so restarts can be counted: a start with no stop before it was a crash. */
@Component
public class ServerLifecycleLog {

    private static final Logger log = LoggerFactory.getLogger(ServerLifecycleLog.class);

    @EventListener
    public void started(ApplicationReadyEvent ready) {
        LogEvent.SERVER_STARTED.on(log)
                .addKeyValue("duration_ms", ready.getTimeTaken().toMillis())
                .log("The game server is ready");
    }

    @EventListener
    public void stopping(ContextClosedEvent closed) {
        // Child contexts close too; only the application's own counts.
        if (closed.getApplicationContext().getParent() == null) {
            LogEvent.SERVER_STOPPING.on(log).log("The game server is stopping");
        }
    }
}
