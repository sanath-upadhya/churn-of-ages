import { test } from 'node:test';
import assert from 'node:assert/strict';
import { clock, dropCount, inDropZone, onMap, secondsLeft, type DropZoneMap } from './dropZone.ts';

const map: DropZoneMap = {
  mapWidth: 24,
  mapHeight: 16,
  dropZoneDepth: 2,
  structures: [
    { x: 10, y: 6, width: 4, height: 4, destroyed: false },
    { x: 0, y: 0, width: 1, height: 1, destroyed: false },
    { x: 22, y: 14, width: 2, height: 2, destroyed: true },
  ],
};

test('the drop zone is the band along every edge of the map', () => {
  assert.equal(inDropZone(map, 0.5, 8), true);
  assert.equal(inDropZone(map, 12, 1.5), true);
  assert.equal(inDropZone(map, 23.5, 8), true);
  assert.equal(inDropZone(map, 12, 15), true);
  assert.equal(inDropZone(map, 5, 5), false);
  assert.equal(inDropZone(map, 2.5, 8), false);
});

test('nothing lands off the map or on a standing building', () => {
  assert.equal(onMap(map, -0.1, 4), false);
  assert.equal(inDropZone(map, -0.1, 4), false);
  assert.equal(inDropZone(map, 24.1, 4), false);
  assert.equal(inDropZone(map, 0.5, 0.5), false);
  // A destroyed building's rubble is fine to land on.
  assert.equal(inDropZone(map, 23, 15), true);
});

test('one click drops up to the limit, and no more than are left', () => {
  assert.equal(dropCount(10, 3), 3);
  assert.equal(dropCount(2, 3), 2);
  assert.equal(dropCount(0, 3), 0);
});

test('the raid timer counts down whole seconds', () => {
  assert.equal(secondsLeft(10_000, 0), 10);
  assert.equal(secondsLeft(10_000, 9_001), 1);
  assert.equal(secondsLeft(10_000, 12_000), 0);
  assert.equal(clock(180), '3:00');
  assert.equal(clock(65), '1:05');
  assert.equal(clock(0), '0:00');
});
