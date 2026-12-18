package com.churnofages.server.chapter;

import com.churnofages.rules.chapter.KamadhenuRules;
import com.churnofages.rules.chapter.KamadhenuRules.Advance;
import com.churnofages.rules.chapter.KamadhenuRules.RivalRaid;
import com.churnofages.rules.chapter.KamadhenuState;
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
 * Chapter one's ending: Kamadhenu rising at the shore altar, being claimed, raided for and held.
 * Every read works out what fell due since the last one through {@link KamadhenuRules}, saves
 * the campaign under its version check, then stores the rival's raids on the player's camp and
 * applies them to it. The player's camp holds Kamadhenu (and gets its grain bonus) exactly
 * while the chapter says the player has it.
 */
@Service
public class ChapterService {

    private final ChurnService churnService;
    private final CampService campService;
    private final KamadhenuRules rules;
    private final RaidRules raidRules;
    private final RaidRepository raids;
    private final DefenseService defenses;

    public ChapterService(ChurnService churnService, CampService campService, KamadhenuRules rules,
                          RaidRules raidRules, RaidRepository raids, DefenseService defenses) {
        this.churnService = churnService;
        this.campService = campService;
        this.rules = rules;
        this.raidRules = raidRules;
        this.raids = raids;
        this.defenses = defenses;
    }

    public KamadhenuRules rules() {
        return rules;
    }

    /** Where Kamadhenu stands now, after everything that fell due since the last visit. */
    public ChapterSnapshot state(String playerId) {
        Camp player = campService.state(playerId).result().camp();
        boolean altarRaid = raids.findByActiveFor(playerId).map(d -> d.getTarget() == Target.ALTAR).orElse(false);
        Worked worked = churnService.changeCampaign(playerId, (campaign, now) -> {
            Advance a = rules.advance(campaign.kamadhenu(), campaign.churn(), campaign.rival().camp(),
                    campaign.rival().seed(), player, now, altarRaid);
            return new Outcome<>(campaign.rival().withCamp(a.rivalCamp()), a.state(), a.changed(), new Worked(a, now));
        });
        Advance a = worked.advance();
        if (!a.raids().isEmpty()) {
            defenses.record(playerId, a.raids());
        }
        boolean holds = a.state().playerHolds();
        if (!a.raids().isEmpty() || player.holds(Treasure.KAMADHENU) != holds) {
            campService.change(playerId, (camp, now) -> {
                Camp after = camp;
                for (RivalRaid raid : a.raids()) {
                    after = raidRules.applyToDefender(after, raid.planned().result(), now);
                }
                return rules.withKamadhenu(after, holds, now);
            });
        }
        return new ChapterSnapshot(a.state(), worked.now(), rules.guards(a.rivalCamp()), altarRaid);
    }

    /**
     * The player won a raid at {@code at}: on the shore altar, or on the rival's camp. If that
     * claims Kamadhenu, the rival loses it and the player's camp gets it, with its grain bonus.
     *
     * @return whether the raid claimed Kamadhenu
     */
    public boolean raidWon(String playerId, boolean onAltar, Instant at) {
        // Bring the chapter up to date first: Kamadhenu may have risen since anyone last looked.
        state(playerId);
        boolean claimed = churnService.changeCampaign(playerId, (campaign, now) -> {
            KamadhenuState before = campaign.kamadhenu();
            KamadhenuState after = rules.claim(before, onAltar, at);
            boolean changed = after != before;
            Camp rivalCamp = changed ? rules.withKamadhenu(campaign.rival().camp(), false, now)
                    : campaign.rival().camp();
            return new Outcome<>(campaign.rival().withCamp(rivalCamp), after, changed, changed);
        });
        if (claimed) {
            campService.change(playerId, (camp, now) -> rules.withKamadhenu(camp, true, now));
        }
        return claimed;
    }

    private record Worked(Advance advance, Instant now) {
    }

    /**
     * Where Kamadhenu stands at {@code serverTime}, who guards the altar, and whether the player
     * is raiding the altar right now.
     */
    public record ChapterSnapshot(KamadhenuState state, Instant serverTime, Map<UnitType, Integer> guards,
                                  boolean altarRaidUnderWay) {
    }
}
