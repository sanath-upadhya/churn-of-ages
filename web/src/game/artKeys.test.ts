import { test } from 'node:test';
import assert from 'node:assert/strict';
import { astraFrames, buildingArt, fighterArt, fighterFrame, onPoison, poisonArt, poisonTiles, wallRun, wallTiles } from './artKeys.ts';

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

test('the asura rival\'s camp uses the asura drawings, scaffolding and the altar stay shared', () => {
  const none = new Set<string>();
  const at = (type: 'SABHA' | 'FIELDS' | 'TIMBER_YARD' | 'BARRACKS' | 'ROPE_POST' | 'ALTAR', level = 1) =>
    buildingArt({ type, x: 0, y: 0, level }, { width: 2, height: 2 }, none, 'ASURA');
  assert.equal(at('SABHA'), 'asura-sabha-0');
  assert.equal(at('FIELDS'), 'asura-fields-3');
  assert.equal(at('TIMBER_YARD'), 'asura-timber-yard');
  assert.equal(at('BARRACKS'), 'asura-barracks');
  assert.equal(at('ROPE_POST'), 'asura-rope-post-rest');
  assert.equal(at('ALTAR'), 'altar-warded');
  assert.equal(at('FIELDS', 0), 'scaffold-2x2');
  const w = walls([0, 0], [1, 0]);
  assert.equal(buildingArt({ type: 'WALL', x: 0, y: 0, level: 1 }, { width: 1, height: 1 }, w, 'ASURA'), 'asura-wall-x');
});

test('buildings are drawn as deva buildings unless the camp is asura', () => {
  const none = new Set<string>();
  assert.equal(buildingArt({ type: 'BARRACKS', x: 0, y: 0, level: 2 }, { width: 3, height: 3 }, none), 'barracks-0');
  assert.equal(buildingArt({ type: 'BARRACKS', x: 0, y: 0, level: 2 }, { width: 3, height: 3 }, none, 'DEVA'), 'barracks-0');
});

test('the stable has a deva and an asura drawing, and riders use their own', () => {
  const none = new Set<string>();
  const stable = { type: 'STABLE' as const, x: 0, y: 0, level: 1 };
  assert.equal(buildingArt(stable, { width: 3, height: 3 }, none), 'stable');
  assert.equal(buildingArt(stable, { width: 3, height: 3 }, none, 'ASURA'), 'asura-stable');
  assert.equal(fighterArt({ champion: false, type: 'GANDHARVA_RIDER' }), 'unit-GANDHARVA_RIDER-idle');
  assert.equal(fighterArt({ champion: false, type: 'NIGHT_RAIDER' }), 'unit-NIGHT_RAIDER-idle');
});

test('a poisoned tile with two poisoned neighbours is fully covered, one at the patch edge is thinner', () => {
  const p = poisonTiles([{ x: 0, y: 5 }, { x: 0, y: 6 }, { x: 0, y: 7 }, { x: 1, y: 6 }]);
  assert.equal(poisonArt(0, 6, p), 'poison-full');
  assert.equal(poisonArt(0, 5, p), 'poison-edge');
  assert.equal(poisonArt(1, 6, p), 'poison-edge');
});

test('a building is on the poison when any tile under it is', () => {
  const p = poisonTiles([{ x: 3, y: 4 }]);
  assert.equal(onPoison({ x: 2, y: 3 }, 2, 2, p), true);
  assert.equal(onPoison({ x: 4, y: 3 }, 2, 2, p), false);
});

test('the ritual ground has a deva and an asura drawing', () => {
  const g = { type: 'RITUAL_GROUND' as const, x: 1, y: 1, level: 1 };
  assert.equal(buildingArt(g, { width: 2, height: 2 }, new Set()), 'ritual-ground');
  assert.equal(buildingArt(g, { width: 2, height: 2 }, new Set(), 'ASURA'), 'asura-ritual-ground');
});

test('Durjaya and his gust have their own drawings', () => {
  assert.equal(fighterArt({ champion: true, type: null, name: 'Durjaya' }), 'durjaya-idle');
  assert.equal(fighterArt({ champion: true, type: null, name: 'Vira' }), 'champion-idle');
  assert.deepEqual(astraFrames('Vayavyastra'), ['gust-0', 'gust-1', 'gust-2']);
  assert.deepEqual(astraFrames('Agneyastra'), ['blast-0', 'blast-1', 'blast-2']);
});

test('fighters step while they move and swing while they fight', () => {
  assert.equal(fighterFrame('unit-GUARDIAN', 'walk', 0), 'unit-GUARDIAN-walk1');
  assert.equal(fighterFrame('unit-GUARDIAN', 'walk', 200), 'unit-GUARDIAN-walk2');
  assert.equal(fighterFrame('durjaya', 'fight', 0), 'durjaya-attack');
  assert.equal(fighterFrame('durjaya', 'fight', 400), 'durjaya-idle');
  assert.equal(fighterFrame('champion', 'astra', 0), 'champion-astra');
  assert.equal(fighterFrame('unit-NIGHT_RAIDER', 'astra', 0), 'unit-NIGHT_RAIDER-attack');
  assert.equal(fighterFrame('unit-SKY_ARCHER', 'idle', 999), 'unit-SKY_ARCHER-idle');
});

test('a champion who wears the Kaustubha gem has drawings with it', () => {
  assert.equal(fighterArt({ champion: true, type: null, name: 'Vira', gem: true }), 'champion-gem-idle');
  assert.equal(fighterArt({ champion: true, type: null, name: 'Durjaya', gem: true }), 'durjaya-gem-idle');
  assert.equal(fighterFrame('champion-gem', 'astra', 0), 'champion-gem-astra');
  assert.equal(fighterArt({ champion: false, type: 'GUARDIAN', gem: true }), 'unit-GUARDIAN-idle');
});

test('the ore pit and the forge have a drawing for each side', () => {
  const pit = { type: 'ORE_PIT' as const, x: 3, y: 3, level: 1 };
  assert.equal(buildingArt(pit, { width: 2, height: 2 }, new Set()), 'ore-pit');
  assert.equal(buildingArt(pit, { width: 2, height: 2 }, new Set(), 'ASURA'), 'asura-ore-pit');
  const forge = { type: 'FORGE' as const, x: 3, y: 3, level: 1 };
  assert.equal(buildingArt(forge, { width: 2, height: 2 }, new Set()), 'forge');
  assert.equal(buildingArt(forge, { width: 2, height: 2 }, new Set(), 'ASURA'), 'asura-forge');
});

test('the Kalpavriksha altar and its braziers have their drawings on the raid map', () => {
  const altar = { type: 'KALPA_ALTAR' as const, x: 11, y: 7, level: 1 };
  const brazier = { type: 'FIRE_BRAZIER' as const, x: 7, y: 6, level: 1 };
  assert.equal(buildingArt(altar, { width: 2, height: 2 }, new Set(), 'ASURA'), 'kalpa-altar');
  assert.equal(buildingArt(brazier, { width: 1, height: 1 }, new Set(), 'ASURA'), 'fire-brazier');
});

test('the watchtower has its drawing', () => {
  const tower = { type: 'WATCHTOWER' as const, x: 3, y: 3, level: 1 };
  assert.equal(buildingArt(tower, { width: 2, height: 2 }, new Set()), 'watchtower');
});
