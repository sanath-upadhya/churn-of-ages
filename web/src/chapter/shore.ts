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

/**
 * Kamadhenu waits on the warded altar; the seven-headed horse stands on the dais, held by snares;
 * Airavata waits on the altar inside a stockade.
 */
export function shoreFor(treasureKey: string | null | undefined): Shore {
  if (treasureKey === 'UCHCHAIHSHRAVAS') return DAIS;
  if (treasureKey === 'AIRAVATA') return STOCKADE;
  return ALTAR;
}

/** Whether a raid map is the horse's: snare stakes round the dais. */
export function isSnareMap(structures: { type: string }[]): boolean {
  return structures.some((s) => s.type === 'SNARE');
}

/** How many of a raid map's snares are cut, and how many there are. */
export function snaresCut(structures: { type: string; destroyed: boolean }[]): { cut: number; total: number } {
  const snares = structures.filter((s) => s.type === 'SNARE');
  return { cut: snares.filter((s) => s.destroyed).length, total: snares.length };
}
