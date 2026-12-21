// What the raid tray's astra card shows: how many blasts are left, whether the next is
// recharging, and what it costs. No React imports, so it can be unit tested with plain Node.
import type { AstraView, ChampionState } from './types';

/** One pip per blast: fired, recharging, ready to fire, or waiting for the one before it. */
export type AstraPip = 'spent' | 'charging' | 'ready' | 'waiting';

export interface AstraCard {
  canFire: boolean;
  /** The card's main line, such as "Ready" or "Recharging 12s". */
  line: string;
  /** The small line under it, such as "Fire once" or "2 left, 80 tapas each". */
  note: string;
  pips: AstraPip[];
}

export function astraCard(
  astra: AstraView,
  champion: { name: string; state: ChampionState },
  tick: number,
  tickMillis: number,
): AstraCard {
  const blasts = astra.blasts ?? 1;
  const fired = astra.fired ?? (astra.used ? 1 : 0);
  const left = Math.max(0, blasts - fired);
  const cost = astra.tapasPerExtra ?? 0;
  const readyAt = astra.readyAtTick ?? null;
  const charging = left > 0 && readyAt !== null && tick < readyAt;
  const pips: AstraPip[] = Array.from({ length: blasts }, (_, i) =>
    i < fired ? 'spent' : i === fired ? (charging ? 'charging' : 'ready') : 'waiting',
  );
  const note = blasts === 1
    ? 'Fire once'
    : fired === 0
      ? `First free, then ${cost} tapas`
      : left > 0
        ? `${left} left, ${cost} tapas each`
        : `${astra.name} spent`;
  let line: string;
  if (left === 0) line = blasts === 1 ? 'Fired' : `All ${blasts} fired`;
  else if (champion.state === 'READY') line = `Land ${champion.name} first`;
  else if (champion.state === 'FALLEN') line = `Lost with ${champion.name}`;
  else if (charging) line = `Recharging ${Math.ceil(((readyAt as number) - tick) * tickMillis / 1000)}s`;
  else line = fired === 0 ? 'Ready' : `Ready, ${cost} tapas`;
  return { canFire: left > 0 && !charging && champion.state === 'ON_FIELD', line, note, pips };
}
