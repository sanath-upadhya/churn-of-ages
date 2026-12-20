package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;

import java.util.EnumMap;
import java.util.Map;

/**
 * How far a campaign has come: which chapter it is in, and where each treasure that has mattered
 * so far stands. A treasure that has not risen has no entry and reads as {@link TreasureState#NOT_RISEN}.
 *
 * @param chapter   the current chapter's number
 * @param treasures where each treasure stands
 */
public record ChapterProgress(int chapter, Map<Treasure, TreasureState> treasures) {

    public static final ChapterProgress START = new ChapterProgress(1, Map.of());

    public ChapterProgress {
        if (chapter < 1) {
            throw new IllegalArgumentException("Chapters are numbered from 1");
        }
        Map<Treasure, TreasureState> copy = new EnumMap<>(Treasure.class);
        treasures.forEach((t, s) -> {
            if (s != null && !s.equals(TreasureState.NOT_RISEN)) {
                copy.put(t, s);
            }
        });
        treasures = Map.copyOf(copy);
    }

    public TreasureState state(Treasure treasure) {
        return treasures.getOrDefault(treasure, TreasureState.NOT_RISEN);
    }

    public ChapterProgress with(Treasure treasure, TreasureState state) {
        Map<Treasure, TreasureState> next = new EnumMap<>(Treasure.class);
        next.putAll(treasures);
        next.put(treasure, state);
        return new ChapterProgress(chapter, next);
    }

    public ChapterProgress inChapter(int number) {
        return new ChapterProgress(number, treasures);
    }
}
