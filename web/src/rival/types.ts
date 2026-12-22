/** What GET /api/rival sends back. Mirrors the server's RivalViews. */

export type Difficulty = 'EASY' | 'NORMAL' | 'HARD';
export type RivalMoveKind = 'BUILD' | 'UPGRADE' | 'TRAIN' | 'ROPE_SHIFT' | 'REARRANGE' | 'WALLS' | 'RAISE_WALLS'
  | 'FORGE_WEAPONS' | 'FORGE_ARMOR';

export interface RivalBuildingView {
  id: string;
  type: string;
  name: string;
  level: number;
  /** Set while the building is going up a level. */
  upgradeFinishesAt: string | null;
}

export interface RivalUnitCountView {
  type: string;
  name: string;
  trained: number;
  inTraining: number;
}

export interface RivalArmyView {
  units: RivalUnitCountView[];
  inTraining: number;
  barracksLevel: number;
  armySpace: number;
  armyUsed: number;
}

/** Meter points: 100 points is 1% of the meter. */
export interface RivalRopeView {
  workers: number | null;
  pullPerHour: number;
  shiftEndsAt: string | null;
  totalPull: number;
  pullSinceLastTreasure: number;
  playerTotalPull: number;
  playerPullSinceLastTreasure: number;
  meterProgress: number;
  meterLimit: number;
}

export interface RivalMoveView {
  at: string;
  kind: RivalMoveKind;
  text: string;
}

export interface RivalView {
  serverTime: string;
  difficulty: Difficulty;
  campLevel: number;
  buildings: RivalBuildingView[];
  army: RivalArmyView;
  rope: RivalRopeView;
  /** Newest first. */
  recentMoves: RivalMoveView[];
  nextTurnAt: string;
}
