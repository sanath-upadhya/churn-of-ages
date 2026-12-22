// The watchtower's words: the warning bar and the tower's panel. No React, so it can be tested
// with plain Node.
import type { RaidWarningView } from './types';

/** "3:12" for the time left until a seen raid lands; "now" once it is due. */
export function countdown(seconds: number): string {
  if (seconds <= 0) return 'now';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
}

/** Why the asuras are coming: for your stores, or for the treasure you hold. */
export function warningReason(w: RaidWarningView): string {
  return w.kind === 'TREASURE' && w.treasure ? `for the ${w.treasure}` : 'for your stores';
}

/** The bar under the churn meter while the watchtower sees a raid coming. */
export function warningLine(w: RaidWarningView, secondsLeft: number): string {
  const troops = `${w.troops} ${w.troops === 1 ? 'troop' : 'troops'}`;
  if (secondsLeft <= 0) return `The asura raid ${warningReason(w)} is landing now.`;
  return `Asura raid in ${countdown(secondsLeft)}, seen from your watchtower: about ${troops}, coming ${warningReason(w)}.`;
}

/** "4 minutes" for a tower's reach. */
export function reachLine(seconds: number): string {
  const minutes = Math.round(seconds / 60);
  return `${minutes} ${minutes === 1 ? 'minute' : 'minutes'}`;
}

/** "Their arms: weapons 2, armour 1", or null when the rival has forged nothing. */
export function armsLine(w: RaidWarningView): string | null {
  const parts: string[] = [];
  if ((w.weapons ?? 0) > 0) parts.push(`weapons ${w.weapons}`);
  if ((w.armor ?? 0) > 0) parts.push(`armour ${w.armor}`);
  return parts.length ? `Their arms: ${parts.join(', ')}.` : null;
}
