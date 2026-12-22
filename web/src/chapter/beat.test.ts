import { test } from 'node:test';
import assert from 'node:assert/strict';
import { BEATS, dueBeat } from './beat.ts';

const none = () => false;

test('no beat before the finale or before 93%', () => {
  assert.equal(dueBeat(6, 9_500, none), null);
  assert.equal(dueBeat(7, 9_299, none), null);
});

test('Chandra at 93%, then Lakshmi at 96% once Chandra is seen', () => {
  assert.equal(dueBeat(7, 9_300, none)?.key, 'chandra');
  assert.equal(dueBeat(7, 9_700, none)?.key, 'chandra');
  assert.equal(dueBeat(7, 9_700, (b) => b.key === 'chandra')?.key, 'lakshmi');
  assert.equal(dueBeat(7, 10_000, () => true), null);
});

test('the beats are in meter order', () => {
  assert.deepEqual(BEATS.map((b) => b.at), [...BEATS.map((b) => b.at)].sort((a, b) => a - b));
});
