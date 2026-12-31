package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.server.api.RaidViews.CurrentRaidView;
import com.churnofages.server.api.RaidViews.RaidView;
import com.churnofages.server.live.LivePublisher;
import com.churnofages.server.logging.LogContext;
import com.churnofages.server.logging.LogEvent;
import com.churnofages.server.logging.RepeatedFailures;
import com.churnofages.server.raid.RaidService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Set;

/**
 * Steps every running raid on a fixed beat and pushes the battle to its player's
 * {@code /user/queue/raid}, in the same shape as {@code GET /api/raids/current}. A raid whose
 * player has no socket open is still stepped, so it finishes (and pays out) on time; the frame
 * that shows it finished is the last one pushed.
 */
@Component
public class LiveRaidFrames {

    /** Every two battle ticks (100 ms each). */
    static final long FRAME_MS = 200;

    private static final Logger log = LoggerFactory.getLogger(LiveRaidFrames.class);

    private final RaidService raids;
    private final Rules rules;
    private final LivePublisher publisher;
    private final SimpUserRegistry connected;
    private final Clock clock;
    private final RepeatedFailures failures =
            new RepeatedFailures(log, LogEvent.RAID_STEP_FAILED, LogEvent.RAID_STEP_STUCK);

    public LiveRaidFrames(RaidService raids, Rules rules, LivePublisher publisher, SimpUserRegistry connected,
                          Clock clock) {
        this.raids = raids;
        this.rules = rules;
        this.publisher = publisher;
        this.connected = connected;
        this.clock = clock;
    }

    @Scheduled(fixedRate = FRAME_MS)
    public void push() {
        Set<String> players = raids.runningFor();
        failures.keepOnly(players);
        for (String playerId : players) {
            try (var ignored = LogContext.player(playerId)) {
                try {
                    step(playerId);
                    failures.worked(playerId);
                } catch (RuntimeException e) {
                    // One raid's trouble mustn't stop the others; the next beat tries again.
                    failures.failed(playerId, clock.instant(), e);
                }
            }
        }
    }

    private void step(String playerId) {
        if (connected.getUser(playerId) == null) {
            raids.current(playerId, state -> Boolean.TRUE);
            return;
        }
        raids.current(playerId, state -> new CurrentRaidView(state.serverTime(), RaidView.of(state, rules)))
                .ifPresent(frame -> publisher.toPlayer(playerId, "raid", frame));
    }
}
