import type { ChurnView, Side, TreasureView } from './types';

const SIDES: Side[] = ['DEVA', 'ASURA'];
const MS_PER_HOUR = 3_600_000;

/**
 * Where the meter is at {@code nowMs}, worked out from the server's last settle for display
 * only. The server decides the real value; this just keeps the bar moving between reads.
 */
export function projectedProgress(churn: ChurnView, nowMs: number): number {
  let progress = churn.progress;
  let t = Date.parse(churn.asOf);
  if (nowMs <= t) return progress;
  const shifts = SIDES.map((s) => churn.sides[s])
    .filter((s) => s.shiftEndsAt !== null)
    .map((s) => ({ perHour: s.pullPerHour, endsMs: Date.parse(s.shiftEndsAt!) }));
  while (t < nowMs && progress < churn.limit) {
    const active = shifts.filter((s) => s.endsMs > t);
    if (active.length === 0) break;
    const until = Math.min(nowMs, ...active.map((s) => s.endsMs));
    const perHour = active.reduce((sum, s) => sum + s.perHour, 0);
    progress = Math.min(churn.limit, progress + (perHour * (until - t)) / MS_PER_HOUR);
    t = until;
  }
  return progress;
}

/** Meter points per hour pulling now, from both sides together. */
export function pullPerHourNow(churn: ChurnView, nowMs: number): number {
  if (projectedProgress(churn, nowMs) >= churn.limit) return 0;
  return SIDES.map((s) => churn.sides[s])
    .filter((s) => s.shiftEndsAt !== null && Date.parse(s.shiftEndsAt) > nowMs)
    .reduce((sum, s) => sum + s.pullPerHour, 0);
}

/**
 * The next moment the server will have news: a shift ends, a treasure rises or the meter
 * stops. Null when nothing is pulling.
 */
export function nextChangeMs(churn: ChurnView, nowMs: number): number | null {
  const ends = SIDES.map((s) => churn.sides[s].shiftEndsAt)
    .filter((e): e is string => e !== null)
    .map((e) => Date.parse(e));
  let next = ends.length > 0 ? Math.min(...ends) : Infinity;
  const progress = projectedProgress(churn, nowMs);
  const perHour = pullPerHourNow(churn, nowMs);
  const target = nextTreasure(churn)?.points;
  if (perHour > 0 && target !== undefined) {
    const goal = Math.min(target, churn.limit);
    next = Math.min(next, nowMs + ((goal - progress) / perHour) * MS_PER_HOUR);
  }
  return Number.isFinite(next) ? next : null;
}

export function nextTreasure(churn: ChurnView): TreasureView | undefined {
  return churn.treasures.find((t) => t.roseAt === null);
}

export function latestRisen(churn: ChurnView): TreasureView | undefined {
  return [...churn.treasures].reverse().find((t) => t.roseAt !== null);
}

/** Points as a percentage of the whole meter, like "3.2%" or "15%". */
export function percent(points: number, full: number): string {
  return `${((points / full) * 100).toFixed(1).replace(/\.0$/, '')}%`;
}

/**
 * Each side's share of the pull since the last treasure rose, which decides who gets the first
 * raid window on the next one. A tie goes to the player, as it does on the server.
 */
export function pullShare(churn: ChurnView): { deva: number; asura: number; devaLead: boolean } | null {
  const deva = churn.sides.DEVA.pullSinceLastTreasure;
  const asura = churn.sides.ASURA.pullSinceLastTreasure;
  const total = deva + asura;
  if (total <= 0) return null;
  const devaShare = Math.round((deva / total) * 100);
  return { deva: devaShare, asura: 100 - devaShare, devaLead: deva >= asura };
}
