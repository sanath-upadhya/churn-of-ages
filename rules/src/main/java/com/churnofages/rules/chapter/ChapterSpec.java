package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;

import java.util.Objects;
import java.util.Optional;

/**
 * One chapter of the campaign: the treasure that ends it and the numbers for claiming and holding
 * it. Most chapters end when the player holds their treasure to the end of the hold timer. A
 * chapter that ends on an event (Halahala, the poison, in chapter three) has nothing to claim:
 * it ends when the event's goal is met.
 *
 * <p>A chapter can also raise a side treasure earlier on the meter, as chapter five raises the
 * Kaustubha gem before the Parijata tree. The side treasure is fought over like any other until
 * the chapter's own treasure rises; then it locks to whoever holds it, for good.
 *
 * @param number       1 for chapter one, and so on
 * @param title        the chapter's name, shown to the player
 * @param treasure     the treasure, or event, that rises at the chapter's end of the churn meter
 * @param sideTreasure a treasure that rises earlier in the same chapter and locks when
 *                     {@code treasure} rises; null for none
 * @param builders     how many builders each camp has in this chapter: a second one joins in chapter two
 * @param settings     the raid windows, hold timer and rival raids for this chapter
 */
public record ChapterSpec(int number, String title, Treasure treasure, Treasure sideTreasure, int builders,
                          ChapterSettings settings) {

    public ChapterSpec {
        if (number < 1) {
            throw new IllegalArgumentException("Chapters are numbered from 1");
        }
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(treasure, "treasure");
        Objects.requireNonNull(settings, "settings");
        if (builders < 1) {
            throw new IllegalArgumentException("A camp needs at least one builder");
        }
        if (sideTreasure != null) {
            if (sideTreasure.isEvent() || treasure.isEvent()) {
                throw new IllegalArgumentException("A side treasure and its chapter's treasure can't be events");
            }
            if (sideTreasure.points() >= treasure.points()) {
                throw new IllegalArgumentException("A side treasure must rise before its chapter's treasure");
            }
        }
    }

    /** A chapter with one treasure, as every chapter before chapter five. */
    public ChapterSpec(int number, String title, Treasure treasure, int builders, ChapterSettings settings) {
        this(number, title, treasure, null, builders, settings);
    }

    /** Whether the chapter ends on an event, such as the poison, rather than a treasure held to the end. */
    public boolean endsOnEvent() {
        return treasure.isEvent();
    }

    /** The side treasure, if the chapter has one. */
    public Optional<Treasure> side() {
        return Optional.ofNullable(sideTreasure);
    }

    /**
     * The treasure that is being fought over now: the side treasure until it locks, then the
     * chapter's own treasure. Altar raids and raids on the rival's camp claim this one.
     */
    public Treasure active(ChapterProgress progress) {
        if (sideTreasure != null && !progress.state(sideTreasure).won()) {
            return sideTreasure;
        }
        return treasure;
    }
}
