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

/**
 * The name in the map's top left corner: your camp in a replay, else the place you are raiding.
 * The horse's treasure raid is on the shore dais, which its snares give away; the gem's is on its
 * own altar, which its seal stones give away.
 */
export function raidMapLabel(raid: Pick<RaidView, 'status' | 'target'> & { structures?: { type: string }[] }): string {
  if (raid.status === 'REPLAY') return 'Your camp';
  if (raid.target !== 'ALTAR') return 'Asura camp';
  if (raid.structures?.some((s) => s.type === 'SEAL_STONE')) return 'Gem altar';
  if (raid.structures?.some((s) => s.type === 'TREE_ALTAR')) return 'Thorn hedge';
  if (raid.structures?.some((s) => s.type === 'KALPA_ALTAR')) return 'Tree altar';
  if (raid.structures?.some((s) => s.type === 'AMRITA_ALTAR')) return 'Amrita altar';
  return raid.structures?.some((s) => s.type === 'SNARE') ? 'Shore dais' : 'Shore altar';
}
