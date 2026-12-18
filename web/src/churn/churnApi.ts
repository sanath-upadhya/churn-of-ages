import { request } from '../api';
import type { ChurnStateView } from './types';

export const churnApi = {
  state: () => request<ChurnStateView>('/api/churn'),
  startShift: (workers: number) =>
    request<ChurnStateView>('/api/churn/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'START_SHIFT', payload: { workers } }),
    }),
  recallWorkers: () =>
    request<ChurnStateView>('/api/churn/commands', {
      method: 'POST',
      body: JSON.stringify({ type: 'RECALL_WORKERS' }),
    }),
};
