// Run with: npm test (Node's built-in test runner; Node 22.18+ reads TypeScript directly).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import {
  boxOutline,
  campLayout,
  depthOrder,
  gridToScreen,
  isBehind,
  pointInPolygon,
  screenToGrid,
  tileAt,
  type Footprint,
} from './iso.ts';

const layout = campLayout(24, 16, { tileW: 56, tileH: 28, top: 80, bottom: 30, side: 16 });
const grid = layout.grid;

test('the canvas holds the whole map with its margins', () => {
  assert.equal(layout.width, 16 * 2 + (40 * 56) / 2);
  assert.equal(layout.height, 80 + 30 + (40 * 28) / 2);
  const left = gridToScreen(grid, 0, 16);
  const right = gridToScreen(grid, 24, 0);
  const top = gridToScreen(grid, 0, 0);
  const bottom = gridToScreen(grid, 24, 16);
  assert.equal(left.x, 16);
  assert.equal(right.x, layout.width - 16);
  assert.equal(top.y, 80);
  assert.equal(bottom.y, layout.height - 30);
});

test('a tile is a diamond twice as wide as it is tall', () => {
  const top = gridToScreen(grid, 3, 5);
  const right = gridToScreen(grid, 4, 5);
  const bottom = gridToScreen(grid, 4, 6);
  const left = gridToScreen(grid, 3, 6);
  assert.equal(right.x - left.x, 56);
  assert.equal(bottom.y - top.y, 28);
  assert.equal(top.x, bottom.x);
  assert.equal(left.y, right.y);
});

test('screenToGrid undoes gridToScreen', () => {
  for (const [x, y] of [[0, 0], [3, 7], [23.5, 15.5], [12.25, 0.75]]) {
    const s = gridToScreen(grid, x, y);
    const g = screenToGrid(grid, s.x, s.y);
    assert.ok(Math.abs(g.x - x) < 1e-9 && Math.abs(g.y - y) < 1e-9, `round trip of (${x}, ${y})`);
  }
});

test('tileAt finds the tile under a point and nothing off the map', () => {
  const centre = gridToScreen(grid, 5.5, 9.5);
  assert.deepEqual(tileAt(grid, centre.x, centre.y, 24, 16), { x: 5, y: 9 });
  // Just inside each corner of tile (5, 9).
  const nearTop = gridToScreen(grid, 5.02, 9.02);
  const nearBottom = gridToScreen(grid, 5.98, 9.98);
  assert.deepEqual(tileAt(grid, nearTop.x, nearTop.y, 24, 16), { x: 5, y: 9 });
  assert.deepEqual(tileAt(grid, nearBottom.x, nearBottom.y, 24, 16), { x: 5, y: 9 });
  // The canvas corners are sea, not camp.
  assert.equal(tileAt(grid, 2, 2, 24, 16), null);
  assert.equal(tileAt(grid, layout.width - 2, layout.height - 2, 24, 16), null);
  const past = gridToScreen(grid, 24.5, 3.5);
  assert.equal(tileAt(grid, past.x, past.y, 24, 16), null);
});

test('a box outline covers its raised roof and its front sides', () => {
  const outline = boxOutline(grid, 4, 4, 2, 2, 40);
  const roofCentre = gridToScreen(grid, 5, 5);
  assert.ok(pointInPolygon({ x: roofCentre.x, y: roofCentre.y - 40 }, outline));
  assert.ok(pointInPolygon(roofCentre, outline));
  // Directly above the roof is outside.
  assert.ok(!pointInPolygon({ x: roofCentre.x, y: roofCentre.y - 120 }, outline));
});

test('isBehind: farther along either axis means behind, side by side means no order', () => {
  const a: Footprint = { x: 2, y: 2, w: 2, h: 2 };
  assert.ok(isBehind(a, { x: 4, y: 2, w: 2, h: 2 }));
  assert.ok(isBehind(a, { x: 2, y: 4, w: 2, h: 2 }));
  assert.ok(!isBehind({ x: 4, y: 2, w: 2, h: 2 }, a));
  // Far apart on screen: one to the right of the other.
  assert.ok(!isBehind({ x: 0, y: 10, w: 1, h: 1 }, { x: 10, y: 0, w: 1, h: 1 }));
});

test('depthOrder draws farther buildings first, even with mixed sizes', () => {
  const sabha: Footprint = { x: 10, y: 6, w: 4, h: 4 };
  const wallBehind: Footprint = { x: 12, y: 5, w: 1, h: 1 };
  const wallInFront: Footprint = { x: 12, y: 10, w: 1, h: 1 };
  const longFields: Footprint = { x: 0, y: 9, w: 9, h: 2 };
  const wallByFields: Footprint = { x: 9, y: 11, w: 1, h: 1 };
  const items = [wallInFront, wallByFields, sabha, longFields, wallBehind];
  const order = depthOrder(items);
  const pos = (f: Footprint) => order.indexOf(items.indexOf(f));
  assert.equal(order.length, items.length);
  assert.ok(pos(sabha) < pos(wallInFront), 'sabha before the wall in front of it');
  assert.ok(pos(longFields) < pos(wallByFields), 'fields before the wall in front of them');
  assert.ok(pos(wallBehind) < pos(sabha), 'the wall behind the sabha before the sabha');
  // Every pair that needs an order gets the right one.
  for (const a of items) {
    for (const b of items) {
      if (a !== b && isBehind(a, b)) assert.ok(pos(a) < pos(b));
    }
  }
});

test('depthOrder respects every needed pair on a crowded random camp', () => {
  let seed = 7;
  const rand = (n: number) => {
    seed = (seed * 1103515245 + 12345) % 2147483648;
    return seed % n;
  };
  const items: Footprint[] = [];
  for (let tries = 0; tries < 400 && items.length < 60; tries++) {
    const f = { x: rand(22), y: rand(14), w: 1 + rand(3), h: 1 + rand(3) };
    const overlaps = items.some((o) => f.x < o.x + o.w && o.x < f.x + f.w && f.y < o.y + o.h && o.y < f.y + f.h);
    if (!overlaps && f.x + f.w <= 24 && f.y + f.h <= 16) items.push(f);
  }
  const order = depthOrder(items);
  assert.equal(new Set(order).size, items.length);
  for (let i = 0; i < order.length; i++) {
    for (let j = i + 1; j < order.length; j++) {
      assert.ok(!isBehind(items[order[j]], items[order[i]]), 'a later building is not behind an earlier one');
    }
  }
});
