import type { CompletedView } from './types';
import { chapterWord } from './words';
import './chapter.css';

interface Props {
  completed: CompletedView;
  /** The chapter that comes next, if it has been built. */
  nextTitle: string | null;
  onClose(): void;
}

/** What each treasure does in your camp, said once when its chapter is won. */
const KEPT: Record<string, (c: CompletedView) => string> = {
  KAMADHENU: (c) => `The wish-granting cow rests in your camp. Grain production +${c.grainBonusPercent}% for good.`,
  UCHCHAIHSHRAVAS: (c) =>
    `The seven-headed horse stands in your camp. Your troops and Vira move ${c.raidSpeedPercent}% faster in raids, for good.`,
};

/** Shown once when the hold timer runs out with the chapter's treasure in your camp. */
export function ChapterComplete({ completed, nextTitle, onClose }: Props) {
  const kept = KEPT[completed.treasureKey]?.(completed) ?? `${completed.treasure} is yours for good.`;
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="chapter-complete-title">
      <section className="panel chapter-complete">
        <p className="chapter-kicker">Chapter {chapterWord(completed.chapter)} complete</p>
        <h2 id="chapter-complete-title">{completed.treasure} is yours</h2>
        <p>
          {kept} {nextTitle ? `Chapter ${chapterWord(completed.chapter + 1)}, ${nextTitle.toLowerCase()}, comes next.` : ''}
        </p>
        <button type="button" onClick={onClose}>
          Back to camp
        </button>
      </section>
    </div>
  );
}

/** Chapter one's card was remembered under this key before there were other chapters. */
const CHAPTER_ONE_KEY = 'churn-of-ages.chapter-one-complete-seen';

function seenKey(chapter: number): string {
  return chapter === 1 ? CHAPTER_ONE_KEY : `churn-of-ages.chapter-${chapter}-complete-seen`;
}

/** Whether this browser has already shown the complete card for this chapter. */
export function completeCardSeen(chapter: number): boolean {
  try {
    return window.localStorage.getItem(seenKey(chapter)) === '1';
  } catch {
    return false;
  }
}

export function markCompleteCardSeen(chapter: number): void {
  try {
    window.localStorage.setItem(seenKey(chapter), '1');
  } catch {
    // Private mode: the card may show again next visit, which is fine.
  }
}
