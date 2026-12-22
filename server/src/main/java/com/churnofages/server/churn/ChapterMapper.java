package com.churnofages.server.churn;

import com.churnofages.rules.chapter.Poison;
import com.churnofages.rules.model.Tile;
import com.churnofages.server.churn.CampaignDocument.PoisonDoc;
import java.util.List;

import com.churnofages.rules.chapter.ChapterProgress;
import com.churnofages.rules.chapter.FinaleMoves;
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
public final class ChapterMapper {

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
        return new ChapterProgress(chapter, treasures, doc.getNextLootRaidAt(), doc.getLootRaidsLaunched(),
                toPoison(doc.getPoison()));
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
        doc.setPoison(toDoc(progress.poison()));
        doc.setKamadhenu(null);
    }

    static Poison toPoison(PoisonDoc d) {
        if (d == null) {
            return null;
        }
        return new Poison(d.roseAt(), d.nextSpreadAt(), d.spreads(), tiles(d.playerTiles()), tiles(d.rivalTiles()),
                d.playerOffered(), d.rivalOffered(), d.containedAt(),
                d.events() == null ? List.of() : d.events().stream()
                        .map(e -> new com.churnofages.rules.chapter.PoisonEvent(e.at(),
                                com.churnofages.rules.chapter.PoisonEvent.Kind.valueOf(e.kind()), e.count(),
                                e.building() == null ? null : com.churnofages.rules.model.BuildingType.valueOf(e.building())))
                        .toList());
    }

    static PoisonDoc toDoc(Poison p) {
        if (p == null) {
            return null;
        }
        return new PoisonDoc(p.roseAt(), p.nextSpreadAt(), p.spreads(), pairs(p.playerTiles()), pairs(p.rivalTiles()),
                p.playerOffered(), p.rivalOffered(), p.containedAt(),
                p.events().isEmpty() ? null : p.events().stream()
                        .map(e -> new CampaignDocument.PoisonEventDoc(e.at(), e.kind().name(), e.count(),
                                e.building() == null ? null : e.building().name()))
                        .toList());
    }

    public static List<Tile> tiles(List<List<Integer>> pairs) {
        return pairs == null ? List.of() : pairs.stream().map(xy -> new Tile(xy.get(0), xy.get(1))).toList();
    }

    public static List<List<Integer>> pairs(java.util.Collection<Tile> tiles) {
        return tiles.stream().map(t -> List.of(t.x(), t.y())).toList();
    }

    static TreasureState toState(TreasureDoc d) {
        if (d == null) {
            return TreasureState.NOT_RISEN;
        }
        return new TreasureState(d.roseAt(), d.holder() == null ? null : TreasureState.Holder.valueOf(d.holder()),
                d.playerWindow(), d.windowEndsAt(), d.heldSince(), d.holdEndsAt(), d.nextRivalRaidAt(),
                d.rivalRaidsLaunched(), d.rivalRaidsThisHold(), d.wonAt(), toMoves(d.finale()));
    }

    static FinaleMoves toMoves(CampaignDocument.FinaleDoc d) {
        if (d == null) {
            return FinaleMoves.NONE;
        }
        return new FinaleMoves(d.disguise() == null ? null : FinaleMoves.Disguise.valueOf(d.disguise()), d.disguiseAt(),
                d.mohiniAt());
    }

    static CampaignDocument.FinaleDoc toDoc(FinaleMoves m) {
        if (m == null || m.equals(FinaleMoves.NONE)) {
            return null;
        }
        return new CampaignDocument.FinaleDoc(m.disguise().name(), m.disguiseAt(), m.mohiniAt());
    }

    static TreasureDoc toDoc(TreasureState s) {
        return new TreasureDoc(s.roseAt(), s.holder() == null ? null : s.holder().name(), s.playerWindow(),
                s.windowEndsAt(), s.heldSince(), s.holdEndsAt(), s.nextRivalRaidAt(), s.rivalRaidsLaunched(),
                s.rivalRaidsThisHold(), s.wonAt(), toDoc(s.finale()));
    }
}
