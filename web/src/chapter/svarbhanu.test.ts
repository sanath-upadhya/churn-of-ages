import { test } from 'node:test';
import assert from 'node:assert/strict';
import { cardFor, needLine } from './svarbhanu.ts';

const base = { at: null, needLevel: 2, difficulty: 'NORMAL' } as const;

test('before he comes, the line says which tower level catches him', () => {
  assert.equal(needLine({ ...base, status: 'NOT_YET', towerLevel: 2 }),
    "Svarbhanu's disguise: on normal, a level 2 watchtower sees through him, and yours is level 2.");
  assert.equal(needLine({ ...base, status: 'NOT_YET', towerLevel: 0 }),
    "Svarbhanu's disguise: on normal, a level 2 watchtower sees through him, and you have no watchtower yet, so he would get past.");
  assert.equal(needLine({ ...base, status: 'CAUGHT', towerLevel: 2 }), null);
});

test('caught and missed each get their card; none before', () => {
  assert.equal(cardFor({ ...base, status: 'CAUGHT', towerLevel: 3 })?.title, 'Svarbhanu is unmasked');
  const missed = cardFor({ ...base, status: 'MISSED', towerLevel: 1 });
  assert.equal(missed?.title, 'Svarbhanu took the amrita');
  assert.match(missed!.lines[1], /level 2 watchtower/);
  assert.equal(cardFor({ ...base, status: 'NOT_YET', towerLevel: 0 }), null);
});
