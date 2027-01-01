package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.rules.model.Faction;
import com.churnofages.server.api.ChapterViews.ChapterView;
import com.churnofages.server.api.ChurnViews.ChurnStateView;
import com.churnofages.server.api.ChurnViews.ChurnView;
import com.churnofages.server.api.ChurnViews.SideView;
import com.churnofages.server.api.ChurnViews.TreasureView;
import com.churnofages.server.api.RivalViews.RivalView;
import com.churnofages.server.api.Views.BatchView;
import com.churnofages.server.api.Views.BuildingView;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.chapter.ChapterService;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.churn.ChurnService.ChurnSnapshot;
import com.churnofages.server.live.LivePublisher;
import com.churnofages.server.logging.LogContext;
import com.churnofages.server.logging.LogEvent;
import com.churnofages.server.logging.RepeatedFailures;
import com.churnofages.server.raid.DefenseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The server's own clock for each player with a live socket open. Nothing in the game ticks on the
 * server: everything is settled when it's read. So for each connected player this keeps the next
 * moment anything is due (a build or training batch finishing, a shift ending, the meter reaching
 * a treasure, the rival's next turn, a chapter event), and at that moment reads the player's state
 * the way the REST API does and pushes it:
 * <ul>
 *   <li>{@code /user/queue/churn}: the meter with the camp ({@code GET /api/churn}'s shape)</li>
 *   <li>{@code /user/queue/rival}: the rival ({@code GET /api/rival})</li>
 *   <li>{@code /user/queue/chapter}: the chapter ({@code GET /api/chapter})</li>
 * </ul>
 * A command over REST can change what's due (a new build, a shift), so after one the player is
 * looked at again on the next tick ({@link #lookSoon}). It reads at least once a minute as a safety
 * net, and players without a socket get nothing scheduled.
 */
@Component
public class LivePlayerClock {

    /** Longest gap between reads for a connected player. */
    static final Duration SAFETY_SWEEP = Duration.ofSeconds(60);

    private static final Logger log = LoggerFactory.getLogger(LivePlayerClock.class);
    private static final double MS_PER_HOUR = 3_600_000.0;

    private final ChurnService churnService;
    private final CampService campService;
    private final ChapterService chapterService;
    private final DefenseService defenseService;
    private final Rules rules;
    private final LivePublisher publisher;
    private final SimpUserRegistry connected;
    private final Clock clock;
    private final RepeatedFailures failures =
            new RepeatedFailures(log, LogEvent.LIVE_PUSH_FAILED, LogEvent.LIVE_PUSH_STUCK);
    private final Map<String, Instant> nextDue = new ConcurrentHashMap<>();

    public LivePlayerClock(ChurnService churnService, CampService campService, ChapterService chapterService,
                           DefenseService defenseService, Rules rules, LivePublisher publisher,
                           SimpUserRegistry connected, Clock clock) {
        this.churnService = churnService;
        this.campService = campService;
        this.chapterService = chapterService;
        this.defenseService = defenseService;
        this.rules = rules;
        this.publisher = publisher;
        this.connected = connected;
        this.clock = clock;
    }

    /** Checks once a second which connected players have something due, and pushes to them. */
    @Scheduled(fixedDelay = 1_000)
    public void tick() {
        Set<String> players = connected.getUsers().stream().map(SimpUser::getName).collect(Collectors.toSet());
        nextDue.keySet().retainAll(players);
        failures.keepOnly(players);
        Instant now = clock.instant();
        for (String playerId : players) {
            Instant due = nextDue.get(playerId);
            if (due == null || !now.isBefore(due)) {
                try (var ignored = LogContext.player(playerId)) {
                    wake(playerId);
                }
            }
        }
    }

    /** Looks at the player again on the next tick, after something they did may have changed what's due. */
    public void lookSoon(String playerId) {
        nextDue.computeIfPresent(playerId, (id, due) -> Instant.MIN);
    }

    /** Reads the player's state now, pushes it, and works out when to look again. */
    void wake(String playerId) {
        Instant now = clock.instant();
        try {
            ChurnSnapshot snapshot = churnService.state(playerId);
            ChurnStateView churn = ChurnController.view(snapshot, churnService, campService);
            RivalView rival = RivalView.of(snapshot.rival(), snapshot.result().churn(), rules, snapshot.serverTime());
            var chapterState = chapterService.state(playerId);
            ChapterView chapter = ChapterView.of(chapterState, defenseService.recent(playerId), rules,
                    chapterService.summary(playerId, chapterState));
            publisher.toPlayer(playerId, "churn", churn);
            publisher.toPlayer(playerId, "rival", rival);
            publisher.toPlayer(playerId, "chapter", chapter);
            nextDue.put(playerId, nextLook(now, churn, rival, chapter));
            failures.worked(playerId);
        } catch (RuntimeException e) {
            // Try again on the next tick but one, rather than every second.
            failures.failed(playerId, now, e);
            nextDue.put(playerId, now.plusSeconds(5));
        }
    }

    /** The earliest future moment any of these views says something changes, but at most a minute away. */
    static Instant nextLook(Instant now, ChurnStateView churn, RivalView rival, ChapterView chapter) {
        List<Instant> due = new ArrayList<>();
        var camp = churn.state().camp();
        camp.buildings().stream().map(BuildingView::upgradeFinishesAt).forEach(due::add);
        camp.army().queue().stream().map(BatchView::nextUnitAt).forEach(due::add);
        churn.churn().sides().values().stream().map(SideView::shiftEndsAt).forEach(due::add);
        due.add(treasureRisesAt(churn.churn(), now));
        due.add(rival.nextTurnAt());
        Stream.of(chapter.windowEndsAt(), chapter.holdEndsAt(), chapter.nextRivalRaidAt()).forEach(due::add);
        if (chapter.poison() != null) {
            due.add(chapter.poison().nextSpreadAt());
        }
        // A raid the watchtower sees lands then; a raid not yet in sight shows up on the next sweep,
        // well inside the tower's two to six minutes.
        if (chapter.raidWarning() != null) {
            due.add(chapter.raidWarning().at());
        }
        Instant latest = now.plus(SAFETY_SWEEP);
        return due.stream()
                .filter(Objects::nonNull)
                .filter(t -> t.isAfter(now))
                .min(Comparator.naturalOrder())
                .filter(t -> t.isBefore(latest))
                .orElse(latest);
    }

    /**
     * When the meter reaches the next treasure at the current pull, or null when nothing is pulling.
     * Runs the meter forward shift by shift, as the browser does to draw it.
     */
    static Instant treasureRisesAt(ChurnView churn, Instant now) {
        TreasureView next = churn.treasures().stream().filter(t -> t.roseAt() == null).findFirst().orElse(null);
        if (next == null) {
            return null;
        }
        double goal = Math.min(next.points(), churn.limit());
        double progress = churn.progress();
        long t = churn.asOf().toEpochMilli();
        List<SideView> shifts = Stream.of(Faction.values())
                .map(f -> churn.sides().get(f))
                .filter(s -> s != null && s.shiftEndsAt() != null && s.pullPerHour() > 0)
                .toList();
        while (progress < goal) {
            long at = t;
            List<SideView> active = shifts.stream().filter(s -> s.shiftEndsAt().toEpochMilli() > at).toList();
            if (active.isEmpty()) {
                return null;
            }
            double perHour = active.stream().mapToDouble(SideView::pullPerHour).sum();
            long until = active.stream().mapToLong(s -> s.shiftEndsAt().toEpochMilli()).min().orElseThrow();
            double reach = progress + perHour * (until - t) / MS_PER_HOUR;
            if (reach >= goal) {
                long ms = (long) Math.ceil((goal - progress) / perHour * MS_PER_HOUR);
                return Instant.ofEpochMilli(t + ms);
            }
            progress = reach;
            t = until;
        }
        Instant reached = Instant.ofEpochMilli(t);
        return reached.isAfter(now) ? reached : null;
    }
}
