package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;

import java.util.Objects;

/**
 * One chapter of the campaign: the treasure that ends it and the numbers for claiming and holding
 * it. A chapter ends when the player holds its treasure to the end of the hold timer.
 *
 * @param number   1 for chapter one, and so on
 * @param title    the chapter's name, shown to the player
 * @param treasure the treasure that rises at the chapter's end of the churn meter
 * @param settings the raid windows, hold timer and rival raids for this chapter
 */
public record ChapterSpec(int number, String title, Treasure treasure, ChapterSettings settings) {

    public ChapterSpec {
        if (number < 1) {
            throw new IllegalArgumentException("Chapters are numbered from 1");
        }
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(treasure, "treasure");
        Objects.requireNonNull(settings, "settings");
        if (treasure.isEvent()) {
            throw new IllegalArgumentException(treasure + " is an event, not a treasure a chapter can end on");
        }
    }
}
