import { request } from '../api';
import type { RaidView } from '../raid/types';
import type { ChapterView } from './types';

/** A rival raid's whole replay: frames {@code everyTicks} apart, from the start to the battle's end. */
export interface ReplayFrames {
  everyTicks: number;
  frames: RaidView[];
}

export const chapterApi = {
  state: () => request<ChapterView>('/api/chapter'),
  replayFrames: (defenseId: string) =>
    request<ReplayFrames>(`/api/defenses/${encodeURIComponent(defenseId)}/replay/frames`),
  seen: (defenseId: string) =>
    request<ChapterView>(`/api/defenses/${encodeURIComponent(defenseId)}/seen`, { method: 'POST' }),
  offer: (count: number) =>
    request<ChapterView>('/api/chapter/offer', { method: 'POST', body: JSON.stringify({ count }) }),
  mohini: () => request<ChapterView>('/api/chapter/mohini', { method: 'POST' }),
  retry: () => request<ChapterView>('/api/chapter/retry', { method: 'POST' }),
  newCampaign: (difficulty: 'EASY' | 'NORMAL' | 'HARD') =>
    request<ChapterView>('/api/campaign/new', { method: 'POST', body: JSON.stringify({ difficulty }) }),
  cleanse: (x: number, y: number) =>
    request<ChapterView>('/api/chapter/cleanse', { method: 'POST', body: JSON.stringify({ x, y }) }),
};
