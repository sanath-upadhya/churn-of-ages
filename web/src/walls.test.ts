import { test } from 'node:test';
import assert from 'node:assert/strict';
import { raiseAllSeconds, runTiles } from './walls.ts';

test('a run follows the row or column the pointer moved further along', () => {
  assert.deepEqual(runTiles({ x: 2, y: 3 }, { x: 3, y: 6 }), [
    { x: 2, y: 3 }, { x: 2, y: 4 }, { x: 2, y: 5 }, { x: 2, y: 6 },
  ]);
  assert.deepEqual(runTiles({ x: 5, y: 1 }, { x: 2, y: 2 }), [
    { x: 5, y: 1 }, { x: 4, y: 1 }, { x: 3, y: 1 }, { x: 2, y: 1 },
  ]);
  assert.deepEqual(runTiles({ x: 1, y: 1 }, { x: 1, y: 1 }), [{ x: 1, y: 1 }]);
});

test('raising walls together takes a quarter of their times, at least one wall', () => {
  assert.equal(raiseAllSeconds(60, 24), 360);
  assert.equal(raiseAllSeconds(60, 2), 60);
});

