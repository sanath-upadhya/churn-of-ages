import { test } from 'node:test';
import assert from 'node:assert/strict';
import { armsLine, countdown, reachLine, warningLine } from './watch.ts';

test('the countdown reads minutes and seconds', () => {
  assert.equal(countdown(192), '3:12');
  assert.equal(countdown(65), '1:05');
  assert.equal(countdown(0), 'now');
});

test('the warning says when the raid lands, how big it is and what it comes for', () => {
  const loot = { at: '2026-12-22T00:03:12Z', kind: 'LOOT' as const, troops: 21, treasure: null };
  assert.equal(warningLine(loot, 192),
    'Asura raid in 3:12, seen from your watchtower: about 21 troops, coming for your stores.');
  const tree = { ...loot, kind: 'TREASURE' as const, troops: 1, treasure: 'Kalpavriksha' };
  assert.equal(warningLine(tree, 30),
    'Asura raid in 0:30, seen from your watchtower: about 1 troop, coming for the Kalpavriksha.');
  assert.equal(warningLine(tree, 0), 'The asura raid for the Kalpavriksha is landing now.');
});

test('a tower reach reads in minutes', () => {
  assert.equal(reachLine(120), '2 minutes');
  assert.equal(reachLine(60), '1 minute');
});

test("the warning names the rival's forged arms when it has any", () => {
  const w = { at: '2026-12-22T00:03:12Z', kind: 'LOOT' as const, troops: 21, treasure: null };
  assert.equal(armsLine(w), null);
  assert.equal(armsLine({ ...w, weapons: 2, armor: 1 }), 'Their arms: weapons 2, armour 1.');
  assert.equal(armsLine({ ...w, weapons: 0, armor: 2 }), 'Their arms: armour 2.');
});
