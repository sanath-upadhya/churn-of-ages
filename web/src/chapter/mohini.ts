// Mohini's ruse in the finale, in words. No React, so it can be tested with plain Node.
import type { MohiniView } from './types';

export interface MohiniPanelText {
  title: string;
  lines: string[];
  /** The button's label, or null when there is nothing to press. */
  button: string | null;
  /** Why the button can't be pressed yet, or null. */
  blocked: string | null;
}

function minutes(seconds: number): string {
  const m = Math.max(0, Math.ceil(seconds / 60));
  return m === 1 ? '1 minute' : `${m} minutes`;
}

/** What the Mohini panel says, or null when it shows nothing. */
export function mohiniText(v: MohiniView, tapas: number, spellSeconds: number): MohiniPanelText | null {
  if (v.spellOn) {
    return {
      title: 'Mohini is dancing',
      lines: [
        `Half the asura guards are spellbound for ${minutes(spellSeconds)} more, and Durjaya sits out with them.`,
        'Raid the altar now to face only the guards who are still awake.',
      ],
      button: null,
      blocked: null,
    };
  }
  if (!v.canCall) return null;
  const short = tapas < v.tapas;
  return {
    title: "Mohini's ruse",
    lines: [
      `Vishnu, as Mohini, can dance before the asuras once in the finale. For ${v.spellMinutes} minutes half their guards sit spellbound and Durjaya stays out of the fight.`,
    ],
    button: `Call Mohini for ${v.tapas} tapas`,
    blocked: short ? `You have ${Math.floor(tapas)} tapas and need ${v.tapas}.` : null,
  };
}
