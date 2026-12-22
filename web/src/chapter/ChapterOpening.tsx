import { chapterWord } from './words';
import './chapter.css';
import { useArtUrl } from '../game/artStyleStore';

interface Opening {
  art: string;
  alt: string;
  lines: string[];
  news: string;
  /** In place of "Chapter seven" over the title, and "Begin chapter seven" on the button. */
  kicker?: string;
  begin?: string;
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
  4: {
    art: 'story-chapter-4.svg',
    alt: 'A white elephant with four tusks steps out of the ocean of milk with its trunk raised, beside Mount Mandara, as devas and asuras watch from both shores.',
    lines: [
      'The poison is gone and the churning goes on. A white elephant with four tusks walks out of the milk.',
      'The asuras, stung by your raids, are walling their camp. Your Sabha at level 3 can now build a siege workshop.',
      'In the old tellings Airavata goes to Indra. Here he goes to whoever wins him.',
      'Pull harder than the asuras before the meter reaches 55% to get the first raid window.',
    ],
    news: 'Neelakantha\u2019s blessing counts from now on: its keeper\u2019s rope workers pull 15% harder.',
  },
  5: {
    art: 'story-chapter-5.svg',
    alt: 'A red gem in a gold setting rises in a shaft of light from the ocean of milk, beside Mount Mandara, with a flowering tree on a foam island behind it, as devas and asuras watch from both shores.',
    lines: [
      'Two treasures rise close together: the Kaustubha gem at 70% and the Parijata tree at 75%.',
      'The gem can be fought over until the tree rises, and then whoever holds it keeps it.',
      'Your army can\u2019t win every fight. Choose which treasure to go for, and keep at least one.',
    ],
    news: 'Pull harder than the asuras before 70% to get the first raid window on the gem.',
  },
  6: {
    art: 'story-chapter-6.svg',
    alt: 'A broad tree hung with pearls and gem fruit rises on a foam island in the ocean of milk under a gold sun, with Mount Mandara behind it, as devas and asuras watch from both shores.',
    lines: [
      'The churning goes on, and the Kalpavriksha, the wish-granting tree, will rise at 90%.',
      'It is the last treasure before the amrita, so this is the time to build up your camp.',
      'Whoever holds the tree to the end of the hold keeps it.',
    ],
    news: 'Pull harder than the asuras before 90% to get the first raid window on the tree.',
  },
  7: {
    art: 'story-chapter-7.svg',
    alt: 'Dhanvantari, blue-skinned and four-armed, rises from the ocean of milk in a ring of foam, holding up a glowing gold pot, as devas and asuras reach for it from both shores.',
    lines: [
      'Dhanvantari will rise with the pot of amrita at 100%. Then a countdown starts.',
      'Whoever holds the amrita when the countdown ends wins the churning.',
      'Keep your watchtower high: an asura in deva dress will try to steal it.',
    ],
    news: 'Pull harder than the asuras before 100% to get the first raid window on the amrita.',
    kicker: 'Chapter seven, the finale',
    begin: 'Begin the finale',
  },
};

interface Props {
  chapter: number;
  title: string;
  onBegin(): void;
}

/** Shown once when a chapter after the first begins. */
export function ChapterOpening({ chapter, title, onBegin }: Props) {
  const art = useArtUrl();
  const opening = OPENINGS[chapter];
  if (!opening) return null;
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="chapter-opening-title">
      <section className="panel chapter-opening">
        <p className="chapter-kicker">{opening.kicker ?? `Chapter ${chapterWord(chapter)}`}</p>
        <h2 id="chapter-opening-title">{title}</h2>
        <img src={art(opening.art)} alt={opening.alt} width={720} height={440} />
        {opening.lines.map((line) => (
          <p key={line}>{line}</p>
        ))}
        <p className="chapter-news">{opening.news}</p>
        <button type="button" onClick={onBegin}>
          {opening.begin ?? `Begin chapter ${chapterWord(chapter)}`}
        </button>
      </section>
    </div>
  );
}

