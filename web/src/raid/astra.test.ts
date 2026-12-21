import { test } from 'node:test';
import assert from 'node:assert/strict';
import { astraCard } from './astra.ts';
import type { AstraView } from './types.ts';

const base: AstraView = {
  name: 'Agneyastra', description: '', radius: 2.5, used: false, firedAtTick: null, x: null, y: null,
};
const onField = { name: 'Vira', state: 'ON_FIELD' as const };

test('one free blast, as before chapter five', () => {
  const card = astraCard(base, onField, 10, 100);
  assert.deepEqual(card, { canFire: true, line: 'Ready', note: 'Fire once', pips: ['ready'] });
  assert.equal(astraCard({ ...base, used: true, firedAtTick: 5 }, onField, 10, 100).line, 'Fired');
  assert.equal(astraCard(base, { name: 'Vira', state: 'READY' }, 0, 100).line, 'Land Vira first');
});

test('extra blasts bought with tapas recharge between shots', () => {
  const three = { ...base, blasts: 3, fired: 0, rechargeTicks: 300, readyAtTick: 0, tapasPerExtra: 80 };
  assert.equal(astraCard(three, onField, 0, 100).note, 'First free, then 80 tapas');

  const afterOne = { ...three, fired: 1, firedAtTick: 100, readyAtTick: 400 };
  const charging = astraCard(afterOne, onField, 280, 100);
  assert.equal(charging.canFire, false);
  assert.equal(charging.line, 'Recharging 12s');
  assert.deepEqual(charging.pips, ['spent', 'charging', 'waiting']);
  assert.equal(charging.note, '2 left, 80 tapas each');

  const ready = astraCard(afterOne, onField, 400, 100);
  assert.equal(ready.canFire, true);
  assert.equal(ready.line, 'Ready, 80 tapas');

  const spent = astraCard({ ...three, fired: 3, used: true, readyAtTick: null }, onField, 900, 100);
  assert.equal(spent.line, 'All 3 fired');
  assert.deepEqual(spent.pips, ['spent', 'spent', 'spent']);
  assert.equal(spent.canFire, false);
});
