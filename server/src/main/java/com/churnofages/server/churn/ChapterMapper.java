package com.churnofages.server.churn;

import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.chapter.TreasureState;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.server.churn.CampaignDocument.TreasureDoc;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts between the rules' chapter progress and the stored campaign. Campaigns saved before
 * chapters existed are in chapter one, with Kamadhenu in their old {@code kamadhenu} field.
 */
final class ChapterMapper {

    private ChapterMapper() {
    }

    static ChapterProgress toProgress(CampaignDocument doc) {
        Map<Treasure, TreasureState> treasures = new EnumMap<>(Treasure.class);
        if (doc.getTreasures() != null) {
            doc.getTreasures().forEach((key, d) -> treasures.put(Treasure.valueOf(key), toState(d)));
        } else if (doc.getKamadhenu() != null) {
            treasures.put(Treasure.KAMADHENU, toState(doc.getKamadhenu()));
        }
        int chapter = doc.getChapter() == null ? 1 : doc.getChapter();
        return new ChapterProgress(chapter, treasures, doc.getNextLootRaidAt(), doc.getLootRaidsLaunched());
    }

    /** Stores {@code progress} on {@code doc}, and drops the old Kamadhenu field once it has moved. */
    static void store(CampaignDocument doc, ChapterProgress progress) {
        Map<String, TreasureDoc> treasures = new LinkedHashMap<>();
        progress.treasures().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> treasures.put(e.getKey().name(), toDoc(e.getValue())));
        doc.setChapter(progress.chapter());
        doc.setTreasures(treasures);
        doc.setNextLootRaidAt(progress.nextLootRaidAt());
        doc.setLootRaidsLaunched(progress.lootRaidsLaunched());
        doc.setKamadhenu(null);
    }

    static TreasureState toState(TreasureDoc d) {
        if (d == null) {
            return TreasureState.NOT_RISEN;
        }
        return new TreasureState(d.roseAt(), d.holder() == null ? null : TreasureState.Holder.valueOf(d.holder()),
                d.playerWindow(), d.windowEndsAt(), d.heldSince(), d.holdEndsAt(), d.nextRivalRaidAt(),
                d.rivalRaidsLaunched(), d.rivalRaidsThisHold(), d.wonAt());
    }

    static TreasureDoc toDoc(TreasureState s) {
        return new TreasureDoc(s.roseAt(), s.holder() == null ? null : s.holder().name(), s.playerWindow(),
                s.windowEndsAt(), s.heldSince(), s.holdEndsAt(), s.nextRivalRaidAt(), s.rivalRaidsLaunched(),
                s.rivalRaidsThisHold(), s.wonAt());
    }
}
