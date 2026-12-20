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

/** Kamadhenu waits on the warded altar; the seven-headed horse stands on the dais, held by snares. */
export function shoreFor(treasureKey: string | null | undefined): Shore {
  return treasureKey === 'UCHCHAIHSHRAVAS' ? DAIS : ALTAR;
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
