package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
                new ChapterSpec(1, "a", Treasure.UCHCHAIHSHRAVAS, s), new ChapterSpec(2, "b", Treasure.KAMADHENU, s))));
        assertThrows(IllegalArgumentException.class, () -> new Chapters(List.of(new ChapterSpec(2, "a", Treasure.KAMADHENU, s))));
        assertThrows(IllegalArgumentException.class, () -> new ChapterSpec(3, "poison", Treasure.HALAHALA, s));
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
