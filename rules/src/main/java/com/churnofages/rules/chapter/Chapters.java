package com.churnofages.rules.chapter;

import com.churnofages.rules.churn.Treasure;

import java.util.List;
import java.util.Optional;

/**
 * The campaign's chapters in order. Each ends on its treasure; the churn meter runs up to the
 * current chapter's treasure and no further.
 */
public final class Chapters {

    private final List<ChapterSpec> chapters;

    public Chapters(List<ChapterSpec> chapters) {
        if (chapters.isEmpty()) {
            throw new IllegalArgumentException("A campaign needs at least one chapter");
        }
        for (int i = 0; i < chapters.size(); i++) {
            if (chapters.get(i).number() != i + 1) {
                throw new IllegalArgumentException("Chapters must be numbered 1, 2, 3 and so on, in order");
            }
            if (i > 0 && chapters.get(i).treasure().points() <= chapters.get(i - 1).treasure().points()) {
                throw new IllegalArgumentException("Each chapter's treasure must rise later on the meter than the last");
            }
            Treasure side = chapters.get(i).sideTreasure();
            if (i > 0 && side != null && side.points() <= chapters.get(i - 1).treasure().points()) {
                throw new IllegalArgumentException("A side treasure must rise after the last chapter's treasure");
            }
        }
        this.chapters = List.copyOf(chapters);
    }

    /** The chapters built so far. Later chapters are added as they're made. */
    public static Chapters standard() {
        return new Chapters(List.of(
                new ChapterSpec(1, "The wish-granting cow", Treasure.KAMADHENU, 1, ChapterSettings.standard()),
                new ChapterSpec(2, "The seven-headed horse", Treasure.UCHCHAIHSHRAVAS, 2, ChapterSettings.chapterTwo()),
                new ChapterSpec(3, "The poison", Treasure.HALAHALA, 2, ChapterSettings.chapterThree()),
                new ChapterSpec(4, "The white elephant", Treasure.AIRAVATA, 2, ChapterSettings.chapterFour()),
                new ChapterSpec(5, "The gem and the tree", Treasure.PARIJATA, Treasure.KAUSTUBHA, 2,
                        ChapterSettings.chapterFive()),
                new ChapterSpec(6, "The wish-granting tree", Treasure.KALPAVRIKSHA, 2, ChapterSettings.chapterSix()),
                new ChapterSpec(7, "The amrita", Treasure.AMRITA, 2, ChapterSettings.chapterSeven())));
    }

    public List<ChapterSpec> all() {
        return chapters;
    }

    public ChapterSpec first() {
        return chapters.get(0);
    }

    /** The chapter with this number. A number past the last chapter built gives the last one. */
    public ChapterSpec chapter(int number) {
        if (number < 1) {
            return first();
        }
        return chapters.get(Math.min(number, chapters.size()) - 1);
    }

    /** The chapter after this one, if it has been built. */
    public Optional<ChapterSpec> next(ChapterSpec chapter) {
        return chapter.number() < chapters.size() ? Optional.of(chapters.get(chapter.number())) : Optional.empty();
    }

    /** The chapter that ends on this treasure, if any. */
    public Optional<ChapterSpec> endingOn(Treasure treasure) {
        return chapters.stream().filter(c -> c.treasure() == treasure).findFirst();
    }

    /** The chapter whose side treasure this is, if any: chapter five for the Kaustubha gem. */
    public Optional<ChapterSpec> withSide(Treasure treasure) {
        return chapters.stream().filter(c -> c.sideTreasure() == treasure).findFirst();
    }
}
