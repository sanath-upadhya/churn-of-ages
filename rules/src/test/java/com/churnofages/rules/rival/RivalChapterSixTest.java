package com.churnofages.rules.rival;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.chapter.ChapterRules;
import com.churnofages.rules.chapter.ChapterSpec;
import com.churnofages.rules.chapter.Chapters;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Forge;
import com.churnofages.rules.model.ForgeLine;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rival in chapter six: it digs ore, builds a forge and forges in its order, and raids with forged arms. */
class RivalChapterSixTest {

    private static final Instant T0 = Instant.parse("2026-12-22T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final ChurnRules churnRules = new ChurnRules(ChurnCatalog.standard());
    private final RivalDirector director = new RivalDirector(rules, churnRules);

    @Test
    void fromChapterSixItDigsOreAndBuildsAForgeAfterEverythingElse() {
        List<BuildStep> five = RivalPacing.standard(Difficulty.NORMAL).forChapter(5).buildOrder();
        List<BuildStep> six = RivalPacing.standard(Difficulty.NORMAL).forChapter(6).buildOrder();
        assertTrue(five.stream().noneMatch(s -> s.type() == BuildingType.ORE_PIT || s.type() == BuildingType.FORGE));
        assertEquals(List.of(BuildStep.build(BuildingType.ORE_PIT, 1), BuildStep.build(BuildingType.FORGE, 1),
                BuildStep.build(BuildingType.ORE_PIT, 2)), six.subList(six.size() - 3, six.size()));
    }

    @Test
    void eachDifficultyForgesAsFarAsItsOrderGoes() {
        assertEquals(List.of(ForgeLine.WEAPONS, ForgeLine.ARMOR), RivalPacing.standard(Difficulty.EASY).forChapter(6).forgeOrder());
        assertEquals(List.of(ForgeLine.WEAPONS, ForgeLine.ARMOR, ForgeLine.WEAPONS, ForgeLine.ARMOR),
                RivalPacing.standard(Difficulty.NORMAL).forChapter(6).forgeOrder());
        assertEquals(List.of(ForgeLine.WEAPONS, ForgeLine.ARMOR, ForgeLine.WEAPONS, ForgeLine.ARMOR, ForgeLine.WEAPONS),
                RivalPacing.standard(Difficulty.HARD).forChapter(6).forgeOrder());

        List<ForgeLine> normal = RivalPacing.NORMAL_FORGE;
        assertEquals(Optional.of(ForgeLine.WEAPONS), RivalDirector.nextForgeLine(Forge.NONE, normal));
        assertEquals(Optional.of(ForgeLine.ARMOR), RivalDirector.nextForgeLine(Forge.of(1, 0), normal));
        assertEquals(Optional.of(ForgeLine.WEAPONS), RivalDirector.nextForgeLine(Forge.of(1, 1), normal));
        assertEquals(Optional.empty(), RivalDirector.nextForgeLine(Forge.of(2, 2), normal));
        assertEquals(Optional.empty(), RivalDirector.nextForgeLine(Forge.of(1, 1), RivalPacing.EASY_FORGE));
    }

    /** An asura camp with a level 3 Sabha, a forge at {@code forgeLevel}, the given forge levels and plenty of everything. */
    private Camp asura(int forgeLevel, Forge forge) {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        Building sabha = camp.sabha();
        Map<Resource, ResourceStock> rich = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            rich.put(r, new ResourceStock(10_000, 0, T0));
        }
        return camp.withBuildings(List.of(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null),
                        new Building("f1", BuildingType.FORGE, 2, 2, forgeLevel, null)))
                .withResources(rich)
                .withArmy(Army.EMPTY.withForge(forge));
    }

    private RivalDirector.Turn turn(Camp camp, Difficulty difficulty) {
        // A build order with nothing left to do, so the turn's builder moves don't get in the way.
        RivalPacing pacing = RivalPacing.standard(difficulty).forChapter(6);
        RivalPacing forgingOnly = new RivalPacing(pacing.turnInterval(), pacing.turnJitter(), List.of(), pacing.armyFillShare(),
                pacing.minDefenseShare(), pacing.slingerShare(), pacing.maxBatch(), pacing.grainReserve(), pacing.pullMatch(),
                pacing.minWorkers(), pacing.leadCap(), pacing.maxCatchUpTurns(), pacing.raiderShare(), pacing.sprintWindow(),
                pacing.sprintMatch(), pacing.forgeOrder());
        return director.takeTurn(camp, churnRules.newChurn(T0), forgingOnly, T0, new SplittableRandom(3));
    }

    @Test
    void onceItsForgeStandsItForgesTheNextLineInItsOrder() {
        RivalDirector.Turn first = turn(asura(2, Forge.NONE), Difficulty.NORMAL);
        assertEquals(ForgeLine.WEAPONS, first.camp().army().forge().job());
        assertTrue(first.moves().stream().anyMatch(m -> m.kind() == RivalMove.Kind.FORGE_WEAPONS && m.level() == 1));

        RivalDirector.Turn third = turn(asura(2, Forge.of(1, 1)), Difficulty.NORMAL);
        assertEquals(ForgeLine.WEAPONS, third.camp().army().forge().job(), "weapons 2 comes after armour 1");
    }

    @Test
    void itWaitsForAHighEnoughForgeAndStopsWhereItsOrderEnds() {
        RivalDirector.Turn low = turn(asura(1, Forge.of(1, 1)), Difficulty.NORMAL);
        assertFalse(low.camp().army().forge().busy(), "level 2 needs a level 2 forge");
        RivalDirector.Turn easy = turn(asura(3, Forge.of(1, 1)), Difficulty.EASY);
        assertFalse(easy.camp().army().forge().busy(), "easy stops at level 1 of each");
        RivalDirector.Turn none = turn(asura(0, Forge.NONE), Difficulty.HARD);
        assertTrue(none.moves().stream().noneMatch(m -> m.kind() == RivalMove.Kind.FORGE_WEAPONS));
    }

    @Test
    void itsRaidsOnYourCampFightWithItsForgedArms() {
        ChapterRules chapter = new ChapterRules(rules, new RaidRules(rules, RaidSettings.standard()));
        ChapterSpec six = Chapters.standard().chapter(6);
        Camp rival = rules.newCamp(Faction.ASURA, T0)
                .withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, 30)).withForge(Forge.of(2, 1)));
        Camp player = rules.newCamp(Faction.DEVA, T0);
        ChapterProgress due = new ChapterProgress(6, Map.of()).withLootRaids(T0, 0);
        ChapterRules.LootRaids loot = chapter.lootRaids(six, due, rival, 1, player, T0);
        assertEquals(1, loot.raids().size());
        assertEquals(Forge.of(2, 1), loot.raids().getFirst().planned().setup().raiderForge());
    }
}
