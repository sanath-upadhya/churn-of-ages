// The JSON shapes for the current chapter's ending. They mirror server/src/main/java/.../api/ChapterViews.java.
import type { BattleUnitType, LossView } from '../raid/types';

/**
 * NOT_RISEN: the meter hasn't reached the chapter's treasure yet. AT_ALTAR: it waits at the shore altar.
 * HELD_BY_YOU / HELD_BY_RIVAL: one side has it in its camp. WON: you held it to the end.
 */
export type ChapterStatus = 'NOT_RISEN' | 'AT_ALTAR' | 'HELD_BY_YOU' | 'HELD_BY_RIVAL' | 'WON';

export interface GuardView {
  type: BattleUnitType;
  name: string;
  count: number;
}

/** One rival raid on your camp. `held` is true when your camp held and the rival lost. */
export interface DefenseView {
  id: string;
  at: string;
  held: boolean;
  tookTreasure: boolean;
  destructionPercent: number;
  lootGrain: number;
  lootTimber: number;
  yourLosses: LossView[];
  theirLosses: LossView[];
  seen: boolean;
}

export interface ChapterView {
  serverTime: string;
  /** The current chapter's number, from 1. */
  chapter: number;
  /** The current chapter's name. */
  title: string;
  /** The treasure that ends the chapter, as a key such as KAMADHENU. */
  treasureKey: string;
  treasure: string;
  status: ChapterStatus;
  roseAt: string | null;
  /** Whether the first raid window at the altar went to you. */
  playerWindow: boolean;
  windowEndsAt: string | null;
  /** Whether you may raid the altar right now. */
  altarOpen: boolean;
  altarRaidUnderWay: boolean;
  heldSince: string | null;
  holdEndsAt: string | null;
  nextRivalRaidAt: string | null;
  wonAt: string | null;
  grainBonusPercent: number;
  /** How much faster your raiders move while you hold the treasure, in percent. */
  raidSpeedPercent: number;
  holdMinutes: number;
  guards: GuardView[];
  defenses: DefenseView[];
  /** The chapters won so far, oldest first. */
  completed: CompletedView[];
}

/** A chapter you have won: its treasure is yours for good. */
export interface CompletedView {
  chapter: number;
  title: string;
  treasureKey: string;
  treasure: string;
  wonAt: string | null;
  grainBonusPercent: number;
  raidSpeedPercent: number;
}
