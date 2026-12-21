// Words for a chapter's side treasure, such as chapter five's Kaustubha gem, which locks to its
// holder when the chapter's own treasure rises. No React imports, so it can be unit tested with
// plain Node.
import type { ChapterView, CompletedView, SideView } from './types';

/** The side treasure while it is the one being fought over, else null. */
export function activeSide(chapter: Pick<ChapterView, 'side'>): SideView | null {
  return chapter.side?.active ? chapter.side : null;
}

/** When the side treasure locks, as said under it while it is fought over. */
export function locksLine(side: SideView): string {
  return `Whoever holds it when the ${lower(side.locksWith)} rises at ${side.locksAtPercent}% keeps it for good.`;
}

/** Once the side treasure has locked: who keeps it, and what that means for the chapter. */
export function keptLine(side: SideView): string | null {
  if (side.status === 'KEPT_BY_YOU') {
    return `The ${lower(side.treasure)} is yours for good, so the chapter ends when the ${lower(side.locksWith)} is kept by either side.`;
  }
  if (side.status === 'KEPT_BY_RIVAL') {
    return `The asuras kept the ${lower(side.treasure)}, so you need to keep the ${lower(side.locksWith)}.`;
  }
  return null;
}

/** What a won chapter with a side treasure leaves you, in one sentence. */
export function bothLine(c: Pick<CompletedView, 'treasure' | 'yours' | 'sideTreasure' | 'sideYours'>): string {
  const side = c.sideTreasure ? lower(c.sideTreasure) : null;
  const main = lower(c.treasure);
  if (!side) return c.yours ? `${c.treasure} is yours for good.` : `The asuras kept ${c.treasure}.`;
  if (c.yours && c.sideYours) return `You kept both the ${side} and the ${main}.`;
  if (c.yours) return `You kept the ${main}; the asuras kept the ${side}.`;
  if (c.sideYours) return `You kept the ${side}; the asuras kept the ${main}.`;
  return `The asuras kept the ${side} and the ${main}.`;
}

/** "Kaustubha gem" reads "Kaustubha gem" mid-sentence; only a leading "The" would need lowering. */
function lower(name: string): string {
  return name.replace(/^The /, '');
}