/** What each event says once when it rises, keyed by the event. */
const RISINGS: Record<string, Opening & { title: string }> = {
  HALAHALA: {
    title: 'Halahala, the poison',
    art: 'story-chapter-3.svg',
    alt: 'A column of black poison boils up from the darkened ocean beside Mount Mandara, and the devas and asuras fall back on both shores.',
    lines: [
      'The ocean turns black, and a poison boils up that could burn the three worlds.',
      'It spreads over both camps, and fields and timber yards on it make half as much.',
      'Nothing new can be built where it lies. Containing it will cost grain and tapas.',
    ],
    news: 'The meter stops here until the poison is contained.',
  },
  AIRAVATA: {
    title: 'Airavata has risen',
    art: 'story-chapter-4-stockade.svg',
    alt: 'The white elephant stands on the shore altar, trunk raised, fenced in by a ring of black asura stakes with one gate, two asura guards inside.',
    lines: [
      'Airavata stands on the shore altar, and the asuras have fenced him in with a stockade.',
      'Break through the stakes or the gate, then the altar\u2019s ward. Gaja rams break stakes fastest.',
      'Whoever holds him to the end of the hold keeps him, and their walls stand 40% stronger for good.',
    ],
    news: 'The side that pulled more on the rope has the first raid window.',
  },
  KAUSTUBHA: {
    title: 'The Kaustubha gem has risen',
    art: 'story-chapter-5.svg',
    alt: 'A red gem in a gold setting rises in a shaft of light from the ocean of milk.',
    lines: [
      'The Kaustubha gem waits on the shore altar.',
      'It has no hold timer: whoever holds it when the Parijata tree rises at 75% keeps it for good.',
      'The tree rises soon after. Think about which of the two your army can win.',
    ],
    news: 'The side that pulled more on the rope since Airavata has the first raid window.',
  },
  PARIJATA: {
    title: 'The Parijata tree has risen',
    art: 'story-chapter-5.svg',
    alt: 'A tree covered in white flowers stands on a foam island in the ocean of milk.',
    lines: [
      'The Parijata tree waits on the shore altar, and the Kaustubha gem is now kept by whoever held it.',
      'Whoever holds the tree for 45 minutes keeps it.',
      'You need to keep at least one of the two to finish the chapter.',
    ],
    news: 'The side that pulled more on the rope since the gem has the first raid window.',
  },
  KALPAVRIKSHA: {
    title: 'The Kalpavriksha has risen',
    art: 'story-chapter-6.svg',
    alt: 'A broad tree hung with pearls and gem fruit stands on a foam island in the ocean of milk.',
    lines: [
      'The Kalpavriksha, the wish-granting tree, waits on the shore altar, ringed by asura fire braziers that heal its guards.',
      'Whoever holds it for 45 minutes keeps it, and builds and forges a quarter faster for good.',
      'After this, only the amrita is left to rise.',
    ],
    news: 'The side that pulled more on the rope since the Parijata tree has the first raid window.',
  },
  AMRITA: {
    title: 'The amrita has risen',
    art: 'story-chapter-7.svg',
    alt: 'Dhanvantari rises from the ocean of milk holding up a glowing gold pot of amrita.',
    lines: [
      'Dhanvantari has risen with the pot of amrita, and it waits on the shore altar.',
      'Whoever holds it to the end wins the churning.',
      'The rope posts rest now: the meter is full.',
    ],
    news: 'The side that pulled more on the rope since the Kalpavriksha has the first raid window.',
  },
};

interface RisingProps {
  chapter: number;
  event: string;
  onClose(): void;
}

/** Shown once when a chapter's event, such as the poison, rises. */
export function EventRising({ chapter, event, onClose }: RisingProps) {
  const art = useArtUrl();
  const rising = RISINGS[event];
  if (!rising) return null;
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="event-rising-title">
      <section className="panel chapter-opening">
        <p className="chapter-kicker">Chapter {chapterWord(chapter)}</p>
        <h2 id="event-rising-title">{rising.title}</h2>
        <img src={art(rising.art)} alt={rising.alt} width={720} height={440} />
        {rising.lines.map((line) => (
          <p key={line}>{line}</p>
        ))}
        <p className="chapter-news">{rising.news}</p>
        <button type="button" onClick={onClose}>
          Back to camp
        </button>
      </section>
    </div>
  );
}

export function hasRising(event: string): boolean {
  return event in RISINGS;
}

export function risingSeen(event: string): boolean {
  try {
    return window.localStorage.getItem(`churn-of-ages.${event.toLowerCase()}-rising-seen`) === '1';
  } catch {
    return false;
  }
}

export function markRisingSeen(event: string): void {
  try {
    window.localStorage.setItem(`churn-of-ages.${event.toLowerCase()}-rising-seen`, '1');
  } catch {
    // Private mode: the card may show again next visit, which is fine.
  }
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
