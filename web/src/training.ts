import type { CampView, UnitSpecView } from './types';
import { canAfford } from './rules';

// Client-side previews of the server's training rules, used only to grey out buttons and to
// show how many units fit. The server checks everything again and has the final say.

/** Trained and queued units as of nowMs, counting units whose timers ran out before the next refresh. */
export function trainedBy(camp: CampView, nowMs: number): Record<string, number> {
  const counts: Record<string, number> = { ...camp.army.units };
  for (const batch of camp.army.queue) {
    counts[batch.unitType] = (counts[batch.unitType] ?? 0) + finishedSoFar(batch, nowMs) - batch.delivered;
  }
  return counts;
}

/** How many units of a batch have finished by nowMs, by the server's finish times. */
export function finishedSoFar(
  batch: { count: number; startsAt: string; finishesAt: string; delivered: number },
  nowMs: number,
): number {
  const start = Date.parse(batch.startsAt);
  const end = Date.parse(batch.finishesAt);
  if (nowMs >= end) return batch.count;
  if (nowMs < start) return batch.delivered;
  const per = (end - start) / batch.count;
  return Math.max(batch.delivered, Math.min(batch.count, Math.floor((nowMs - start) / per)));
}

export function freeSpace(camp: CampView): number {
  return Math.max(0, camp.army.armySpace - camp.army.armyUsed);
}

/** The most of this unit the player could queue right now, by space and by resources. */
export function maxTrainable(camp: CampView, unit: UnitSpecView, have: { grain: number; timber: number }): number {
  const bySpace = Math.floor(freeSpace(camp) / unit.housing);
  const byGrain = unit.grain > 0 ? Math.floor(have.grain / unit.grain) : Infinity;
  const byTimber = unit.timber > 0 ? Math.floor(have.timber / unit.timber) : Infinity;
  return Math.max(0, Math.min(bySpace, byGrain, byTimber));
}

/** Why the player can't queue `count` of this unit right now, or null if they can. */
export function trainBlocker(camp: CampView, unit: UnitSpecView, count: number, nowMs: number): string | null {
  const army = camp.army;
  if (army.barracksLevel < 1) return 'Build a barracks first';
  if (unit.barracksLevel > army.barracksLevel) return `Needs barracks level ${unit.barracksLevel}`;
  if (army.queue.length >= army.queueSlots) return 'Queue full';
  if (count * unit.housing > freeSpace(camp)) return freeSpace(camp) < unit.housing ? 'Army full' : 'Not enough army space';
  if (!canAfford(camp, { grain: unit.grain * count, timber: unit.timber * count }, nowMs)) return 'Not enough resources';
  return null;
}
