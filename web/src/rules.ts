import type { BuildingSpecView, BuildingType, CampView, ResourceName } from './types';
import { projectedAmount } from './time';
import type { Tile } from './walls';

export { raiseAllSeconds, runTiles, type Tile } from './walls';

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
  cost: { grain: number; timber: number; tapas?: number; ore?: number },
  nowMs: number,
): boolean {
  const have = (r: ResourceName) => Math.floor(projectedAmount(camp, r, nowMs));
  return have('GRAIN') >= cost.grain && have('TIMBER') >= cost.timber && have('TAPAS') >= (cost.tapas ?? 0)
    && have('ORE') >= (cost.ore ?? 0);
}

export function builderFree(camp: CampView, nowMs: number): boolean {
  // A run of walls, or every wall raised together, keeps one builder busy.
  const jobs = new Set(
    camp.buildings
      .filter((b) => b.upgradeFinishesAt !== null && Date.parse(b.upgradeFinishesAt) > nowMs)
      .map((b) => b.job ?? b.id),
  );
  return jobs.size < camp.builders;
}

/** Whether every tile of a run is free ground, and the run stays within the walls left to place. */
export function runFits(
  camp: CampView,
  specs: Map<BuildingType, BuildingSpecView>,
  tiles: Tile[],
): boolean {
  const wall = specs.get('WALL');
  if (!wall) return false;
  if (tiles.length > maxCount(wall, camp) - countOf(camp, 'WALL')) return false;
  return tiles.every((t) => fits(camp, specs, wall, t.x, t.y));
}

/** The walls that "Raise every wall" would raise from this level: finished and not being built. */
export function wallsAtLevel(camp: CampView, level: number): number {
  return camp.buildings.filter((b) => b.type === 'WALL' && b.upgradeFinishesAt === null && b.level === level).length;
}

/** Whether a building fits at (x, y) once it is lifted from where it stands. */
export function fitsMoved(
  camp: CampView,
  specs: Map<BuildingType, BuildingSpecView>,
  id: string,
  x: number,
  y: number,
): boolean {
  const building = camp.buildings.find((b) => b.id === id);
  if (!building) return false;
  const without = { ...camp, buildings: camp.buildings.filter((b) => b.id !== id) };
  return fits(without, specs, specs.get(building.type)!, x, y);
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

/**
 * How long {@code seconds} of building or forging takes in this camp: the Kalpavriksha's holder
 * builds, upgrades, raises walls and forges a quarter faster. Mirrors Rules.quicker on the server.
 */
export function quickerSeconds(seconds: number, cutPercent: number | undefined): number {
  const cut = Math.min(cutPercent ?? 0, 90);
  return cut > 0 ? Math.floor((seconds * (100 - cut)) / 100) : seconds;
}
