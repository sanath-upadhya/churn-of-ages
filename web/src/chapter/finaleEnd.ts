// The finale's ending, in words. No React, so it can be tested with plain Node.
import type { SummaryView } from './types';

export type Difficulty = 'EASY' | 'NORMAL' | 'HARD';

export const DIFFICULTIES: { key: Difficulty; name: string; line: string }[] = [
  { key: 'EASY', name: 'Easy', line: 'The asuras build and raid slowly.' },
  { key: 'NORMAL', name: 'Normal', line: 'The asuras keep pace with you.' },
  { key: 'HARD', name: 'Hard', line: 'The asuras build fast, raid often and forge armour in the finale.' },
];

function plural(n: number, word: string): string {
  return `${n} ${word}${n === 1 ? '' : 's'}`;
}

/** How long the campaign ran, in the two largest units: "9 days, 6 hours" or "40 minutes". */
export function playedLine(startedAt: string | null, endedAt: string | null): string {
  if (!startedAt || !endedAt) return 'Not kept';
  const minutes = Math.max(0, Math.floor((Date.parse(endedAt) - Date.parse(startedAt)) / 60000));
  const days = Math.floor(minutes / 1440);
  const hours = Math.floor((minutes % 1440) / 60);
  const mins = minutes % 60;
  if (days > 0) return hours > 0 ? `${plural(days, 'day')}, ${plural(hours, 'hour')}` : plural(days, 'day');
  if (hours > 0) return mins > 0 ? `${plural(hours, 'hour')}, ${plural(mins, 'minute')}` : plural(hours, 'hour');
  return plural(mins, 'minute');
}

const SVARBHANU: Record<SummaryView['svarbhanu'], string> = {
  CAUGHT: 'Unmasked',
  MISSED: 'Got past you',
  NOT_YET: 'Never came',
};

function difficultyName(d: SummaryView['difficulty']): string {
  return DIFFICULTIES.find((x) => x.key === d)?.name ?? 'Not kept';
}

/** The six figures under the ending's picture. */
export function summaryRows(s: SummaryView): [string, string][] {
  return [
    ['Difficulty', difficultyName(s.difficulty)],
    ['Played', playedLine(s.startedAt, s.endedAt)],
    ['Treasures kept', `${s.treasuresKept} of ${s.treasuresRisen}`],
    ['Raids you won', `${s.raidsWon} of ${s.raidsFought}`],
    ['Raids held off', `${s.raidsHeldOff} of ${s.raidsDefended}`],
    ['Svarbhanu', SVARBHANU[s.svarbhanu]],
  ];
}

export interface EndText {
  kicker: string;
  title: string;
  art: string;
  alt: string;
  lines: string[];
}

export function endText(s: SummaryView): EndText {
  if (s.outcome === 'WON') {
    return {
      kicker: 'The finale is won',
      title: 'The amrita is the devas\u2019',
      art: 'story-victory.svg',
      alt: 'Mohini pours the amrita for the devas in a row, as the asuras look on',
      lines: [
        'You held the amrita when the countdown ended. Mohini pours it for the devas, and the churning of the ocean is done.',
      ],
    };
  }
  return {
    kicker: 'The finale is lost',
    title: 'The asuras carry off the amrita',
    art: 'story-defeat.svg',
    alt: 'The asuras carry the amrita pot away across the shore',
    lines: [
      'The asuras held the amrita when the countdown ended. You can try the finale again with your camp as it is now: the meter goes back to 90% and the countdown starts afresh.',
    ],
  };
}

/** The browser key that remembers this ending's card was closed. */
export function endSeenKey(s: SummaryView): string {
  return `churn-of-ages.finale-end-${s.endedAt ?? 'none'}-seen`;
}

/** The story cards' "seen" keys, all of which a new campaign clears so its cards show again. */
export function seenKeys(keys: string[], only?: RegExp): string[] {
  return keys.filter((k) => /^churn-of-ages\..*-seen$/.test(k) && (!only || only.test(k)));
}
