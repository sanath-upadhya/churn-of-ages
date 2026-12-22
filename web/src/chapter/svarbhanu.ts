// Svarbhanu's disguise in the finale, in words. No React, so it can be tested with plain Node.
import type { SvarbhanuView } from './types';

function tower(level: number): string {
  return level <= 0 ? 'you have no watchtower yet' : `yours is level ${level}`;
}

/** The line under the countdown before he comes: which watchtower level catches him. */
export function needLine(v: SvarbhanuView): string | null {
  if (v.status !== 'NOT_YET') return null;
  const level = v.difficulty.toLowerCase();
  const covered = v.towerLevel >= v.needLevel;
  return `Svarbhanu's disguise: on ${level}, a level ${v.needLevel} watchtower sees through him, and ${tower(v.towerLevel)}${covered ? '.' : ', so he would get past.'}`;
}

export interface SvarbhanuCard {
  title: string;
  kicker: string;
  lines: string[];
}

/** The card shown once after he comes. */
export function cardFor(v: SvarbhanuView): SvarbhanuCard | null {
  if (v.status === 'CAUGHT') {
    return {
      kicker: 'Your watchtower saw through him',
      title: 'Svarbhanu is unmasked',
      lines: [
        'An asura in deva dress came to your pavilion with a cup for the nectar.',
        `Your level ${v.towerLevel} watchtower saw his horned shadow. The Sun and the Moon named him, and the Sudarshana chakra drove him off.`,
        "The amrita stays yours. The asuras can't try this again in this finale.",
      ],
    };
  }
  if (v.status === 'MISSED') {
    return {
      kicker: 'He got past your watchtower',
      title: 'Svarbhanu took the amrita',
      lines: [
        'An asura in deva dress walked up to your pavilion and carried the amrita off, with no battle.',
        `On ${v.difficulty.toLowerCase()}, a level ${v.needLevel} watchtower sees through him, and ${tower(v.towerLevel)}.`,
        'Win a raid on their camp to take it back before the countdown ends.',
      ],
    };
  }
  return null;
}
