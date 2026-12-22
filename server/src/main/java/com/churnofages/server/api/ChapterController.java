package com.churnofages.server.api;

import com.churnofages.rules.model.Tile;
import org.springframework.web.bind.annotation.RequestBody;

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
import java.util.List;

/**
 * The current chapter's ending: where its treasure stands, and the rival's raids on the player's camp.
 * <pre>
 * GET  /api/chapter                          where the chapter's treasure stands, with the latest defenses
 * GET  /api/defenses/{id}/replay?tick=120    a rival raid replayed to a tick
 * GET  /api/defenses/{id}/replay/frames      the whole replay, a frame per second of battle, to watch it back
 * POST /api/defenses/{id}/seen               the player has seen how it went
 * POST /api/chapter/offer    {"count": 1}    offerings to contain the poison, in chapter three
 * POST /api/chapter/cleanse  {"x": 0, "y": 7} cleanses one poisoned tile of the player's camp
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
        return view(player, chapterService.state(player));
    }

    /** The chapter view with the campaign's summary, which only the finished finale has. */
    private ChapterView view(String player, ChapterService.ChapterSnapshot snapshot) {
        return ChapterView.of(snapshot, defenseService.recent(player), rules, chapterService.summary(player, snapshot));
    }

    /** After the asuras win the finale: tries it again with the camp as it is, the meter back at 90%. */
    @PostMapping("/api/chapter/retry")
    public ChapterView retry(Authentication signedIn) {
        String player = signedIn.getName();
        return view(player, chapterService.retryFinale(player));
    }

    /** Once the finale is over: starts a new campaign, with a fresh camp, against a rival on the chosen difficulty. */
    @PostMapping("/api/campaign/new")
    public ChapterView newCampaign(Authentication signedIn, @RequestBody NewCampaignRequest request) {
        if (request == null || request.difficulty() == null) {
            throw new BadRequest("Pick a difficulty: EASY, NORMAL or HARD");
        }
        com.churnofages.rules.rival.Difficulty difficulty;
        try {
            difficulty = com.churnofages.rules.rival.Difficulty.valueOf(request.difficulty());
        } catch (IllegalArgumentException e) {
            throw new BadRequest("Pick a difficulty: EASY, NORMAL or HARD");
        }
        String player = signedIn.getName();
        return view(player, chapterService.startOver(player, difficulty));
    }

    public record NewCampaignRequest(String difficulty) {
    }

    @GetMapping("/api/defenses/{id}/replay")
    public RaidView replay(Authentication signedIn, @PathVariable("id") String id,
                           @RequestParam(name = "tick", defaultValue = "0") long tick) {
        Replay replay = defenseService.replay(signedIn.getName(), id, tick);
        return RaidView.of(replay.doc().getId(), "REPLAY", "CAMP", clock.instant(), replay.doc().getAt(),
                replay.battle(), rules);
    }

    /** A rival raid's whole replay in one answer: a frame every second of battle, to play back in the browser. */
    @GetMapping("/api/defenses/{id}/replay/frames")
    public ReplayFramesView replayFrames(Authentication signedIn, @PathVariable("id") String id) {
        var now = clock.instant();
        return new ReplayFramesView(REPLAY_FRAME_TICKS, defenseService.replayFrames(signedIn.getName(), id,
                REPLAY_FRAME_TICKS, (doc, battle) -> RaidView.of(doc.getId(), "REPLAY", "CAMP", now, doc.getAt(), battle, rules)));
    }

    /** Ticks between replay frames: one second of battle. */
    static final int REPLAY_FRAME_TICKS = 10;

    /** {@code everyTicks} apart, from tick 0 to the battle's end. */
    public record ReplayFramesView(int everyTicks, List<RaidView> frames) {
    }

    @PostMapping("/api/chapter/offer")
    public ChapterView offer(Authentication signedIn, @RequestBody OfferRequest request) {
        String player = signedIn.getName();
        int count = request == null || request.count() == null ? 1 : request.count();
        return ChapterView.of(chapterService.offer(player, count), defenseService.recent(player), rules);
    }

    /** The finale: calls Mohini while the asuras hold the amrita, for tapas, once. */
    @PostMapping("/api/chapter/mohini")
    public ChapterView mohini(Authentication signedIn) {
        String player = signedIn.getName();
        return ChapterView.of(chapterService.callMohini(player), defenseService.recent(player), rules);
    }

    @PostMapping("/api/chapter/cleanse")
    public ChapterView cleanse(Authentication signedIn, @RequestBody CleanseRequest request) {
        if (request == null || request.x() == null || request.y() == null) {
            throw new BadRequest("Say which tile to cleanse");
        }
        String player = signedIn.getName();
        return ChapterView.of(chapterService.cleanse(player, new Tile(request.x(), request.y())),
                defenseService.recent(player), rules);
    }

    public record OfferRequest(Integer count) {
    }

    public record CleanseRequest(Integer x, Integer y) {
    }

    @PostMapping("/api/defenses/{id}/seen")
    public ChapterView seen(Authentication signedIn, @PathVariable("id") String id) {
        defenseService.markSeen(signedIn.getName(), id);
        return chapter(signedIn);
    }
}
