import { request } from '../api';
import type { RaidView } from '../raid/types';
import type { ChapterView } from './types';

export const chapterApi = {
  state: () => request<ChapterView>('/api/chapter'),
  replay: (defenseId: string, tick: number) =>
    request<RaidView>(`/api/defenses/${encodeURIComponent(defenseId)}/replay?tick=${tick}`),
  seen: (defenseId: string) =>
    request<ChapterView>(`/api/defenses/${encodeURIComponent(defenseId)}/seen`, { method: 'POST' }),
};
