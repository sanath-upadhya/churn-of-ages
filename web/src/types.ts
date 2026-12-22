// The JSON shapes the server sends. They mirror server/src/main/java/.../api/Views.java.

/** ALTAR is the shore altar on a treasure's raid map; nobody builds one in a camp. */
export type BuildingType =
  | 'SABHA' | 'FIELDS' | 'TIMBER_YARD' | 'BARRACKS' | 'WALL' | 'ROPE_POST' | 'ALTAR' | 'STABLE' | 'DAIS' | 'SNARE'
  | 'RITUAL_GROUND' | 'SIEGE_WORKSHOP' | 'STOCKADE' | 'STOCKADE_GATE' | 'GEM_ALTAR' | 'SEAL_STONE'
  | 'TREE_ALTAR' | 'THORN_HEDGE' | 'THORN_GATE' | 'ORE_PIT' | 'FORGE' | 'WATCHTOWER'
  | 'KALPA_ALTAR' | 'FIRE_BRAZIER' | 'AMRITA_ALTAR';
/** Tapas comes with chapter three: the ritual ground makes and stores it. Ore comes with chapter six, from the ore pit. */
export type ResourceName = 'GRAIN' | 'TIMBER' | 'TAPAS' | 'ORE';
export type UnitType = 'GUARDIAN' | 'SKY_ARCHER' | 'GANDHARVA_RIDER' | 'GAJA_RAM';

export interface BuildingView {
  id: string;
  type: BuildingType;
  x: number;
  y: number;
  level: number;
  upgradeFinishesAt: string | null;
  /** The shared builder job this build is part of, such as a run of walls; null when it is its own. */
  job?: string | null;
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
  /** The most grain, timber and ore the camp can store, set by the Sabha. */
  storageCap: number;
  /** The most tapas the camp can store: what its ritual grounds hold, 0 without one. */
  tapasCap: number;
  buildings: BuildingView[];
  resources: Record<ResourceName, ResourceView>;
  army: ArmyView;
  /** Treasures from the churn the camp holds, such as KAMADHENU. */
  treasures: string[];
  /** How much shorter builds, upgrades, wall raises and forge jobs are: 25 for the Kalpavriksha's holder. */
  buildTimeCutPercent?: number;
  /** Tiles Halahala's poison covers in chapter three. */
  poisoned: TileView[];
}

export interface TileView {
  x: number;
  y: number;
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
  /** The barracks queue's batch slots. */
  queueSlots: number;
  /** Finished stable level; 0 when there is none yet. */
  stableLevel: number;
  /** How many riders the stable holds, trained and queued. */
  riderCap: number;
  ridersUsed: number;
  /** The stable queue's batch slots. */
  stableSlots: number;
  /** Finished siege workshop level; 0 when there is none yet. */
  siegeLevel?: number;
  /** How many siege units the workshop holds, built and queued. */
  siegeCap?: number;
  siegeUsed?: number;
  /** The workshop queue's batch slots. */
  siegeSlots?: number;
  /** The forge's weapon and armour levels, from chapter six. */
  forge?: ForgeView;
}

export type ForgeLine = 'WEAPONS' | 'ARMOR';

/** One job at a time: {@code job} is the line being forged, with when it ends. */
export interface ForgeView {
  weapons: number;
  armor: number;
  job: ForgeLine | null;
  jobFinishesAt: string | null;
}

/** A building that trains units, each with its own queue. */
export type TrainingBuilding = 'BARRACKS' | 'STABLE' | 'SIEGE_WORKSHOP';

export type EventView = BuildingEventView | TrainingEventView;

export interface BuildingEventView {
  type: 'BUILDING_PLACED' | 'UPGRADE_STARTED' | 'UPGRADE_FINISHED' | 'WALLS_PLACED' | 'WALLS_RAISED' | 'BUILDING_MOVED'
    | 'FORGE_STARTED' | 'FORGE_FINISHED';
  at: string;
  /** For a run of walls or walls raised together, the shared builder job. For a forge job, the line. */
  buildingId: string;
  buildingType: BuildingType;
  level: number | null;
  finishesAt: string | null;
  /** How many walls a run or a raise covered. */
  count?: number | null;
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
  /** Only the ritual ground makes and stores tapas. */
  tapasPerHour: number;
  tapasStorage: number;
  /** Ore this level costs (the forge's later levels); 0 for most. Missing from older servers. */
  ore?: number;
  /** Only the ore pit digs ore. */
  orePerHour?: number;
  /** For a watchtower: how far ahead this level sees the rival's raids coming. */
  warningSeconds?: number;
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
  /** The building that trains it; barracksLevel is that building's level that unlocks it. */
  trainedAt: TrainingBuilding;
}

export interface StableLevelSpecView {
  level: number;
  riders: number;
  queueSlots: number;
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
    stableLevels: StableLevelSpecView[];
    siegeLevels?: { level: number; units: number; queueSlots: number }[];
  };
  /** The forge's levels, each line alike, and how much each level adds. */
  forge?: ForgeCatalogView;
}

export interface ForgeCatalogView {
  levels: { level: number; grain: number; timber: number; ore: number; seconds: number }[];
  percentPerLevel: number;
}

export interface ApiError {
  code: string;
  message: string;
}
