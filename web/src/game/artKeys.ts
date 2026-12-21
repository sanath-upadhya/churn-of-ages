// Which approved drawing each building, troop and blast frame uses. No Phaser imports, so it
// can be unit tested with plain Node.
import type { BuildingType } from '../types';
import type { ArtKey } from './artManifest';

/** How a wall tile is drawn: part of a run along grid x, a run along grid y, or a corner post. */
export type WallRun = 'x' | 'y' | 'c';

const tileKey = (x: number, y: number): string => `${x},${y}`;

/** The set of tiles holding a wall, for looking up a wall's neighbours. */
export function wallTiles(buildings: { type: BuildingType; x: number; y: number }[]): Set<string> {
  return new Set(buildings.filter((b) => b.type === 'WALL').map((b) => tileKey(b.x, b.y)));
}

/**
 * A wall joins its neighbours: with walls only to its sides along x it is drawn as part of an
 * x run, likewise for y. A corner, a T, a crossing or a wall standing alone gets a post.
 */
export function wallRun(x: number, y: number, walls: Set<string>): WallRun {
  const alongX = walls.has(tileKey(x - 1, y)) || walls.has(tileKey(x + 1, y));
  const alongY = walls.has(tileKey(x, y - 1)) || walls.has(tileKey(x, y + 1));
  if (alongX && !alongY) return 'x';
  if (alongY && !alongX) return 'y';
  return 'c';
}

const SCAFFOLD_SIZES = new Set(['1x1', '2x2', '3x2', '3x3', '4x4']);

/**
 * How a poisoned tile is drawn: fully covered when at least two of its four neighbours are
 * poisoned too, so a patch reads as one stain, and thinner at the patch's edge.
 */
export function poisonArt(x: number, y: number, poisoned: Set<string>): 'poison-full' | 'poison-edge' {
  const around = [tileKey(x - 1, y), tileKey(x + 1, y), tileKey(x, y - 1), tileKey(x, y + 1)]
    .filter((k) => poisoned.has(k)).length;
  return around >= 2 ? 'poison-full' : 'poison-edge';
}

/** The set of poisoned tiles, for looking up a tile's neighbours. */
export function poisonTiles(tiles: { x: number; y: number }[]): Set<string> {
  return new Set(tiles.map((t) => tileKey(t.x, t.y)));
}

/** Whether any tile under a building is poisoned. */
export function onPoison(b: { x: number; y: number }, width: number, height: number, poisoned: Set<string>): boolean {
  for (let dx = 0; dx < width; dx++) {
    for (let dy = 0; dy < height; dy++) {
      if (poisoned.has(tileKey(b.x + dx, b.y + dy))) return true;
    }
  }
  return false;
}

/** Which side's camp a building belongs to; the asura rival's camp has its own drawings. */
export type Faction = 'DEVA' | 'ASURA';

/** The deva drawing for a finished building. */
function devaArt(b: { type: BuildingType; x: number; y: number }, walls: Set<string>): ArtKey {
  switch (b.type) {
    case 'SABHA':
      return 'sabha-0';
    case 'FIELDS':
      return 'fields-3';
    case 'TIMBER_YARD':
      return 'timber-yard';
    case 'BARRACKS':
      return 'barracks-0';
    case 'WALL':
      return `wall-${wallRun(b.x, b.y, walls)}` as ArtKey;
    case 'ROPE_POST':
      return 'rope-post-rest';
    case 'ALTAR':
      return 'altar-warded';
    case 'STABLE':
      return 'stable';
    case 'DAIS':
      return 'dais-horse';
    case 'SNARE':
      return 'snare-taut';
    case 'RITUAL_GROUND':
      return 'ritual-ground';
  }
}

/** The asura drawing for a finished building. The shore altar and dais are shared, so they have none. */
function asuraArt(b: { type: BuildingType; x: number; y: number }, walls: Set<string>): ArtKey {
  switch (b.type) {
    case 'SABHA':
      return 'asura-sabha-0';
    case 'FIELDS':
      return 'asura-fields-3';
    case 'TIMBER_YARD':
      return 'asura-timber-yard';
    case 'BARRACKS':
      return 'asura-barracks';
    case 'WALL':
      return `asura-wall-${wallRun(b.x, b.y, walls)}` as ArtKey;
    case 'ROPE_POST':
      return 'asura-rope-post-rest';
    case 'ALTAR':
      return 'altar-warded';
    case 'STABLE':
      return 'asura-stable';
    // The dais and the horse are shared, like the altar; the snares are the asuras' own.
    case 'DAIS':
      return 'dais-horse';
    case 'SNARE':
      return 'snare-taut';
    case 'RITUAL_GROUND':
      return 'asura-ritual-ground';
  }
}

/**
 * The drawing for a building at its finished level (level 0 means its first build is running),
 * in the look of the side whose camp it stands in. Scaffolding is the same for both sides.
 */
export function buildingArt(
  b: { type: BuildingType; x: number; y: number; level: number },
  size: { width: number; height: number },
  walls: Set<string>,
  faction: Faction = 'DEVA',
): ArtKey {
  if (b.level === 0) {
    const s = `${size.width}x${size.height}`;
    return (SCAFFOLD_SIZES.has(s) ? `scaffold-${s}` : 'scaffold-2x2') as ArtKey;
  }
  return faction === 'ASURA' ? asuraArt(b, walls) : devaArt(b, walls);
}

/** The drawing for a fighter on the raid map: the champion, or a troop by its type. */
export function fighterArt(f: { champion: boolean; type: string | null; name?: string }): ArtKey {
  if (f.champion || f.type === null) return f.name === 'Durjaya' ? 'durjaya-idle' : 'champion-idle';
  return `unit-${f.type}-idle` as ArtKey;
}

/** The drawn frames of an astra's blast: the Agneyastra's flame for Vira, the Vayavyastra's whirl for Durjaya. */
export function astraFrames(name: string): [ArtKey, ArtKey, ArtKey] {
  return name === 'Vayavyastra' ? ['gust-0', 'gust-1', 'gust-2'] : ['blast-0', 'blast-1', 'blast-2'];
}
