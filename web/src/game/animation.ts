// Which drawing an animated building shows at a given moment. No Phaser imports, so it can be
// unit tested with plain Node. The scene asks for the frame every tick and swaps the texture
// only when it changes; the server knows nothing about any of this.
import type { BuildingType } from '../types';
import type { Faction } from './artKeys';
import type { ArtKey } from './artManifest';

/** A looping animation: drawings shown in turn, each for its own number of milliseconds. */
export interface Animation {
  frames: readonly ArtKey[];
  durations: readonly number[];
  /** Shifts where in the loop this building starts, so neighbours don't move in step. */
  offsetMs: number;
  /** The one drawing shown instead when the player has asked for reduced motion. */
  still: ArtKey;
}

/** Crops sprout, grow and ripen, then stand ripe for a while before the next planting. */
const CROPS: Omit<Animation, 'offsetMs'> = {
  frames: ['fields-0', 'fields-1', 'fields-2', 'fields-3'],
  durations: [1500, 2500, 3000, 7000],
  still: 'fields-3',
};

/** The Sabha's flag waving in the wind: there and back through its three drawings. */
const FLAG: Omit<Animation, 'offsetMs'> = {
  frames: ['sabha-0', 'sabha-1', 'sabha-2', 'sabha-1'],
  durations: [260, 260, 260, 260],
  still: 'sabha-0',
};

/** Vasuki's tail rippling while the player's workers pull it: a wave travelling to the tip. */
const TAIL: Omit<Animation, 'offsetMs'> = {
  frames: ['rope-post-pull-1', 'rope-post-pull-2', 'rope-post-pull-3'],
  durations: [170, 170, 170],
  still: 'rope-post-pull-2',
};

/** The barracks' pennant fluttering: a ripple running from the pole to the tip, looped. */
const PENNANT: Omit<Animation, 'offsetMs'> = {
  frames: ['barracks-0', 'barracks-1', 'barracks-2', 'barracks-3'],
  durations: [150, 150, 150, 150],
  still: 'barracks-0',
};

/** A builder hammering a stone: raise the mallet, swing, strike (with a spark), follow through. */
const BUILDER: Omit<Animation, 'offsetMs'> = {
  frames: ['builder-raise', 'builder-swing', 'builder-strike', 'builder-follow'],
  durations: [240, 70, 140, 150],
  still: 'builder-raise',
};

/** The second builder, from chapter two: the same hammering in an indigo headcloth. */
const SECOND_BUILDER: Omit<Animation, 'offsetMs'> = {
  frames: ['builder2-raise', 'builder2-swing', 'builder2-strike', 'builder2-follow'],
  durations: BUILDER.durations,
  still: 'builder2-raise',
};

/** The asura fields: red millet sprouting, growing and ripening on the same timing as the devas'. */
const ASURA_CROPS: Omit<Animation, 'offsetMs'> = {
  frames: ['asura-fields-0', 'asura-fields-1', 'asura-fields-2', 'asura-fields-3'],
  durations: CROPS.durations,
  still: 'asura-fields-3',
};

/** The asura Sabha's banner waving: there and back through its three drawings. */
const ASURA_BANNER: Omit<Animation, 'offsetMs'> = {
  frames: ['asura-sabha-0', 'asura-sabha-1', 'asura-sabha-2', 'asura-sabha-1'],
  durations: FLAG.durations,
  still: 'asura-sabha-0',
};

/** A small, stable number from a building's tile, used to spread start times. */
function seed(x: number, y: number): number {
  return ((x * 73856093) ^ (y * 19349663)) >>> 0;
}

/**
 * The animation for a finished building, or null when it stands still. `pulling` is true while
 * the player's own rope shift is running. Buildings whose first build hasn't finished show
 * scaffolding and don't move. `faction` is the side whose camp it stands in: the asura camp
 * animates its fields and its Sabha's banner. Its barracks has no pennant frames, and its rope
 * post would only move during the rival's own rope shift, which a raid doesn't show, so both
 * stand still.
 */
export function buildingAnimation(
  b: { type: BuildingType; x: number; y: number; level: number },
  pulling: boolean,
  faction: Faction = 'DEVA',
): Animation | null {
  if (b.level === 0) return null;
  const s = seed(b.x, b.y);
  const looped = (a: Omit<Animation, 'offsetMs'>): Animation => ({ ...a, offsetMs: s % loopLength(a.durations) });
  if (faction === 'ASURA') {
    switch (b.type) {
      case 'FIELDS':
        return looped(ASURA_CROPS);
      case 'SABHA':
        return looped(ASURA_BANNER);
      default:
        return null;
    }
  }
  switch (b.type) {
    case 'FIELDS':
      return looped(CROPS);
    case 'SABHA':
      return looped(FLAG);
    case 'ROPE_POST':
      return pulling ? { ...TAIL, offsetMs: 0 } : null;
    case 'BARRACKS':
      return looped(PENNANT);
    default:
      return null;
  }
}

/**
 * The hammering builder shown in front of a building while its timer runs (a first build or an
 * upgrade), or null when nothing is being built there. `second` picks the second builder, who
 * joins in chapter two.
 */
export function builderAnimation(
  b: { x: number; y: number; upgradeFinishesAt: string | null },
  second = false,
): Animation | null {
  if (b.upgradeFinishesAt === null) return null;
  const look = second ? SECOND_BUILDER : BUILDER;
  return { ...look, offsetMs: seed(b.x, b.y) % loopLength(look.durations) };
}

/**
 * Which builds the second builder works on: every build after the first, taking builds in the
 * order their timers end, so each builder keeps to one site while it lasts.
 */
export function secondBuilderSites(
  buildings: readonly { id: string; upgradeFinishesAt: string | null }[],
): Set<string> {
  const building = buildings
    .filter((b) => b.upgradeFinishesAt !== null)
    .sort((a, b) => Date.parse(a.upgradeFinishesAt!) - Date.parse(b.upgradeFinishesAt!) || a.id.localeCompare(b.id));
  return new Set(building.slice(1).map((b) => b.id));
}

/**
 * Where a builder stands, in grid units: on the ground just in front of the footprint's front
 * left edge, or just inside it when that edge is the front of the map.
 */
export function builderSpot(
  b: { x: number; y: number },
  size: { width: number; height: number },
  mapHeight: number,
): { x: number; y: number } {
  const front = b.y + size.height;
  return { x: b.x + size.width * 0.45, y: front + 0.55 <= mapHeight - 0.2 ? front + 0.55 : front - 0.35 };
}

function loopLength(durations: readonly number[]): number {
  return durations.reduce((a, b) => a + b, 0);
}

/** The drawing to show at `timeMs` (any steadily increasing clock, such as the scene's). */
export function frameAt(anim: Animation, timeMs: number): ArtKey {
  const total = loopLength(anim.durations);
  if (total <= 0) return anim.frames[0];
  let t = (((timeMs + anim.offsetMs) % total) + total) % total;
  for (let i = 0; i < anim.frames.length; i++) {
    if (t < anim.durations[i]) return anim.frames[i];
    t -= anim.durations[i];
  }
  return anim.frames[anim.frames.length - 1];
}
