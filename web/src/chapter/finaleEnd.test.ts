import { test } from 'node:test';
import assert from 'node:assert/strict';
import { endSeenKey, endText, playedLine, seenKeys, summaryRows } from './finaleEnd.ts';
import type { SummaryView } from './types.ts';

const won: SummaryView = {
  outcome: 'WON', difficulty: 'NORMAL', startedAt: '2026-12-13T00:00:00Z', endedAt: '2026-12-22T06:10:00Z',
  treasuresKept: 6, treasuresRisen: 7, raidsWon: 17, raidsFought: 21, raidsHeldOff: 23, raidsDefended: 31,
  svarbhanu: 'CAUGHT',
};

test('says how long the campaign ran in its two largest units', () => {
  assert.equal(playedLine(won.startedAt, won.endedAt), '9 days, 6 hours');
  assert.equal(playedLine('2026-12-22T00:00:00Z', '2026-12-22T03:12:00Z'), '3 hours, 12 minutes');
  assert.equal(playedLine('2026-12-22T00:00:00Z', '2026-12-22T00:01:00Z'), '1 minute');
  assert.equal(playedLine(null, won.endedAt), 'Not kept');
});

test('lists the six figures of a won campaign', () => {
  assert.deepEqual(summaryRows(won), [
    ['Difficulty', 'Normal'],
    ['Played', '9 days, 6 hours'],
    ['Treasures kept', '6 of 7'],
    ['Raids you won', '17 of 21'],
    ['Raids held off', '23 of 31'],
    ['Svarbhanu', 'Unmasked'],
  ]);
});

test('a lost finale offers to try again from 90%', () => {
  const t = endText({ ...won, outcome: 'LOST', svarbhanu: 'MISSED' });
  assert.equal(t.title, 'The asuras carry off the amrita');
  assert.match(t.lines[0], /90%/);
  assert.equal(summaryRows({ ...won, svarbhanu: 'MISSED' })[5][1], 'Got past you');
});

test('each ending has its own seen key, so a second loss shows its card again', () => {
  assert.notEqual(endSeenKey(won), endSeenKey({ ...won, endedAt: '2026-12-23T00:00:00Z' }));
});

test('finds only the story cards\u2019 seen keys', () => {
  const keys = ['churn-of-ages.chapter-2-opening-seen', 'churn-of-ages.beat-chandra-seen', 'churn-of-ages.token', 'other-seen'];
  assert.deepEqual(seenKeys(keys), ['churn-of-ages.chapter-2-opening-seen', 'churn-of-ages.beat-chandra-seen']);
  assert.deepEqual(seenKeys(keys, /beat-/), ['churn-of-ages.beat-chandra-seen']);
});
