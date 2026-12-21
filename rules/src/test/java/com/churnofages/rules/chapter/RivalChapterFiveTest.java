package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.churn.Churn;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.churn.RisenTreasure;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.AstraPower;
import com.churnofages.rules.raid.RaidInput;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rival in chapter five: it guards the treasure you don't hold harder, and Durjaya buys a second gust. */
class RivalChapterFiveTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");
    private static final Instant GEM = T0.plus(Duration.ofHours(2));
    private static final Instant TREE = GEM.plus(Duration.ofHours(1));
    private static final long SEED = 7;

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raidRules = new RaidRules(rules, RaidSettings.standard());
    private final ChapterRules chapter = new ChapterRules(rules, raidRules);
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());
    private final ChapterSpec five = Chapters.standard().chapter(5);

    private Churn churn(boolean treeRisen) {
        Churn c = churnRules.newChurn(T0).withLimit(Treasure.PARIJATA.points());
        List<RisenTreasure> risen = treeRisen
                ? List.of(new RisenTreasure(Treasure.KAUSTUBHA, GEM, 900, 600, Faction.DEVA),
                        new RisenTreasure(Treasure.PARIJATA, TREE, 900, 600, Faction.DEVA))
                : List.of(new RisenTreasure(Treasure.KAUSTUBHA, GEM, 900, 600, Faction.DEVA));
        return new Churn(c.progress(), c.limit(), c.asOf(), c.sides(), risen);
    }

    private Camp rival(int warriors) {
        return rules.newCamp(Faction.ASURA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, warriors)));
    }

    private Camp player(int guardians) {
        return rules.settle(rules.newCamp(Faction.DEVA, T0)
                .withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, guardians))), T0).camp();
    }

    /** The gem kept by the player: claimed at the altar, then locked when the tree rose. */
    private ChapterProgress gemKeptByPlayer() {
        TreasureState rose = chapter.advanceSide(five, TreasureState.NOT_RISEN, churn(false), rival(0), SEED, player(0), GEM, false).state();
        TreasureState claimed = chapter.claim(five, Treasure.KAUSTUBHA, rose, true, GEM.plusSeconds(60));
        TreasureState locked = chapter.advanceSide(five, claimed, churn(true), rival(0), SEED, player(30), TREE.plusSeconds(5), false).state();
        assertTrue(locked.won() && locked.playerHolds());
        return ChapterProgress.START.with(Treasure.KAUSTUBHA, locked);
    }

    @Test
    void whenYouKeptTheGemTheRivalGuardsTheTreeWithSeventyPercent() {
        ChapterProgress kept = gemKeptByPlayer();
        assertEquals(ChapterRules.FOCUS_GUARD_SHARE, chapter.guardShare(five, Treasure.PARIJATA, kept), 1e-9);
        assertEquals(7, chapter.guards(five, Treasure.PARIJATA, kept, rival(10)).get(UnitType.DANAVA_WARRIOR));
        assertEquals(7, chapter.altarCamp(five, Treasure.PARIJATA, kept, rival(10), TREE).army().count(UnitType.DANAVA_WARRIOR));
    }

    @Test
    void otherwiseItGuardsWithTheChaptersShare() {
        double usual = five.settings().guardShare();
        assertEquals(usual, chapter.guardShare(five, Treasure.KAUSTUBHA, ChapterProgress.START), 1e-9);
        assertEquals(usual, chapter.guardShare(five, Treasure.PARIJATA, ChapterProgress.START), 1e-9);
        assertEquals(usual, chapter.guardShare(five, Treasure.PARIJATA, null), 1e-9);
        // The gem's own altar isn't guarded harder once you kept it: it's no longer raided.
        assertEquals(usual, chapter.guardShare(five, Treasure.KAUSTUBHA, gemKeptByPlayer()), 1e-9);
    }

    private static Camp withTapas(Camp camp, double tapas) {
        Map<Resource, ResourceStock> r = new EnumMap<>(camp.resources());
        r.put(Resource.TAPAS, new ResourceStock(tapas, 0, T0));
        return camp.withResources(r);
    }

    @Test
    void fromChapterFiveDurjayaBuysASecondGustWithTapasAndNoMore() {
        Camp rich = withTapas(rival(10), 500);
        assertEquals(AstraPower.ONE, chapter.rivalAstra(4, Chapters.standard().chapter(4).settings(), rich));
        AstraPower five5 = chapter.rivalAstra(5, five.settings(), rich);
        assertEquals(ChapterRules.RIVAL_MAX_BLASTS, five5.blasts());
        assertEquals(AstraPower.TAPAS_PER_EXTRA, five5.tapasPerExtra());
        assertEquals(1, chapter.rivalAstra(5, five.settings(), withTapas(rival(10), 10)).blasts());
        // With the gem, the second gust is cheaper and recharges sooner.
        Camp gem = rules.withTreasures(rich, EnumSet.of(Treasure.KAUSTUBHA), T0);
        AstraPower withGem = chapter.rivalAstra(5, five.settings(), gem);
        assertEquals(AstraPower.TAPAS_PER_EXTRA / 2, withGem.tapasPerExtra());
        assertEquals(AstraPower.RECHARGE_TICKS / 2, withGem.rechargeTicks());
    }

    @Test
    void durjayaFiresHisSecondGustOnceItHasRechargedAndTheRivalPaysForIt() {
        RivalRaidPlanner planner = new RivalRaidPlanner(raidRules, rules.unitCatalog());
        Camp target = player(18);
        AstraPower two = new AstraPower(2, 100, 80);
        RivalRaidPlanner.Planned planned = planner.plan(SEED, target, Map.of(UnitType.DANAVA_WARRIOR, 12), 0, true,
                false, two);
        List<RaidInput> fires = planned.inputs().stream().filter(i -> i instanceof RaidInput.FireAstra).toList();
        assertEquals(2, fires.size(), "two gusts at a crowded camp");
        assertTrue(fires.get(1).tick() - fires.get(0).tick() >= 100, "the second waited for the recharge");
        assertEquals(80, planned.result().astraTapas());
    }

    @Test
    void aGuardianAtFullHealthLivesThroughOneGust() {
        RaidSettings s = RaidSettings.standard();
        assertEquals(90, s.asuraAstra().unitDamage());
        assertTrue(s.asuraAstra().unitDamage() < rules.unitCatalog().spec(UnitType.GUARDIAN).hitpoints());
    }
}
