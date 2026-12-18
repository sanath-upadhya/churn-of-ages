import type { ChapterView } from './types';
import './chapter.css';

interface Props {
  chapter: ChapterView;
  onClose(): void;
}

/** Shown once when the hold timer runs out with Kamadhenu in your camp. */
export function ChapterComplete({ chapter, onClose }: Props) {
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="chapter-complete-title">
      <section className="panel chapter-complete">
        <p className="chapter-kicker">Chapter one complete</p>
        <h2 id="chapter-complete-title">{chapter.treasure} is yours</h2>
        <p>
          The wish-granting cow rests in your camp. Grain production +{chapter.grainBonusPercent}% for good.
          Chapter two comes next.
        </p>
        <button type="button" onClick={onClose}>
          Back to camp
        </button>
      </section>
    </div>
  );
}

const SEEN_KEY = 'churn-of-ages.chapter-one-complete-seen';

/** Whether this browser has already shown the chapter complete card. */
export function completeCardSeen(): boolean {
  try {
    return window.localStorage.getItem(SEEN_KEY) === '1';
  } catch {
    return false;
  }
}

export function markCompleteCardSeen(): void {
  try {
    window.localStorage.setItem(SEEN_KEY, '1');
  } catch {
    // Private mode: the card may show again next visit, which is fine.
  }
}
