import { test } from 'node:test';
import assert from 'node:assert/strict';
import { raiseAllSeconds, runTiles, treasureSpot } from './walls.ts';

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


test('Airavata stands on the free square nearest the Sabha', () => {
  const sabha = { x: 10, y: 6, width: 4, height: 4 };
  // Something stands right of the Sabha, so he goes to its left.
  const yard = { x: 14, y: 7, width: 2, height: 2 };
  const spot = treasureSpot([sabha, yard], 24, 16);
  assert.ok(spot);
  const clear = [sabha, yard].every((b) => spot.x + 2 <= b.x || b.x + b.width <= spot.x || spot.y + 2 <= b.y || b.y + b.height <= spot.y);
  assert.ok(clear);
  assert.ok(Math.hypot(spot.x + 1 - 12, spot.y + 1 - 8) <= 3.2);
  assert.equal(treasureSpot([{ x: 0, y: 0, width: 4, height: 4 }], 4, 4), null);
});
