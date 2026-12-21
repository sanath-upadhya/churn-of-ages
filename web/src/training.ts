import type { BatchView, CampView, TrainingBuilding, UnitSpecView } from './types';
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

/** Room left in the stable for riders, trained and queued. */
export function freeStalls(camp: CampView): number {
  return Math.max(0, camp.army.riderCap - camp.army.ridersUsed);
}

/** Room left in the siege workshop for siege units, built and queued. */
export function freeBays(camp: CampView): number {
  return Math.max(0, (camp.army.siegeCap ?? 0) - (camp.army.siegeUsed ?? 0));
}

/** Room left in the building's own cap: riders in the stable, siege units in the workshop. */
export function freeRoom(camp: CampView, building: TrainingBuilding): number {
  if (building === 'STABLE') return freeStalls(camp);
  if (building === 'SIEGE_WORKSHOP') return freeBays(camp);
  return Infinity;
}

/** The finished level of the building that trains these units; 0 when there is none yet. */
export function trainingLevel(camp: CampView, building: TrainingBuilding): number {
  if (building === 'STABLE') return camp.army.stableLevel;
  if (building === 'SIEGE_WORKSHOP') return camp.army.siegeLevel ?? 0;
  return camp.army.barracksLevel;
}

/** The batches one building is training: the barracks', the stable's or the siege workshop's. */
export function batchesAt(camp: CampView, units: UnitSpecView[], building: TrainingBuilding): BatchView[] {
  const where = new Map(units.map((u) => [u.type, u.trainedAt]));
  return camp.army.queue.filter((b) => (where.get(b.unitType) ?? 'BARRACKS') === building);
}

/** The most of this unit the player could queue right now, by space and by resources. */
export function maxTrainable(camp: CampView, unit: UnitSpecView, have: { grain: number; timber: number }): number {
  const bySpace = Math.min(
    Math.floor(freeSpace(camp) / unit.housing),
    freeRoom(camp, unit.trainedAt),
  );
  const byGrain = unit.grain > 0 ? Math.floor(have.grain / unit.grain) : Infinity;
  const byTimber = unit.timber > 0 ? Math.floor(have.timber / unit.timber) : Infinity;
  return Math.max(0, Math.min(bySpace, byGrain, byTimber));
}

/** Why the player can't queue `count` of this unit right now, or null if they can. */
export function trainBlocker(
  camp: CampView,
  unit: UnitSpecView,
  count: number,
  nowMs: number,
  units: UnitSpecView[] = [unit],
): string | null {
  const army = camp.army;
  if (unit.trainedAt === 'STABLE') {
    if (army.stableLevel < 1) return 'Build a stable first';
    if (unit.barracksLevel > army.stableLevel) return `Needs stable level ${unit.barracksLevel}`;
    if (batchesAt(camp, units, 'STABLE').length >= army.stableSlots) return 'Queue full';
    if (count > freeStalls(camp)) return freeStalls(camp) < 1 ? 'Stable full' : 'Not enough room in the stable';
  } else if (unit.trainedAt === 'SIEGE_WORKSHOP') {
    const level = army.siegeLevel ?? 0;
    if (level < 1) return 'Build a siege workshop first';
    if (unit.barracksLevel > level) return `Needs workshop level ${unit.barracksLevel}`;
    if (batchesAt(camp, units, 'SIEGE_WORKSHOP').length >= (army.siegeSlots ?? 0)) return 'Queue full';
    if (count > freeBays(camp)) return freeBays(camp) < 1 ? 'Workshop full' : 'Not enough room in the workshop';
  } else {
    if (army.barracksLevel < 1) return 'Build a barracks first';
    if (unit.barracksLevel > army.barracksLevel) return `Needs barracks level ${unit.barracksLevel}`;
    if (batchesAt(camp, units, 'BARRACKS').length >= army.queueSlots) return 'Queue full';
  }
  if (count * unit.housing > freeSpace(camp)) return freeSpace(camp) < unit.housing ? 'Army full' : 'Not enough army space';
  if (!canAfford(camp, { grain: unit.grain * count, timber: unit.timber * count }, nowMs)) return 'Not enough resources';
  return null;
}
