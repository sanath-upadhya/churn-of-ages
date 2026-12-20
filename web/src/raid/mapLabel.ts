// Whose ground the raid map shows, for its drawings and its corner label. No Phaser imports, so
// it can be unit tested with plain Node.
import type { Faction } from '../game/artKeys';
import type { RaidView } from './types';

/**
 * Whose camp is on the map: a replay is the rival's raid on your deva camp; every other raid is
 * yours on the asura rival's camp (or the shore altar it guards), so it shows the asura drawings.
 */
export function raidDefender(raid: Pick<RaidView, 'status'>): Faction {
  return raid.status === 'REPLAY' ? 'DEVA' : 'ASURA';
}

/** The name in the map's top left corner: your camp in a replay, else the place you are raiding. */
export function raidMapLabel(raid: Pick<RaidView, 'status' | 'target'>): string {
  if (raid.status === 'REPLAY') return 'Your camp';
  return raid.target === 'ALTAR' ? 'Shore altar' : 'Asura camp';
}
