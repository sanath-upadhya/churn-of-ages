import type { ApiError, BuildingType, CatalogView, ForgeLine, StateView, UnitType } from './types';
import { authHeader, signOutIfRejected } from './auth/session';

export class CommandRefused extends Error {
  constructor(readonly error: ApiError) {
    super(error.message);
  }
}

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      // The signed-in player's token: the server finds their camp from it.
      ...authHeader(),
      ...init?.headers,
    },
  });
  if (!response.ok) {
    signOutIfRejected(response.status);
    let error: ApiError = { code: String(response.status), message: 'The server could not be reached.' };
    try {
      error = (await response.json()) as ApiError;
    } catch {
      // Not JSON: keep the generic message.
    }
    throw new CommandRefused(error);
  }
  return (await response.json()) as T;
}

/** The player's own settings, saved on their account (GET/PUT /api/settings). */
export interface SettingsView {
  artStyle: string;
}

export const api = {
  settings: () => request<SettingsView>('/api/settings'),
  saveSettings: (settings: SettingsView) =>
    request<SettingsView>('/api/settings', { method: 'PUT', body: JSON.stringify(settings) }),
  catalog: () => request<CatalogView>('/api/catalog'),
  state: () => request<StateView>('/api/state'),
  placeBuilding: (buildingType: BuildingType, x: number, y: number) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'PLACE_BUILDING', payload: { buildingType, x, y } }),
    }),
  placeWallRun: (x: number, y: number, toX: number, toY: number) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'PLACE_WALL_RUN', payload: { x, y, toX, toY } }),
    }),
  raiseWalls: (level: number) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'RAISE_WALLS', payload: { level } }),
    }),
  forgeUpgrade: (line: ForgeLine) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'FORGE_UPGRADE', payload: { line } }),
    }),
  moveBuilding: (buildingId: string, x: number, y: number) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'MOVE_BUILDING', payload: { buildingId, x, y } }),
    }),
  upgradeBuilding: (buildingId: string) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'UPGRADE_BUILDING', payload: { buildingId } }),
    }),
  trainUnits: (unitType: UnitType, count: number) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'TRAIN_UNITS', payload: { unitType, count } }),
    }),
  cancelTraining: (batchId: string) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'CANCEL_TRAINING', payload: { batchId } }),
    }),
};
