import type { ApiError, BuildingType, CatalogView, StateView } from './types';

const PLAYER_KEY = 'churnofages.playerId';

/**
 * Until sign-in is reused from the poker app, each browser gets its own random player id.
 * Clearing site data starts a new camp.
 */
function playerId(): string {
  let id = localStorage.getItem(PLAYER_KEY);
  if (!id) {
    id = crypto.randomUUID();
    localStorage.setItem(PLAYER_KEY, id);
  }
  return id;
}

export class CommandRefused extends Error {
  constructor(readonly error: ApiError) {
    super(error.message);
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      'X-Player-Id': playerId(),
      ...init?.headers,
    },
  });
  if (!response.ok) {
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

export const api = {
  catalog: () => request<CatalogView>('/api/catalog'),
  state: () => request<StateView>('/api/state'),
  placeBuilding: (buildingType: BuildingType, x: number, y: number) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'PLACE_BUILDING', payload: { buildingType, x, y } }),
    }),
  upgradeBuilding: (buildingId: string) =>
    request<StateView>('/api/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'UPGRADE_BUILDING', payload: { buildingId } }),
    }),
};
