// The JSON shapes the server sends. They mirror server/src/main/java/.../api/Views.java.

export type BuildingType = 'SABHA' | 'FIELDS' | 'TIMBER_YARD' | 'BARRACKS' | 'WALL' | 'ROPE_POST';
export type ResourceName = 'GRAIN' | 'TIMBER';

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
}

export interface EventView {
  type: 'BUILDING_PLACED' | 'UPGRADE_STARTED' | 'UPGRADE_FINISHED';
  at: string;
  buildingId: string;
  buildingType: BuildingType;
  level: number | null;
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

export interface CatalogView {
  buildings: BuildingSpecView[];
}

export interface ApiError {
  code: string;
  message: string;
}
