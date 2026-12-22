// Where a chapter's treasure waits to be claimed, in words. No React imports, so it can be unit
// tested with plain Node.

export interface Shore {
  /** The place, as in "risen at the shore altar". */
  place: string;
  /** Its short name, for the raid target buttons and the map's corner. */
  short: string;
  /** What wins the raid. */
  goal: string;
  /** The button that starts the raid. */
  raid: string;
}

const ALTAR: Shore = {
  place: 'the shore altar',
  short: 'Shore altar',
  goal: "Break the altar's ward to claim the treasure.",
  raid: 'Raid the altar',
};

const DAIS: Shore = {
  place: 'the shore dais',
  short: 'Shore dais',
  goal: 'Cut all three asura snares to free the horse.',
  raid: 'Raid the dais',
};

const STOCKADE: Shore = {
  place: "the shore altar, inside the asuras' stockade",
  short: 'Shore stockade',
  goal: "Break through the stockade, where rams help most, then break the altar's ward to claim him.",
  raid: 'Raid the stockade',
};

const HEDGE: Shore = {
  place: "the shore altar, inside the asuras' thorn hedge",
  short: 'Thorn hedge',
  goal: "Break through the thorn hedge, where rams help most, then break the altar's ward to claim the tree.",
  raid: 'Raid the hedge',
};

const BRAZIERS: Shore = {
  place: 'the shore altar, ringed by asura fire braziers',
  short: 'Tree altar',
  goal: "Put out the fire braziers that heal the guards, then break the altar's ward to claim the tree.",
  raid: 'Raid the tree altar',
};

const AMRITA: Shore = {
  place: "the shore altar, inside the asuras' stockade",
  short: 'Amrita altar',
  goal: "Break through the stockade, then break the altar's ward to take the pot. Durjaya guards it.",
  raid: 'Raid the amrita altar',
};

const GEM: Shore = {
  place: 'the gem altar',
  short: 'Gem altar',
  goal: 'Break all three asura seal stones to free the gem.',
  raid: 'Raid the gem altar',
};

/**
 * Kamadhenu waits on the warded altar; the seven-headed horse stands on the dais, held by snares;
 * Airavata waits on the altar inside a stockade; the Kaustubha gem floats over its own altar,
 * bound by seal stones; the Parijata tree grows from its altar inside a thorn hedge; the
 * Kalpavriksha grows from its altar among asura fire braziers; the amrita's pot waits on its altar
 * inside a stockade, as Airavata did.
 */
export function shoreFor(treasureKey: string | null | undefined): Shore {
  if (treasureKey === 'UCHCHAIHSHRAVAS') return DAIS;
  if (treasureKey === 'KAUSTUBHA') return GEM;
  if (treasureKey === 'PARIJATA') return HEDGE;
  if (treasureKey === 'AIRAVATA') return STOCKADE;
  if (treasureKey === 'KALPAVRIKSHA') return BRAZIERS;
  if (treasureKey === 'AMRITA') return AMRITA;
  return ALTAR;
}

/** What binds a treasure on its raid map: the horse's snare stakes or the gem's seal stones. */
const BONDS = new Set(['SNARE', 'SEAL_STONE']);

/**
 * Whether a raid map is won by breaking what binds the treasure, not by a share of destruction:
 * the horse's snare stakes round the dais, or the gem's seal stones round its altar.
 */
export function isSnareMap(structures: { type: string }[]): boolean {
  return structures.some((s) => BONDS.has(s.type));
}

/** Whether a raid map is the gem's: seal stones round its altar. */
export function isSealMap(structures: { type: string }[]): boolean {
  return structures.some((s) => s.type === 'SEAL_STONE');
}

/** How many of a raid map's snares (or seal stones) are broken, and how many there are. */
export function snaresCut(structures: { type: string; destroyed: boolean }[]): { cut: number; total: number } {
  const snares = structures.filter((s) => BONDS.has(s.type));
  return { cut: snares.filter((s) => s.destroyed).length, total: snares.length };
}
