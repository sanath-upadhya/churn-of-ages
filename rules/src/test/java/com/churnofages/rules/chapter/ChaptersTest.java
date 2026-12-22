package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.churn.ChurnCatalog;
import com.churnofages.rules.churn.ChurnRules;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChaptersTest {

    @Test
    void chapterOneEndsOnKamadhenu() {
        Chapters chapters = Chapters.standard();
        assertEquals(Treasure.KAMADHENU, chapters.first().treasure());
        assertEquals(1, chapters.first().number());
        assertEquals(chapters.first(), chapters.endingOn(Treasure.KAMADHENU).orElseThrow());
    }

    @Test
    void aNumberPastTheLastChapterGivesTheLastOne() {
        Chapters chapters = Chapters.standard();
        ChapterSpec last = chapters.all().get(chapters.all().size() - 1);
        assertEquals(last, chapters.chapter(99));
        assertTrue(chapters.next(last).isEmpty());
        assertEquals(chapters.first(), chapters.chapter(0));
    }

    @Test
    void chaptersMustComeInOrderUpTheMeter() {
        ChapterSettings s = ChapterSettings.standard();
        assertThrows(IllegalArgumentException.class, () -> new Chapters(List.of(
                new ChapterSpec(1, "a", Treasure.UCHCHAIHSHRAVAS, 1, s), new ChapterSpec(2, "b", Treasure.KAMADHENU, 1, s))));
        assertThrows(IllegalArgumentException.class, () -> new Chapters(List.of(new ChapterSpec(2, "a", Treasure.KAMADHENU, 1, s))));
    }

    @Test
    void chapterTwoEndsOnTheHorseWithASecondBuilder() {
        Chapters chapters = Chapters.standard();
        ChapterSpec two = chapters.next(chapters.first()).orElseThrow();
        assertEquals(2, two.number());
        assertEquals(Treasure.UCHCHAIHSHRAVAS, two.treasure());
        assertEquals(2, two.builders());
        assertEquals(1, chapters.first().builders());
    }

    @Test
    void chapterThreeEndsOnThePoisonWithTwoBuilders() {
        Chapters chapters = Chapters.standard();
        ChapterSpec three = chapters.next(chapters.chapter(2)).orElseThrow();
        assertEquals(3, three.number());
        assertEquals(Treasure.HALAHALA, three.treasure());
        assertTrue(three.endsOnEvent());
        assertFalse(chapters.chapter(2).endsOnEvent());
        assertEquals(2, three.builders());
        assertEquals(three, chapters.endingOn(Treasure.HALAHALA).orElseThrow());
    }

    @Test
    void chapterFourEndsOnAiravataHeldToTheEnd() {
        Chapters chapters = Chapters.standard();
        ChapterSpec four = chapters.next(chapters.chapter(3)).orElseThrow();
        assertEquals(4, four.number());
        assertEquals(Treasure.AIRAVATA, four.treasure());
        assertFalse(four.endsOnEvent());
        assertEquals(2, four.builders());
        assertTrue(four.settings().asuraChampion());
        assertEquals(0, four.settings().snares());
        assertEquals(java.time.Duration.ofMinutes(25), four.settings().lootRaidInterval());
        assertEquals(four, chapters.endingOn(Treasure.AIRAVATA).orElseThrow());
    }

    @Test
    void enteringChapterFourRunsTheMeterOnToAiravata() {
        Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
        ChapterRules chapterRules = new ChapterRules(rules, new RaidRules(rules, RaidSettings.standard()));
        var churn = new ChurnRules(ChurnCatalog.standard()).newChurn(Instant.parse("2026-12-21T00:00:00Z"));
        assertEquals(Treasure.AIRAVATA.points(), chapterRules.churnFor(Chapters.standard().chapter(4), churn).limit());
    }

    @Test
    void chapterSixEndsOnTheKalpavrikshaHeldToTheEnd() {
        Chapters chapters = Chapters.standard();
        ChapterSpec six = chapters.next(chapters.chapter(5)).orElseThrow();
        assertEquals(6, six.number());
        assertEquals("The wish-granting tree", six.title());
        assertEquals(Treasure.KALPAVRIKSHA, six.treasure());
        assertTrue(six.side().isEmpty());
        assertFalse(six.endsOnEvent());
        assertEquals(2, six.builders());
        assertTrue(six.settings().asuraChampion());
        assertFalse(six.settings().stockade());
        assertEquals(java.time.Duration.ofMinutes(45), six.settings().holdToWin());
        assertEquals(java.time.Duration.ofMinutes(25), six.settings().lootRaidInterval());
        assertEquals(six, chapters.endingOn(Treasure.KALPAVRIKSHA).orElseThrow());
        assertEquals(7, chapters.next(six).orElseThrow().number());
    }

    @Test
    void theFinaleEndsOnTheAmritaHeldToTheEnd() {
        Chapters chapters = Chapters.standard();
        ChapterSpec seven = chapters.next(chapters.chapter(6)).orElseThrow();
        assertEquals(7, seven.number());
        assertEquals("The amrita", seven.title());
        assertEquals(Treasure.AMRITA, seven.treasure());
        assertFalse(Treasure.AMRITA.isEvent());
        assertFalse(seven.endsOnEvent());
        assertTrue(seven.side().isEmpty());
        assertEquals(2, seven.builders());
        assertTrue(seven.settings().asuraChampion());
        assertEquals(java.time.Duration.ofMinutes(8), seven.settings().rivalRaidInterval());
        assertEquals(0.6, seven.settings().guardShare(), 1e-9);
        assertEquals(1.1, seven.settings().rivalRaidMargin(), 1e-9);
        assertEquals(seven, chapters.endingOn(Treasure.AMRITA).orElseThrow());
        assertTrue(chapters.next(seven).isEmpty(), "the finale is the last chapter");
    }

    @Test
    void enteringTheFinaleRunsTheMeterToTheEnd() {
        Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
        ChapterRules chapterRules = new ChapterRules(rules, new RaidRules(rules, RaidSettings.standard()));
        var churn = new ChurnRules(ChurnCatalog.standard()).newChurn(Instant.parse("2026-12-22T00:00:00Z"));
        assertEquals(ChurnCatalog.METER_FULL, chapterRules.churnFor(Chapters.standard().chapter(7), churn).limit());
    }

    @Test
    void enteringChapterSixRunsTheMeterOnToTheKalpavriksha() {
        Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
        ChapterRules chapterRules = new ChapterRules(rules, new RaidRules(rules, RaidSettings.standard()));
        var churn = new ChurnRules(ChurnCatalog.standard()).newChurn(Instant.parse("2026-12-22T00:00:00Z"));
        assertEquals(9_000, chapterRules.churnFor(Chapters.standard().chapter(6), churn).limit());
    }

    @Test
    void enteringChapterThreeRunsTheMeterOnToThePoison() {
        Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
        ChapterRules chapterRules = new ChapterRules(rules, new RaidRules(rules, RaidSettings.standard()));
        var churn = new ChurnRules(ChurnCatalog.standard()).newChurn(Instant.parse("2026-12-21T00:00:00Z"));
        assertEquals(Treasure.HALAHALA.points(), chapterRules.churnFor(Chapters.standard().chapter(3), churn).limit());
    }

    @Test
    void enteringAChapterRaisesTheMeterAndAddsBuilders() {
        Rules rules = new Rules(
                BuildingCatalog.standard(), UnitCatalog.standard());
        ChapterRules chapterRules = new ChapterRules(rules,
                new RaidRules(rules, RaidSettings.standard()));
        ChapterSpec two = Chapters.standard().chapter(2);
        Instant now = Instant.parse("2026-12-20T00:00:00Z");
        var churn = new ChurnRules(ChurnCatalog.standard()).newChurn(now);
        assertEquals(Treasure.KAMADHENU.points(), churn.limit());
        assertEquals(Treasure.UCHCHAIHSHRAVAS.points(), chapterRules.churnFor(two, churn).limit());
        var camp = rules.newCamp(Faction.DEVA, now);
        assertEquals(1, camp.builders());
        assertEquals(2, chapterRules.campFor(two, camp).builders());
        assertEquals(chapterRules.campFor(two, camp), chapterRules.campFor(two, chapterRules.campFor(two, camp)));
    }

    @Test
    void progressKeepsOnlyTreasuresThatRose() {
        TreasureState risen = new TreasureState(Instant.parse("2026-12-20T00:00:00Z"), TreasureState.Holder.ALTAR, true,
                Instant.parse("2026-12-20T00:15:00Z"), null, null, null, 0, 0, null);
        ChapterProgress p = ChapterProgress.START.with(Treasure.KAMADHENU, risen)
                .with(Treasure.UCHCHAIHSHRAVAS, TreasureState.NOT_RISEN);
        assertEquals(Map.of(Treasure.KAMADHENU, risen), p.treasures());
        assertEquals(TreasureState.NOT_RISEN, p.state(Treasure.UCHCHAIHSHRAVAS));
        assertEquals(2, p.inChapter(2).chapter());
        assertEquals(risen, p.inChapter(2).state(Treasure.KAMADHENU));
    }

    @Test
    void chapterOneKeepsItsRaidSeeds() {
        long seed = 42L;
        // The formula chapter one always used, so saved raids replay the same.
        assertEquals(seed ^ (0x9E3779B97F4A7C15L * 3L), ChapterRules.raidSeed(seed, 1, 2));
        assertNotEquals(ChapterRules.raidSeed(seed, 1, 2), ChapterRules.raidSeed(seed, 2, 2));
    }
}
