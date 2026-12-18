import { test } from 'node:test';
import assert from 'node:assert/strict';
import { buildingArt, fighterArt, wallRun, wallTiles } from './artKeys.ts';

const walls = (...tiles: [number, number][]) =>
  wallTiles(tiles.map(([x, y]) => ({ type: 'WALL' as const, x, y })));

test('a wall with neighbours only along x is part of an x run', () => {
  const w = walls([0, 0], [1, 0], [2, 0]);
  assert.equal(wallRun(1, 0, w), 'x');
  assert.equal(wallRun(0, 0, w), 'x');
});

test('a wall with neighbours only along y is part of a y run', () => {
  const w = walls([5, 1], [5, 2], [5, 3]);
  assert.equal(wallRun(5, 2, w), 'y');
});

test('corners, crossings and lone walls get a post', () => {
  const w = walls([0, 0], [1, 0], [1, 1], [8, 8]);
  assert.equal(wallRun(1, 0, w), 'c');
  assert.equal(wallRun(8, 8, w), 'c');
});

test('only walls count as wall neighbours', () => {
  const w = wallTiles([
    { type: 'WALL', x: 3, y: 3 },
    { type: 'FIELDS', x: 4, y: 3 },
  ]);
  assert.equal(wallRun(3, 3, w), 'c');
});

test('a building being built for the first time shows scaffolding of its size', () => {
  const none = new Set<string>();
  assert.equal(buildingArt({ type: 'SABHA', x: 0, y: 0, level: 0 }, { width: 4, height: 4 }, none), 'scaffold-4x4');
  assert.equal(buildingArt({ type: 'ROPE_POST', x: 0, y: 0, level: 0 }, { width: 3, height: 2 }, none), 'scaffold-3x2');
  assert.equal(buildingArt({ type: 'SABHA', x: 0, y: 0, level: 1 }, { width: 4, height: 4 }, none), 'sabha-0');
});

test('fighters use the champion drawing or their troop type', () => {
  assert.equal(fighterArt({ champion: true, type: null }), 'champion-idle');
  assert.equal(fighterArt({ champion: false, type: 'DANAVA_WARRIOR' }), 'unit-DANAVA_WARRIOR-idle');
});
