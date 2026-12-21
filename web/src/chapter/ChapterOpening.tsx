import { chapterWord } from './words';
import './chapter.css';

interface Opening {
  art: string;
  alt: string;
  lines: string[];
  news: string;
}

/** The story that opens each chapter after the first. */
const OPENINGS: Record<number, Opening> = {
  2: {
    art: 'story-chapter-2.svg',
    alt: 'A white horse with seven heads bursts from the ocean of milk, beside Mount Mandara with Vasuki coiled round it.',
    lines: [
      'The churning goes on. A white horse with seven heads bursts from the foam.',
      'In the old tellings King Mahabali claims it for the asuras. Here it goes to whoever wins it.',
      'Pull harder than the asuras before the meter reaches the horse to get the first raid window.',
    ],
    news: 'A second builder joins your camp.',
  },
  3: {
    art: 'story-chapter-3.svg',
    alt: 'A column of black poison boils up from the darkened ocean beside Mount Mandara, and the devas and asuras fall back on both shores.',
    lines: [
      'The churning goes on, and the ocean of milk begins to darken.',
      'At 45% Halahala, a poison that could burn the three worlds, will rise and spread over both camps.',
      'Nothing can be claimed this time. Both sides will have to contain it, and containing it costs tapas.',
    ],
    news: 'New: the ritual ground, which makes tapas for containing the poison, at Sabha level 2.',
  },
};

interface Props {
  chapter: number;
  title: string;
  onBegin(): void;
}

/** Shown once when a chapter after the first begins. */
export function ChapterOpening({ chapter, title, onBegin }: Props) {
  const opening = OPENINGS[chapter];
  if (!opening) return null;
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="chapter-opening-title">
      <section className="panel chapter-opening">
        <p className="chapter-kicker">Chapter {chapterWord(chapter)}</p>
        <h2 id="chapter-opening-title">{title}</h2>
        <img src={`${import.meta.env.BASE_URL}art/${opening.art}`} alt={opening.alt} width={720} height={440} />
        {opening.lines.map((line) => (
          <p key={line}>{line}</p>
        ))}
        <p className="chapter-news">{opening.news}</p>
        <button type="button" onClick={onBegin}>
          Begin chapter {chapterWord(chapter)}
        </button>
      </section>
    </div>
  );
}

export function hasOpening(chapter: number): boolean {
  return chapter in OPENINGS;
}

function seenKey(chapter: number): string {
  return `churn-of-ages.chapter-${chapter}-opening-seen`;
}

export function openingSeen(chapter: number): boolean {
  try {
    return window.localStorage.getItem(seenKey(chapter)) === '1';
  } catch {
    return false;
  }
}

export function markOpeningSeen(chapter: number): void {
  try {
    window.localStorage.setItem(seenKey(chapter), '1');
  } catch {
    // Private mode: the panel may show again next visit, which is fine.
  }
}
