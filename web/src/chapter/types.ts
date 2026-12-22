// The JSON shapes for the current chapter's ending. They mirror server/src/main/java/.../api/ChapterViews.java.
import type { BattleUnitType, LossView } from '../raid/types';

/**
 * NOT_RISEN: the meter hasn't reached the chapter's treasure yet. AT_ALTAR: it waits at the shore altar.
 * HELD_BY_YOU / HELD_BY_RIVAL: one side has it in its camp. EVENT: an event such as the poison has
 * risen and not yet ended. WON: you held it to the end, or the event ended.
 */
export type ChapterStatus = 'NOT_RISEN' | 'AT_ALTAR' | 'HELD_BY_YOU' | 'HELD_BY_RIVAL' | 'EVENT' | 'WON';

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
  lootTapas: number;
  /** Ore they took, from chapter six. */
  lootOre?: number;
  yourLosses: LossView[];
  theirLosses: LossView[];
  seen: boolean;
  /** The asura champion if he led the raid (chapter three on), else null. */
  champion?: string | null;
  /** His astra, if he fired it, else null. */
  astra?: string | null;
  championFell?: boolean;
  /** Your walls it broke; they stay broken until you lay them again. */
  wallsBroken?: number;
  /** Of your fallen troops, those the Parijata tree brought back (chapter five, while you hold it). */
  yourReturned?: LossView[];
  /** How many times the asura champion fired his astra; from chapter five tapas buys a second. */
  astrasFired?: number;
  /** Tapas the rival paid for that second gust. */
  astraTapas?: number;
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
  /** Whether the chapter ends on an event, such as the poison, rather than a treasure you hold. */
  event: boolean;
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
  /** How many more hit points your walls have while you hold the treasure: Airavata's blessing. */
  wallBonusPercent?: number;
  holdMinutes: number;
  guards: GuardView[];
  defenses: DefenseView[];
  /** The chapters won so far, oldest first. */
  completed: CompletedView[];
  /** Halahala, the poison, in chapter three; null until it rises. */
  poison: PoisonView | null;
  /**
   * The chapter's side treasure, such as chapter five's Kaustubha gem; null or missing in a chapter
   * without one. While it is fought over, the fields above are its own and it has no hold timer.
   */
  side?: SideView | null;
  /**
   * While the asuras hold the chapter's treasure and may keep it (in chapter five, once you keep the
   * gem): when they keep it and the chapter ends. Null otherwise.
   */
  rivalKeepsAt?: string | null;
  /** From chapter five: what tapas buys your champion in a raid. Null before. */
  astras?: AstrasView | null;
  /** How much shorter its holder's builds, upgrades, wall raises and forge jobs are: the Kalpavriksha's 25. */
  buildTimeCutPercent?: number;
  /** The rival's next raid, when your watchtower sees it coming; null otherwise. */
  raidWarning?: RaidWarningView | null;
  /** In the finale, once the amrita has risen: when its countdown ends. Null otherwise. */
  countdownEndsAt?: string | null;
  /** Once the finale is over: WON if you held the amrita when the countdown ended, LOST if the asuras did. */
  outcome?: 'WON' | 'LOST' | null;
  /** In the finale: Svarbhanu's disguise and the watchtower level that sees through him. Null otherwise. */
  svarbhanu?: SvarbhanuView | null;
  /** In the finale: Mohini's ruse, which spellbinds half the asura guards for a while. Null otherwise. */
  mohini?: MohiniView | null;
  /** Once the finale is over: how the campaign went. Null before. */
  summary?: SummaryView | null;
}

/** How a finished campaign went. */
export interface SummaryView {
  outcome: 'WON' | 'LOST';
  difficulty: 'EASY' | 'NORMAL' | 'HARD' | null;
  /** Null on campaigns saved before their start was kept. */
  startedAt: string | null;
  endedAt: string | null;
  treasuresKept: number;
  treasuresRisen: number;
  raidsWon: number;
  raidsFought: number;
  raidsHeldOff: number;
  raidsDefended: number;
  svarbhanu: 'CAUGHT' | 'MISSED' | 'NOT_YET';
}

/** Mohini's ruse in the finale: once, for tapas, while the asuras hold the amrita. */
export interface MohiniView {
  canCall: boolean;
  calledAt: string | null;
  spellEndsAt: string | null;
  spellOn: boolean;
  tapas: number;
  spellMinutes: number;
}

