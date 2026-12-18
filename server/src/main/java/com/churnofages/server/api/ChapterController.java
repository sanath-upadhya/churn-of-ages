package com.churnofages.server.api;

import com.churnofages.rules.Rules;
import com.churnofages.server.api.ChapterViews.ChapterView;
import com.churnofages.server.api.RaidViews.RaidView;
import com.churnofages.server.chapter.ChapterService;
import com.churnofages.server.raid.DefenseService;
import com.churnofages.server.raid.DefenseService.Replay;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;

/**
 * Chapter one's ending: where Kamadhenu stands, and the rival's raids on the player's camp.
 * <pre>
 * GET  /api/chapter                          where Kamadhenu stands, with the latest defenses
 * GET  /api/defenses/{id}/replay?tick=120    a rival raid replayed to a tick, to watch it back
 * POST /api/defenses/{id}/seen               the player has seen how it went
 * </pre>
 * Claiming happens by winning a raid (see {@link RaidController}): on the altar with
 * {@code "target": "ALTAR"}, or on the rival's camp while it holds the treasure.
 */
@RestController
public class ChapterController {

    private final ChapterService chapterService;
    private final DefenseService defenseService;
    private final Rules rules;
    private final Clock clock;

    public ChapterController(ChapterService chapterService, DefenseService defenseService, Rules rules, Clock clock) {
        this.chapterService = chapterService;
        this.defenseService = defenseService;
        this.rules = rules;
        this.clock = clock;
    }

    @GetMapping("/api/chapter")
    public ChapterView chapter(Authentication signedIn) {
        String player = signedIn.getName();
        var snapshot = chapterService.state(player);
        return ChapterView.of(snapshot, chapterService.rules().settings(), defenseService.recent(player), rules);
    }

    @GetMapping("/api/defenses/{id}/replay")
    public RaidView replay(Authentication signedIn, @PathVariable("id") String id,
                           @RequestParam(name = "tick", defaultValue = "0") long tick) {
        Replay replay = defenseService.replay(signedIn.getName(), id, tick);
        return RaidView.of(replay.doc().getId(), "REPLAY", "CAMP", clock.instant(), replay.doc().getAt(),
                replay.battle(), rules);
    }

    @PostMapping("/api/defenses/{id}/seen")
    public ChapterView seen(Authentication signedIn, @PathVariable("id") String id) {
        defenseService.markSeen(signedIn.getName(), id);
        return chapter(signedIn);
    }
}
