/**
 * Story beats on the meter in the finale: Chandra and Lakshmi rise in the story only, as the
 * design doc says, each with a small card as the meter passes their point. They change no rules.
 */
export interface Beat {
  key: string;
  /** Meter points (100 = 1%) where the beat shows. */
  at: number;
  title: string;
  art: string;
  alt: string;
  line: string;
}

export const BEATS: Beat[] = [
  {
    key: 'chandra',
    at: 9_300,
    title: 'Chandra rises',
    art: 'story-chandra.svg',
    alt: 'A pale crescent moon with a calm face rises over the night ocean of milk.',
    line: 'The moon rises from the churning ocean, and Shiva takes the crescent into his hair.',
  },
  {
    key: 'lakshmi',
    at: 9_600,
    title: 'Lakshmi rises',
    art: 'story-lakshmi.svg',
    alt: 'Lakshmi, in a red sari and gold crown, rises seated on a pink lotus over the ocean of milk.',
    line: 'Lakshmi, goddess of fortune, rises on a lotus and chooses Vishnu. Only the amrita is left.',
  },
];

function seenKey(beat: Beat): string {
  return `churn-of-ages.beat-${beat.key}-seen`;
}

export function beatSeen(beat: Beat): boolean {
  try {
    return window.localStorage.getItem(seenKey(beat)) === '1';
  } catch {
    return false;
  }
}

export function markBeatSeen(beat: Beat): void {
  try {
    window.localStorage.setItem(seenKey(beat), '1');
  } catch {
    // Private mode: the card may show again next visit, which is fine.
  }
}

/** The first beat the meter has passed in the finale that this browser hasn't shown, if any. */
export function dueBeat(chapter: number, progress: number, seen: (b: Beat) => boolean = beatSeen): Beat | null {
  if (chapter !== 7) return null;
  return BEATS.find((b) => progress >= b.at && !seen(b)) ?? null;
}
