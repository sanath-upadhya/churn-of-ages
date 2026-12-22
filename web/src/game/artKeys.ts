// Which approved drawing each building, troop and blast frame uses. No Phaser imports, so it
// can be unit tested with plain Node.
import type { BuildingType } from '../types';
import type { ArtKey } from './artManifest';

/** How a wall tile is drawn: part of a run along grid x, a run along grid y, or a corner post. */
export type WallRun = 'x' | 'y' | 'c';

const tileKey = (x: number, y: number): string => `${x},${y}`;

/** The set of tiles holding a wall, for looking up a wall's neighbours. */
export function wallTiles(buildings: { type: BuildingType; x: number; y: number }[]): Set<string> {
  return new Set(buildings.filter((b) => joins(b.type)).map((b) => tileKey(b.x, b.y)));
}

/**
 * Walls, the stakes and gate of the stockade round Airavata's altar, and the thorn hedge and gate
 * round the Parijata tree, join their neighbours.
 */
function joins(type: BuildingType): boolean {
  return type === 'WALL' || type === 'STOCKADE' || type === 'STOCKADE_GATE' || type === 'THORN_HEDGE'
    || type === 'THORN_GATE';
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
    case 'SIEGE_WORKSHOP':
      return 'siege-workshop';
    case 'STOCKADE':
      return `stockade-${wallRun(b.x, b.y, walls)}` as ArtKey;
    case 'STOCKADE_GATE':
      return 'stockade-gate';
    case 'GEM_ALTAR':
      return 'gem-altar';
    case 'SEAL_STONE':
      return 'seal-stone';
    case 'TREE_ALTAR':
      return 'tree-altar';
    case 'THORN_HEDGE':
      return `hedge-${wallRun(b.x, b.y, walls)}` as ArtKey;
    case 'THORN_GATE':
      return 'hedge-gate';
    case 'ORE_PIT':
      return 'ore-pit';
    case 'FORGE':
      return 'forge';
    case 'WATCHTOWER':
      return 'watchtower';
    // The Kalpavriksha's altar is shared; the fire braziers round it are the asuras' own.
    case 'KALPA_ALTAR':
      return 'kalpa-altar';
    case 'FIRE_BRAZIER':
      return 'fire-brazier';
    // The amrita's altar is shared, like the other altars.
    case 'AMRITA_ALTAR':
      return 'amrita-altar';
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
    case 'SIEGE_WORKSHOP':
      return 'asura-siege-workshop';
    // The stockade stands only round Airavata's altar, and is the asuras' own.
    case 'STOCKADE':
      return `stockade-${wallRun(b.x, b.y, walls)}` as ArtKey;
    case 'STOCKADE_GATE':
      return 'stockade-gate';
    // The gem's altar is shared like the others; the seal stones are the asuras' own.
    case 'GEM_ALTAR':
      return 'gem-altar';
    case 'SEAL_STONE':
      return 'seal-stone';
    // The tree's altar is shared; the thorn hedge round it is the asuras' own.
    case 'TREE_ALTAR':
      return 'tree-altar';
    case 'THORN_HEDGE':
      return `hedge-${wallRun(b.x, b.y, walls)}` as ArtKey;
    case 'THORN_GATE':
      return 'hedge-gate';
    case 'ORE_PIT':
      return 'asura-ore-pit';
    case 'FORGE':
      return 'asura-forge';
    // Only the devas raise a watchtower.
    case 'WATCHTOWER':
      return 'watchtower';
    // The Kalpavriksha's altar is shared; the fire braziers round it are the asuras' own.
    case 'KALPA_ALTAR':
      return 'kalpa-altar';
    case 'FIRE_BRAZIER':
      return 'fire-brazier';
    // The amrita's altar is shared, like the other altars.
    case 'AMRITA_ALTAR':
      return 'amrita-altar';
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
  blessed = false,
): ArtKey {
  if (b.level === 0) {
    const s = `${size.width}x${size.height}`;
    return (SCAFFOLD_SIZES.has(s) ? `scaffold-${s}` : 'scaffold-2x2') as ArtKey;
  }
  // A deva camp that holds Airavata has his blessing on its walls: white coping and ivory tusks.
  if (blessed && faction === 'DEVA' && b.type === 'WALL') return `blessed-wall-${wallRun(b.x, b.y, walls)}` as ArtKey;
  return faction === 'ASURA' ? asuraArt(b, walls) : devaArt(b, walls);
}

type FighterLook = { champion: boolean; type: string | null; name?: string; gem?: boolean };

/** The drawing for a fighter on the raid map: the champion, or a troop by its type. */
export function fighterArt(f: FighterLook): ArtKey {
  return `${fighterBase(f)}-idle` as ArtKey;
}

/**
 * The first part of a fighter's drawing names: its poses add -idle, -walk1, -walk2, -attack. A
 * champion who wears the Kaustubha gem has drawings of their own, with the gem on the chest.
 */
export function fighterBase(f: FighterLook): string {
  if (f.champion || f.type === null) {
    const base = f.name === 'Durjaya' ? 'durjaya' : 'champion';
    return f.gem ? `${base}-gem` : base;
  }
  return `unit-${f.type}`;
}

/** What a fighter is doing, as far as the map can tell from one look to the next. */
export type FighterMode = 'idle' | 'walk' | 'fight' | 'astra';

/** Milliseconds each walking frame and each blow shows for. */
export const WALK_FRAME_MS = 180;
export const BLOW_FRAME_MS = 320;

/**
 * The drawing for a fighter at {@code timeMs}: it steps between its two walking frames while it
 * moves, swings between its blow and standing poses while it fights, and raises its hand while a
 * champion's astra lands. Only champions have the astra pose.
 */
export function fighterFrame(base: string, mode: FighterMode, timeMs: number): ArtKey {
  switch (mode) {
    case 'walk':
      return `${base}-${Math.floor(timeMs / WALK_FRAME_MS) % 2 === 0 ? 'walk1' : 'walk2'}` as ArtKey;
    case 'fight':
      return `${base}-${Math.floor(timeMs / BLOW_FRAME_MS) % 2 === 0 ? 'attack' : 'idle'}` as ArtKey;
    case 'astra':
      return (base === 'champion' || base === 'durjaya' || base.endsWith('-gem')
        ? `${base}-astra` : `${base}-attack`) as ArtKey;
    default:
      return `${base}-idle` as ArtKey;
  }
}

/** The drawn frames of an astra's blast: the Agneyastra's flame for Vira, the Vayavyastra's whirl for Durjaya. */
export function astraFrames(name: string): [ArtKey, ArtKey, ArtKey] {
  return name === 'Vayavyastra' ? ['gust-0', 'gust-1', 'gust-2'] : ['blast-0', 'blast-1', 'blast-2'];
}