/** Svarbhanu's disguise in the finale. */
export interface SvarbhanuView {
  status: 'NOT_YET' | 'CAUGHT' | 'MISSED';
  at: string | null;
  /** The watchtower level that sees through him at this difficulty. */
  needLevel: number;
  /** Your highest finished watchtower's level; 0 for none. */
  towerLevel: number;
  difficulty: string;
}

/**
 * A raid the watchtower sees coming: when it lands, whether it comes for your stores or for a
 * treasure you hold, and about how many troops it brings as things stand.
 */
export interface RaidWarningView {
  at: string;
  kind: 'LOOT' | 'TREASURE';
  troops: number;
  treasure: string | null;
  /** The rival's forge levels, which its raiders fight with (from chapter six). */
  weapons?: number;
  armor?: number;
}

/** The first astra blast in a raid is free; tapas buys more, up to maxBlasts, each after a recharge. */
export interface AstrasView {
  maxBlasts: number;
  tapasPerExtra: number;
  rechargeSeconds: number;
  /** True while you hold the Kaustubha gem, which halves the recharge and the tapas (already in the numbers). */
  gem?: boolean;
}

/** Where a chapter's side treasure stands. KEPT_BY_YOU / KEPT_BY_RIVAL once it has locked. */
export type SideStatus = 'NOT_RISEN' | 'AT_ALTAR' | 'HELD_BY_YOU' | 'HELD_BY_RIVAL' | 'KEPT_BY_YOU' | 'KEPT_BY_RIVAL';

/** A treasure that rises earlier in the chapter and locks to its holder when the chapter's own rises. */
export interface SideView {
  treasureKey: string;
  treasure: string;
  status: SideStatus;
  /** Whether it is the treasure being fought over now. */
  active: boolean;
  risesAtPercent: number;
  /** The chapter's own treasure, which locks it when it rises. */
  locksWithKey: string;
  locksWith: string;
  locksAtPercent: number;
}

/** The poison: the tiles it covers in each camp and how far it is contained. */
export interface PoisonView {
  roseAt: string;
  yourTiles: number;
  rivalTiles: number;
  /** When it next spreads one tile further in each camp; null once contained. */
  nextSpreadAt: string | null;
  yourOffered: number;
  rivalOffered: number;
  /** Containment points, from both sides together, that end it. */
  goal: number;
  /** Containment so far, from 0 to 100. */
  percent: number;
  /** Containment from which it spreads half as often. */
  slowAtPercent: number;
  containedAt: string | null;
  /** What one offering costs; each adds a point to containment and to your share. */
  offering: CostView;
  /** The most offerings at a time. */
  maxOffering: number;
  /** What cleansing one tile of your camp costs. */
  cleansing: CostView;
  /** How much harder the keeper's rope workers pull once it is contained. */
  blessingPercent: number;
  /** What happened while it was out, newest first. Missing from servers older than this. */
  events?: PoisonEventView[];
}

/** Something that happened while the poison was out. */
export interface PoisonEventView {
  at: string;
  kind: 'RIVAL_OFFERED' | 'RIVAL_CLEANSED' | 'REACHED_YOUR_BUILDING';
  count: number;
  /** The building it reached, for REACHED_YOUR_BUILDING. */
  building: string | null;
}

/** What something costs in grain, timber and tapas. */
export interface CostView {
  grain: number;
  timber: number;
  tapas: number;
}

/** A chapter you have won: its treasure is yours for good, or its event is over. */
export interface CompletedView {
  chapter: number;
  title: string;
  treasureKey: string;
  treasure: string;
  event: boolean;
  wonAt: string | null;
  grainBonusPercent: number;
  raidSpeedPercent: number;
  /** How much harder its keeper's rope workers pull. */
  pullBonusPercent: number;
  /** How many more hit points its keeper's walls have. */
  wallBonusPercent?: number;
  /** How much shorter its keeper's builds, upgrades, wall raises and forge jobs are. */
  buildTimeCutPercent?: number;
  /** Whether it is yours to keep: for an event, whether you keep what it leaves behind. */
  yours: boolean;
  /** The chapter's side treasure, if it had one, and whether you kept it. */
  sideTreasureKey?: string | null;
  sideTreasure?: string | null;
  sideYours?: boolean | null;
}
