// The JSON shapes the server sends. They mirror server/src/main/java/.../api/Views.java.

/** ALTAR is the shore altar on the Kamadhenu raid map; nobody builds one in a camp. */
export type BuildingType = 'SABHA' | 'FIELDS' | 'TIMBER_YARD' | 'BARRACKS' | 'WALL' | 'ROPE_POST' | 'ALTAR';
export type ResourceName = 'GRAIN' | 'TIMBER';
export type UnitType = 'GUARDIAN' | 'SKY_ARCHER';

export interface BuildingView {
  id: string;
  type: BuildingType;
  x: number;
  y: number;
  level: number;
  upgradeFinishesAt: string | null;
}

export interface ResourceView {
  amount: number;
  ratePerHour: number;
  asOf: string;
}

export interface CampView {
  faction: 'DEVA' | 'ASURA';
  mapWidth: number;
  mapHeight: number;
  builders: number;
  buildersBusy: number;
  storageCap: number;
  buildings: BuildingView[];
  resources: Record<ResourceName, ResourceView>;
  army: ArmyView;
  /** Treasures from the churn the camp holds, such as KAMADHENU. */
  treasures: string[];
}

export interface BatchView {
  id: string;
  unitType: UnitType;
  count: number;
  delivered: number;
  startsAt: string;
  finishesAt: string;
  /** When the next unit of this batch joins the army. */
  nextUnitAt: string;
}

export interface ArmyView {
  units: Record<UnitType, number>;
  queue: BatchView[];
  /** Highest finished barracks level; 0 when there is none yet. */
  barracksLevel: number;
  armySpace: number;
  armyUsed: number;
  queueSlots: number;
}

export type EventView = BuildingEventView | TrainingEventView;

export interface BuildingEventView {
  type: 'BUILDING_PLACED' | 'UPGRADE_STARTED' | 'UPGRADE_FINISHED';
  at: string;
  buildingId: string;
  buildingType: BuildingType;
  level: number | null;
  finishesAt: string | null;
}

export interface TrainingEventView {
  type: 'TRAINING_STARTED' | 'UNITS_TRAINED' | 'TRAINING_CANCELLED';
  at: string;
  batchId: string;
  unitType: UnitType;
  count: number;
  finishesAt: string | null;
}

export interface StateView {
  serverTime: string;
  camp: CampView;
  events: EventView[];
}

export interface LevelView {
  level: number;
  grain: number;
  timber: number;
  buildSeconds: number;
  grainPerHour: number;
  timberPerHour: number;
  storageCap: number;
}

export interface BuildingSpecView {
  type: BuildingType;
  name: string;
  description: string;
  width: number;
  height: number;
  levels: LevelView[];
  maxCountBySabhaLevel: number[];
}

export interface UnitSpecView {
  type: UnitType;
  name: string;
  description: string;
  grain: number;
  timber: number;
  trainSeconds: number;
  housing: number;
  barracksLevel: number;
  hitpoints: number;
  damagePerSecond: number;
  range: number;
}

export interface BarracksLevelSpecView {
  level: number;
  armySpace: number;
  queueSlots: number;
}

export interface CatalogView {
  buildings: BuildingSpecView[];
  training: {
    units: UnitSpecView[];
    barracksLevels: BarracksLevelSpecView[];
  };
}

export interface ApiError {
  code: string;
  message: string;
}
