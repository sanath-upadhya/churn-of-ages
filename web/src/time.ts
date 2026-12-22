import type { CampView, ResourceName } from './types';

/** "45s", "3m 05s", "1h 20m". */
export function formatDuration(totalSeconds: number): string {
  const s = Math.max(0, Math.ceil(totalSeconds));
  if (s < 60) return `${s}s`;
  const minutes = Math.floor(s / 60);
  const seconds = s % 60;
  if (minutes < 60) return `${minutes}m ${String(seconds).padStart(2, '0')}s`;
  const hours = Math.floor(minutes / 60);
  return `${hours}h ${String(minutes % 60).padStart(2, '0')}m`;
}

export function secondsUntil(iso: string, nowMs: number): number {
  return (Date.parse(iso) - nowMs) / 1000;
}

/**
 * What the player should see for a resource right now. Display only: the server works out
 * the real amount whenever it settles the camp.
 */
export function projectedAmount(camp: CampView, resource: ResourceName, nowMs: number): number {
  const stock = camp.resources[resource];
  const cap = storageCapOf(camp, resource);
  if (stock.amount >= cap) return stock.amount;
  const hours = Math.max(0, nowMs - Date.parse(stock.asOf)) / 3_600_000;
  return Math.min(cap, stock.amount + stock.ratePerHour * hours);
}

/** The most of a resource the camp can store: the Sabha caps grain, timber and ore, the ritual grounds tapas. */
export function storageCapOf(camp: CampView, resource: ResourceName): number {
  return resource === 'TAPAS' ? camp.tapasCap : camp.storageCap;
}
