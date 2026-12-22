import type { CompletedView, PoisonView } from './types';
import { chapterWord } from './words';
import { bothLine } from './side';
import './chapter.css';

interface Props {
  completed: CompletedView;
  /** The chapter that comes next, if it has been built. */
  nextTitle: string | null;
  /** The poison as it ended, for chapter three's card; null if it isn't known. */
  poison?: PoisonView | null;
  onClose(): void;
}

/** What each treasure does in your camp, said once when its chapter is won. */
const KEPT: Record<string, (c: CompletedView) => string> = {
  KAMADHENU: (c) => `The wish-granting cow rests in your camp. Grain production +${c.grainBonusPercent}% for good.`,
  UCHCHAIHSHRAVAS: (c) =>
    `The seven-headed horse stands in your camp. Your troops and Vira move ${c.raidSpeedPercent}% faster in raids, for good.`,
  AIRAVATA: (c) =>
    `The white elephant stands in your camp. Your walls have ${c.wallBonusPercent ?? 40}% more hit points in raids, for good.`,
  KALPAVRIKSHA: (c) =>
    `The wish-granting tree stands in your camp. Your builds, upgrades, wall raises and forge jobs take ${c.buildTimeCutPercent ?? 25}% less time, for good.`,
  AMRITA: (c) => c.yours
    ? 'You held the amrita when the countdown ended, and the churning is done.'
    : 'The countdown ended with the amrita in the asuras\u2019 camp, so the campaign is lost.',
};

/** What ending each event says, once its chapter is won. */
const ENDED: Record<string, { title: string; line: string; art?: string; alt?: string; story?: string }> = {
  HALAHALA: {
    title: 'The poison is contained',
    line: 'The poison is gone from both camps.',
    art: 'story-chapter-3-end.svg',
    alt: 'Shiva drinks the poison from a bowl, his throat turning blue, as devas and asuras watch',
    story: 'Shiva drinks the poison, and it stays in his throat, which turns blue. He is Neelakantha.',
  },
};

/** Who gave how much, and who keeps the blessing, once an event like the poison ends. */
function sharesLine(completed: CompletedView, poison: PoisonView | null | undefined): string {
  const parts: string[] = [];
  if (poison && poison.containedAt) {
    parts.push(`You gave ${poison.yourOffered} of the ${poison.yourOffered + poison.rivalOffered} offerings, the asuras ${poison.rivalOffered}.`);
  }
  if (completed.pullBonusPercent > 0) {
    parts.push(completed.yours
      ? `Neelakantha\u2019s blessing is yours: your rope workers pull ${completed.pullBonusPercent}% harder from now on.`
      : `The asuras gave more, so Neelakantha\u2019s blessing is theirs: their rope workers pull ${completed.pullBonusPercent}% harder.`);
  }
  return parts.join(' ');
}

/**
 * Shown once when a chapter is won: the hold timer ran out with its treasure in your camp, or its
 * event ended.
 */
export function ChapterComplete({ completed, nextTitle, poison, onClose }: Props) {
  const ended = completed.event ? (ENDED[completed.treasureKey] ?? { title: `${completed.treasure} is over`, line: '' }) : null;
  const kept = ended
    ? `${ended.line} ${sharesLine(completed, poison)}`.trim()
    : completed.sideTreasure
      ? bothLine(completed)
      : (KEPT[completed.treasureKey]?.(completed) ?? `${completed.treasure} is yours for good.`);
  const title = ended
    ? ended.title
    : completed.sideTreasure && !completed.yours && completed.sideYours
      ? `${completed.sideTreasure} is yours`
      : completed.treasureKey === 'AMRITA' && !completed.yours
        ? 'The asuras hold the amrita'
        : `${completed.treasure} is yours`;
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="chapter-complete-title">
      <section className={ended?.art ? 'panel chapter-complete chapter-opening' : 'panel chapter-complete'}>
        <p className="chapter-kicker">Chapter {chapterWord(completed.chapter)} complete</p>
        <h2 id="chapter-complete-title">{title}</h2>
        {ended?.art && (
          <img src={`${import.meta.env.BASE_URL}art/${ended.art}`} alt={ended.alt ?? ''} width={720} height={440} />
        )}
        {ended?.story && <p>{ended.story}</p>}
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
