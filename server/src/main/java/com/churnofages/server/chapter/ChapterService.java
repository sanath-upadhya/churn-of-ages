package com.churnofages.server.chapter;

import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.chapter.ChapterRules;
import com.churnofages.rules.chapter.ChapterRules.Advance;
import com.churnofages.rules.chapter.ChapterRules.RivalRaid;
import com.churnofages.rules.chapter.ChapterSpec;
import com.churnofages.rules.chapter.Chapters;
import com.churnofages.rules.chapter.TreasureState;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.server.camp.CampService;
import com.churnofages.server.churn.ChurnService;
import com.churnofages.server.churn.ChurnService.Outcome;
import com.churnofages.server.raid.DefenseService;
import com.churnofages.server.raid.RaidDocument.Target;
import com.churnofages.server.raid.RaidRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

/**
 * The current chapter's ending: its treasure rising at the shore altar, being claimed, raided for
 * and held. Every read works out what fell due since the last one through {@link ChapterRules},
 * saves the campaign under its version check, then stores the rival's raids on the player's camp
 * and applies them to it. The player's camp holds each treasure (and gets its bonus) exactly while
 * the campaign says the player has it.
 */
@Service
public class ChapterService {

    private final ChurnService churnService;
    private final CampService campService;
    private final ChapterRules rules;
    private final Chapters chapters;
    private final RaidRules raidRules;
    private final RaidRepository raids;
    private final DefenseService defenses;

    public ChapterService(ChurnService churnService, CampService campService, ChapterRules rules, Chapters chapters,
                          RaidRules raidRules, RaidRepository raids, DefenseService defenses) {
        this.churnService = churnService;
        this.campService = campService;
        this.rules = rules;
        this.chapters = chapters;
        this.raidRules = raidRules;
        this.raids = raids;
        this.defenses = defenses;
    }

    public ChapterRules rules() {
        return rules;
    }

    /** Where the current chapter's treasure stands now, after everything that fell due since the last visit. */
    public ChapterSnapshot state(String playerId) {
        Camp player = campService.state(playerId).result().camp();
        boolean altarRaid = raids.findByActiveFor(playerId).map(d -> d.getTarget() == Target.ALTAR).orElse(false);
        Worked worked = churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            ChapterSpec chapter = chapters.chapter(progress.chapter());
            Advance a = rules.advance(chapter, progress.state(chapter.treasure()), campaign.churn(),
                    campaign.rival().camp(), campaign.rival().seed(), player, now, altarRaid);
            ChapterProgress next = progress.with(chapter.treasure(), a.state());
            boolean changed = a.changed() || !next.equals(progress);
            return new Outcome<>(campaign.rival().withCamp(a.rivalCamp()), next, changed,
                    new Worked(chapter, next, a, now));
        });
        Advance a = worked.advance();
        if (!a.raids().isEmpty()) {
            defenses.record(playerId, a.raids());
        }
        if (!a.raids().isEmpty() || !holdsAsCampaignSays(player, worked.progress())) {
            campService.change(playerId, (camp, now) -> {
                Camp after = camp;
                for (RivalRaid raid : a.raids()) {
                    after = raidRules.applyToDefender(after, raid.planned().result(), now);
                }
                return withTreasuresHeld(after, worked.progress(), now);
            });
        }
        return new ChapterSnapshot(worked.chapter(), a.state(), worked.now(),
                rules.guards(worked.chapter(), a.rivalCamp()), altarRaid);
    }

    /**
     * The player won a raid at {@code at}: on the shore altar, or on the rival's camp. If that
     * claims the current chapter's treasure, the rival loses it and the player's camp gets it,
     * with its bonus.
     *
     * @return whether the raid claimed the treasure
     */
    public boolean raidWon(String playerId, boolean onAltar, Instant at) {
        // Bring the chapter up to date first: the treasure may have risen since anyone last looked.
        ChapterSpec chapter = state(playerId).chapter();
        Treasure treasure = chapter.treasure();
        boolean claimed = churnService.changeCampaign(playerId, (campaign, now) -> {
            ChapterProgress progress = campaign.chapter();
            TreasureState before = progress.state(treasure);
            TreasureState after = rules.claim(chapter, before, onAltar, at);
            boolean changed = after != before;
            Camp rivalCamp = changed ? rules.withTreasure(campaign.rival().camp(), treasure, false, now)
                    : campaign.rival().camp();
            return new Outcome<>(campaign.rival().withCamp(rivalCamp), progress.with(treasure, after), changed, changed);
        });
        if (claimed) {
            campService.change(playerId, (camp, now) -> rules.withTreasure(camp, treasure, true, now));
        }
        return claimed;
    }

    /** The camp for a raid on the shore altar in the current chapter, guarded by the rival. */
    public Camp altarCamp(ChapterSnapshot snapshot, Camp rivalCamp, Instant now) {
        return rules.altarCamp(snapshot.chapter(), rivalCamp, now);
    }

    private static boolean holdsAsCampaignSays(Camp camp, ChapterProgress progress) {
        return progress.treasures().entrySet().stream()
                .allMatch(e -> camp.holds(e.getKey()) == e.getValue().playerHolds());
    }

    private Camp withTreasuresHeld(Camp camp, ChapterProgress progress, Instant now) {
        Camp after = camp;
        for (Map.Entry<Treasure, TreasureState> e : progress.treasures().entrySet()) {
            after = rules.withTreasure(after, e.getKey(), e.getValue().playerHolds(), now);
        }
        return after;
    }

    private record Worked(ChapterSpec chapter, ChapterProgress progress, Advance advance, Instant now) {
    }

    /**
     * Where the current chapter's treasure stands at {@code serverTime}, who guards the altar,
     * and whether the player is raiding the altar right now.
     */
    public record ChapterSnapshot(ChapterSpec chapter, TreasureState state, Instant serverTime,
                                  Map<UnitType, Integer> guards, boolean altarRaidUnderWay) {
    }
}
