// The JSON shapes for the rope post and the churn meter. They mirror
// server/src/main/java/.../api/ChurnViews.java. Meter values are points: 100 points = 1%.
import type { StateView } from '../types';

export type Side = 'DEVA' | 'ASURA';
export type TreasureKey =
  | 'KAMADHENU' | 'UCHCHAIHSHRAVAS' | 'HALAHALA' | 'AIRAVATA'
  | 'KAUSTUBHA' | 'PARIJATA' | 'KALPAVRIKSHA' | 'AMRITA';

export interface SideView {
  workers: number | null;
  pullPerHour: number;
  shiftStartedAt: string | null;
  shiftEndsAt: string | null;
  pullSinceLastTreasure: number;
  totalPull: number;
}

export interface TreasureView {
  key: TreasureKey;
  name: string;
  points: number;
  event: boolean;
  roseAt: string | null;
  devaPull: number | null;
  asuraPull: number | null;
  firstRaid: Side | null;
}

export interface RopePostView {
  built: boolean;
  level: number;
  workerSlots: number;
  grainPerWorker: number;
  pullPerWorkerPerHour: number;
  shiftSeconds: number;
}

export interface ChurnEventView {
  type: 'SHIFT_STARTED' | 'SHIFT_ENDED' | 'TREASURE_ROSE' | 'METER_STOPPED';
  at: string;
  side: Side | null;
  workers: number | null;
  endsAt: string | null;
  recalled: boolean | null;
  treasure: TreasureKey | null;
  firstRaid: Side | null;
  progress: number | null;
}

export interface ChurnView {
  playerSide: Side;
  progress: number;
  limit: number;
  meterFull: number;
  asOf: string;
  sides: Record<Side, SideView>;
  treasures: TreasureView[];
  ropePost: RopePostView;
  events: ChurnEventView[];
}

export interface ChurnStateView {
  serverTime: string;
  churn: ChurnView;
  state: StateView;
}
