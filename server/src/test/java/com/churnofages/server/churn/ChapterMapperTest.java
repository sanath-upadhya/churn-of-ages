package com.churnofages.server.churn;

import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.chapter.TreasureState;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.server.churn.CampaignDocument.TreasureDoc;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Saved campaigns from before chapters existed load into chapter one, and move to the new fields when saved. */
class ChapterMapperTest {

    private static final Instant T0 = Instant.parse("2026-12-19T12:00:00Z");
    private static final TreasureDoc WON = new TreasureDoc(T0, "PLAYER", true, T0.plusSeconds(900), T0.plusSeconds(600),
            T0.plusSeconds(2400), null, 2, 2, T0.plusSeconds(2400), null);

    @Test
    void aCampaignFromBeforeChaptersIsInChapterOneWithItsKamadhenu() {
        CampaignDocument doc = new CampaignDocument();
        doc.setKamadhenu(WON);

        ChapterProgress progress = ChapterMapper.toProgress(doc);

        assertEquals(1, progress.chapter());
        TreasureState kamadhenu = progress.state(Treasure.KAMADHENU);
        assertEquals(T0.plusSeconds(2400), kamadhenu.wonAt());
        assertEquals(TreasureState.Holder.PLAYER, kamadhenu.holder());
    }

    @Test
    void savingMovesKamadhenuIntoTheTreasuresAndDropsTheOldField() {
        CampaignDocument doc = new CampaignDocument();
        doc.setKamadhenu(WON);

        ChapterMapper.store(doc, ChapterMapper.toProgress(doc));

        assertNull(doc.getKamadhenu());
        assertEquals(1, doc.getChapter());
        assertEquals(Map.of("KAMADHENU", WON), doc.getTreasures());
        assertEquals(ChapterMapper.toProgress(doc).state(Treasure.KAMADHENU), ChapterMapper.toState(WON));
    }

    @Test
    void aNewCampaignStartsInChapterOneWithNothingRisen() {
        ChapterProgress progress = ChapterMapper.toProgress(new CampaignDocument());
        assertEquals(ChapterProgress.START, progress);
    }

    @Test
    void theLootRaidTimerIsKept() {
        CampaignDocument doc = new CampaignDocument();
        ChapterProgress progress = new ChapterProgress(2, Map.of()).withLootRaids(T0, 3);

        ChapterMapper.store(doc, progress);

        assertEquals(T0, doc.getNextLootRaidAt());
        assertEquals(3, doc.getLootRaidsLaunched());
        assertEquals(progress, ChapterMapper.toProgress(doc));
    }
}
