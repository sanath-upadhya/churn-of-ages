import type { PoisonEventView } from './types';

/** A raid on your camp, as the news list needs it. */
interface RaidNews {
  at: string;
  held: boolean;
  lootGrain: number;
  lootTimber: number;
  lootTapas: number;
  champion?: string | null;
}

/** What the building's poisoned tile is called in a sentence. */
const REACHED: Record<string, string> = { FIELDS: 'your fields', TIMBER_YARD: 'your timber yard' };

/**
 * The newest things that happened while the poison was out, newest first, as sentences: the
 * rival's offerings and cleansing, the poison reaching your fields, and raids on your camp
 * since it rose.
 */
export function poisonNews(
  events: PoisonEventView[],
  raids: RaidNews[],
  roseAt: string,
  most = 5,
): { at: string; text: string }[] {
  const news = events.map((e) => ({
    at: e.at,
    text:
      e.kind === 'RIVAL_OFFERED'
        ? `The asuras made ${e.count} ${e.count === 1 ? 'offering' : 'offerings'}.`
        : e.kind === 'RIVAL_CLEANSED'
          ? 'The asuras cleansed a tile of their camp.'
          : `The poison reached ${REACHED[e.building ?? ''] ?? 'one of your buildings'}.`,
  }));
  for (const r of raids) {
    if (Date.parse(r.at) < Date.parse(roseAt)) continue;
    const who = r.champion ?? null;
    if (r.held) {
      news.push({ at: r.at, text: who ? `${who}'s raid was held off.` : 'An asura raid was held off.' });
    } else {
      const loot = [`${r.lootGrain} grain`, `${r.lootTimber} timber`];
      if (r.lootTapas > 0) loot.push(`${r.lootTapas} tapas`);
      news.push({ at: r.at, text: `${who ?? 'The asuras'} raided: ${loot.join(', ')}.` });
    }
  }
  return news.sort((a, b) => Date.parse(b.at) - Date.parse(a.at)).slice(0, most);
}
