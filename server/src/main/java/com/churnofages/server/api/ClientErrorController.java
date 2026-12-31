package com.churnofages.server.api;

import com.churnofages.server.logging.LogContext;
import com.churnofages.server.logging.LogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Crashes in the player's browser, which nothing on the server would otherwise show
 * (web/src/clientErrors.ts sends them). Signed-in players only, everything cut to size, and past
 * a few a minute from one player the rest are dropped, so it can't be used to fill the log.
 * <pre>
 * POST /api/client-errors  { "kind": "error", "message": "...", "stack": "...", "page": "/" }
 * </pre>
 */
@RestController
public class ClientErrorController {

    static final int MOST_PER_MINUTE = 10;

    private static final Logger log = LoggerFactory.getLogger(ClientErrorController.class);

    public record ClientErrorRequest(String kind, String message, String stack, String page) {
    }

    private record Minute(Instant endsAt, int reports) {
    }

    private final Clock clock;
    private final Map<String, Minute> recent = new ConcurrentHashMap<>();

    public ClientErrorController(Clock clock) {
        this.clock = clock;
    }

    @PostMapping("/api/client-errors")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void report(Authentication signedIn, @RequestBody ClientErrorRequest request) {
        if (!allowed(signedIn.getName())) {
            return;
        }
        LogEvent.CLIENT_ERROR.on(log)
                .addKeyValue("kind", LogContext.clean(request.kind(), 40))
                .addKeyValue("page", LogContext.clean(request.page(), 200))
                .addKeyValue("error", LogContext.clean(request.message(), 500))
                .addKeyValue("client_stack", LogContext.clean(request.stack(), 4_000))
                .log("The game crashed or misbehaved in a player's browser");
    }

    private boolean allowed(String playerId) {
        Instant now = clock.instant();
        recent.values().removeIf(m -> !now.isBefore(m.endsAt()));
        return recent.merge(playerId, new Minute(now.plus(Duration.ofMinutes(1)), 1),
                (m, one) -> new Minute(m.endsAt(), m.reports() + 1)).reports() <= MOST_PER_MINUTE;
    }
}
