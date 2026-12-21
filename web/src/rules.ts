import type { BuildingSpecView, BuildingType, CampView, ResourceName } from './types';
import { projectedAmount } from './time';

// Client-side previews of the server's rules, used only to grey out buttons and tint the
// placement outline. The server checks everything again and has the final say.

export function sabhaLevel(camp: CampView): number {
  return camp.buildings.find((b) => b.type === 'SABHA')?.level ?? 0;
}

export function maxCount(spec: BuildingSpecView, camp: CampView): number {
  const level = sabhaLevel(camp);
  if (level < 1) return 0;
  return spec.maxCountBySabhaLevel[Math.min(level, spec.maxCountBySabhaLevel.length) - 1];
}

export function countOf(camp: CampView, type: BuildingType): number {
  return camp.buildings.filter((b) => b.type === type).length;
}

export function canAfford(
  camp: CampView,
  cost: { grain: number; timber: number; tapas?: number },
  nowMs: number,
): boolean {
  const have = (r: ResourceName) => Math.floor(projectedAmount(camp, r, nowMs));
  return have('GRAIN') >= cost.grain && have('TIMBER') >= cost.timber && have('TAPAS') >= (cost.tapas ?? 0);
}

export function builderFree(camp: CampView, nowMs: number): boolean {
  const busy = camp.buildings.filter(
    (b) => b.upgradeFinishesAt !== null && Date.parse(b.upgradeFinishesAt) > nowMs,
  ).length;
  return busy < camp.builders;
}

export function fits(
  camp: CampView,
  specs: Map<BuildingType, BuildingSpecView>,
  spec: BuildingSpecView,
  x: number,
  y: number,
): boolean {
  if (x < 0 || y < 0 || x + spec.width > camp.mapWidth || y + spec.height > camp.mapHeight) return false;
  // Nothing new goes on Halahala's poison.
  const poisoned = camp.poisoned ?? [];
  if (poisoned.some((t) => t.x >= x && t.x < x + spec.width && t.y >= y && t.y < y + spec.height)) return false;
  return camp.buildings.every((other) => {
    const o = specs.get(other.type)!;
    return !(x < other.x + o.width && other.x < x + spec.width && y < other.y + o.height && other.y < y + spec.height);
  });
}
