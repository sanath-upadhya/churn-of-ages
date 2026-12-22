/** What the raid endpoints send back. Mirrors the server's RaidViews. */
import type { BuildingType, ForgeView, UnitType } from '../types';

/** Any unit in a battle, the rival's asura troops included. */
export type BattleUnitType = UnitType | 'DANAVA_WARRIOR' | 'DAITYA_SLINGER' | 'NIGHT_RAIDER' | 'ASHMA_YANTRA';

export type RaidTarget = 'CAMP' | 'ALTAR';

export type ChampionState = 'READY' | 'ON_FIELD' | 'FALLEN';
export type EndReason = 'TIME_UP' | 'RETREAT' | 'ALL_DESTROYED' | 'RAIDERS_GONE';

export interface TroopView {
  type: UnitType;
  name: string;
  brought: number;
  /** Still waiting to be dropped. */
  remaining: number;
  hitpoints: number;
  damagePerSecond: number;
  range: number;
}

export interface ChampionView {
  name: string;
  description: string;
  hitpoints: number;
  state: ChampionState;
}

export interface AstraView {
  name: string;
  description: string;
  /** Blast radius in tiles. */
  radius: number;
  /** Every blast allowed in this raid has been fired. */
  used: boolean;
  /** The latest blast's tick and spot. */
  firedAtTick: number | null;
  x: number | null;
  y: number | null;
  /** Blasts allowed in this raid, the free one included: more than 1 from chapter five, bought with tapas. */
  blasts?: number;
  /** Blasts fired so far. */
  fired?: number;
  rechargeTicks?: number;
  /** When the next blast may be fired; null with none left. */
  readyAtTick?: number | null;
  /** Tapas for each blast after the first, paid when the raid ends. */
  tapasPerExtra?: number;
}

/** Positions are in map tiles; fighters stand at fractional tiles. */
export interface FighterView {
  id: string;
  side: 'RAIDER' | 'DEFENDER';
  /** Null for the champion. */
  type: BattleUnitType | null;
  name: string;
  champion: boolean;
  x: number;
  y: number;
  hp: number;
  maxHp: number;
  /** True for a champion who wears the Kaustubha gem (chapter five). Older servers leave it out. */
  gem?: boolean;
}

export interface StructureView {
  id: string;
  type: BuildingType;
  name: string;
  x: number;
  y: number;
  width: number;
  height: number;
  level: number;
  hp: number;
  maxHp: number;
  destroyed: boolean;
}

export interface LossView {
  type: BattleUnitType;
  name: string;
  count: number;
}

export interface ResultView {
  reason: EndReason;
  victory: boolean;
  destructionPercent: number;
  sabhaDestroyed: boolean;
  lootGrain: number;
  lootTimber: number;
  /** Tapas taken from the defender's ritual grounds. */
  lootTapas: number;
  /** Ore taken from the defender's stores, from chapter six. */
  lootOre?: number;
  raiderLosses: LossView[];
  defenderLosses: LossView[];
  championFell: boolean;
  /** The defender's walls broken in the raid; they stay broken. */
  wallsBroken?: number;
  /** Tapas paid for astra blasts after the first (chapter five on). */
  astraTapas?: number;
  /** Fallen troops the Parijata tree brought back, for whichever side holds it (chapter five). */
  raiderReturned?: LossView[];
  defenderReturned?: LossView[];
}

export interface RaidView {
  id: string;
  /** REPLAY is a rival raid on your camp, played back from its record. */
  status: 'ACTIVE' | 'FINISHED' | 'REPLAY';
  /** CAMP: the rival's camp. ALTAR: the shore altar, where a treasure waits to be claimed. */
  target: RaidTarget;
  /** False when the raiders have no champion (asura raids). */
  hasChampion: boolean;
  /** How much faster than usual the raiders move, in percent: the seven-headed horse's bonus. */
  raiderSpeedPercent: number;
  serverTime: string;
  startedAt: string;
  endsAt: string;
  tick: number;
  durationTicks: number;
  tickMillis: number;
  mapWidth: number;
  mapHeight: number;
  dropZoneDepth: number;
  maxDrop: number;
  troops: TroopView[];
  champion: ChampionView;
  astra: AstraView;
  destructionPercent: number;
  lootGrain: number;
  lootTimber: number;
  lootTapas: number;
  lootOre?: number;
  /** The raider's forge levels, from chapter six: they make its troops and siege units stronger. */
  raiderForge?: ForgeView;
  fighters: FighterView[];
  structures: StructureView[];
  /** Tiles of the camp under Halahala; troops of either side on them lose hitpoints. Missing before chapter three. */
  poisoned?: { x: number; y: number }[];
  poisonDamagePerSecond?: number;
  /** In the finale, asura guards sitting out the raid under Mohini's spell; 0 or missing otherwise. */
  spellbound?: number;
  result: ResultView | null;
}

export interface CurrentRaidView {
  serverTime: string;
  raid: RaidView | null;
}

/** What the player has picked in the tray: a troop type to drop, the champion, or the astra to aim. */
export type RaidTool = { kind: 'troop'; unit: UnitType } | { kind: 'champion' } | { kind: 'astra' };

export type RaidInputBody =
  | { kind: 'DROP_TROOPS'; unit: UnitType; count: number; x: number; y: number }
  | { kind: 'DROP_CHAMPION'; x: number; y: number }
  | { kind: 'FIRE_ASTRA'; x: number; y: number }
  | { kind: 'RETREAT' };
