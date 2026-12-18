import { request } from '../api';
import type { UnitType } from '../types';
import type { CurrentRaidView, RaidInputBody, RaidView } from './types';

export const raidApi = {
  current: () => request<CurrentRaidView>('/api/raids/current'),
  start: (units: Partial<Record<UnitType, number>>) =>
    request<RaidView>('/api/raids', { method: 'POST', body: JSON.stringify({ units }) }),
  input: (body: RaidInputBody) =>
    request<RaidView>('/api/raids/current/inputs', { method: 'POST', body: JSON.stringify(body) }),
  dismiss: () => request<CurrentRaidView>('/api/raids/current/dismiss', { method: 'POST' }),
};
