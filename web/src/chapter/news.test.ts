import { test } from 'node:test';
import assert from 'node:assert/strict';
import { poisonNews } from './news.ts';

test('the poison news puts the newest first and leaves out raids from before it rose', () => {
  const news = poisonNews(
    [
      { at: '2026-12-21T10:05:00Z', kind: 'REACHED_YOUR_BUILDING', count: 1, building: 'FIELDS' },
      { at: '2026-12-21T10:20:00Z', kind: 'RIVAL_OFFERED', count: 2, building: null },
      { at: '2026-12-21T10:21:00Z', kind: 'RIVAL_CLEANSED', count: 1, building: null },
    ],
    [
      { at: '2026-12-21T09:00:00Z', held: true, lootGrain: 0, lootTimber: 0, lootTapas: 0 },
      { at: '2026-12-21T10:10:00Z', held: false, lootGrain: 120, lootTimber: 80, lootTapas: 40, champion: 'Durjaya' },
      { at: '2026-12-21T10:12:00Z', held: true, lootGrain: 0, lootTimber: 0, lootTapas: 0 },
    ],
    '2026-12-21T10:00:00Z',
  );
  assert.deepEqual(news.map((n) => n.text), [
    'The asuras cleansed a tile of their camp.',
    'The asuras made 2 offerings.',
    'An asura raid was held off.',
    'Durjaya raided: 120 grain, 80 timber, 40 tapas.',
    'The poison reached your fields.',
  ]);
  assert.equal(poisonNews([], [], '2026-12-21T10:00:00Z').length, 0);
});
