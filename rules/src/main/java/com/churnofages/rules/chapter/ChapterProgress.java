package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/**
 * How far a campaign has come: which chapter it is in, and where each treasure that has mattered
 * so far stands. A treasure that has not risen has no entry and reads as {@link TreasureState#NOT_RISEN}.
 *
 * @param chapter            the current chapter's number
 * @param treasures          where each treasure stands
 * @param nextLootRaidAt     when the rival next weighs a raid on the player's camp for loot; null
 *                           until the chapter has loot raids
 * @param lootRaidsLaunched  loot raids so far, used to give each its own seed
 * @param poison             Halahala, the poison, in chapter three; null until it rises
 */
public record ChapterProgress(int chapter, Map<Treasure, TreasureState> treasures, Instant nextLootRaidAt,
                              int lootRaidsLaunched, Poison poison) {

    public static final ChapterProgress START = new ChapterProgress(1, Map.of());

    public ChapterProgress(int chapter, Map<Treasure, TreasureState> treasures) {
        this(chapter, treasures, null, 0, null);
    }

    public ChapterProgress(int chapter, Map<Treasure, TreasureState> treasures, Instant nextLootRaidAt,
                           int lootRaidsLaunched) {
        this(chapter, treasures, nextLootRaidAt, lootRaidsLaunched, null);
    }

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
        return new ChapterProgress(chapter, next, nextLootRaidAt, lootRaidsLaunched, poison);
    }

    /** A new chapter: its loot raids, if it has any, start their own timer. */
    public ChapterProgress inChapter(int number) {
        return new ChapterProgress(number, treasures, null, lootRaidsLaunched, poison);
    }

    public ChapterProgress withLootRaids(Instant next, int launched) {
        return new ChapterProgress(chapter, treasures, next, launched, poison);
    }

    public ChapterProgress withPoison(Poison next) {
        return new ChapterProgress(chapter, treasures, nextLootRaidAt, lootRaidsLaunched, next);
    }
}
