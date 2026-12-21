package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;

import java.util.Objects;

/**
 * One chapter of the campaign: the treasure that ends it and the numbers for claiming and holding
 * it. Most chapters end when the player holds their treasure to the end of the hold timer. A
 * chapter that ends on an event (Halahala, the poison, in chapter three) has nothing to claim:
 * it ends when the event's goal is met.
 *
 * @param number   1 for chapter one, and so on
 * @param title    the chapter's name, shown to the player
 * @param treasure the treasure, or event, that rises at the chapter's end of the churn meter
 * @param builders how many builders each camp has in this chapter: a second one joins in chapter two
 * @param settings the raid windows, hold timer and rival raids for this chapter
 */
public record ChapterSpec(int number, String title, Treasure treasure, int builders, ChapterSettings settings) {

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
    }

    /** Whether the chapter ends on an event, such as the poison, rather than a treasure held to the end. */
    public boolean endsOnEvent() {
        return treasure.isEvent();
    }
}
