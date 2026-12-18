// Run with: npm test (Node's built-in test runner; Node 22.18+ reads TypeScript directly).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { fitMap, MIN_SCALE } from './fit.ts';

const MAP = { width: 1176, height: 708 };

test('a short, wide space fits the map to its height', () => {
  const size = fitMap({ width: 1100, height: 540 }, MAP);
  assert.equal(size.height, 540);
  assert.equal(size.width, Math.floor(1176 * (540 / 708)));
  assert.ok(size.width <= 1100);
});

test('a narrow, tall space fits the map to its width', () => {
  const size = fitMap({ width: 800, height: 900 }, MAP);
  assert.equal(size.width, 800);
  assert.ok(size.height <= 900);
});

test('the map keeps its shape', () => {
  const size = fitMap({ width: 900, height: 600 }, MAP);
  assert.ok(Math.abs(size.width / size.height - MAP.width / MAP.height) < 0.01);
});

test('a big space shows the map at full size, not stretched', () => {
  assert.deepEqual(fitMap({ width: 3000, height: 2000 }, MAP), MAP);
});

test('a tiny space stops shrinking at the smallest scale', () => {
  const size = fitMap({ width: 100, height: 50 }, MAP);
  assert.equal(size.width, Math.floor(MAP.width * MIN_SCALE));
});

test('an empty map has no size', () => {
  assert.deepEqual(fitMap({ width: 800, height: 600 }, { width: 0, height: 0 }), { width: 0, height: 0 });
});
