import { test } from 'node:test';
import assert from 'node:assert/strict';
import { isSealMap, isSnareMap, shoreFor, snaresCut } from './shore.ts';

test('Kamadhenu waits on the altar and the horse on the dais', () => {
  assert.equal(shoreFor('KAMADHENU').short, 'Shore altar');
  assert.equal(shoreFor('UCHCHAIHSHRAVAS').short, 'Shore dais');
  assert.equal(shoreFor(null).short, 'Shore altar');
  assert.equal(shoreFor('AIRAVATA').short, 'Shore stockade');
  assert.match(shoreFor('AIRAVATA').goal, /stockade/);
});

const horseMap = [
  { type: 'DAIS', destroyed: false },
  { type: 'SNARE', destroyed: true },
  { type: 'SNARE', destroyed: false },
  { type: 'SNARE', destroyed: true },
];

test("the horse's map is known by its snares", () => {
  assert.equal(isSnareMap(horseMap), true);
  assert.equal(isSnareMap([{ type: 'ALTAR' }]), false);
});

test('it counts the snares cut', () => {
  assert.deepEqual(snaresCut(horseMap), { cut: 2, total: 3 });
});

const gemMap = [
  { type: 'GEM_ALTAR', destroyed: false },
  { type: 'SEAL_STONE', destroyed: true },
  { type: 'SEAL_STONE', destroyed: false },
  { type: 'SEAL_STONE', destroyed: false },
];

test("the gem's map is won by breaking its seal stones", () => {
  assert.equal(isSealMap(gemMap), true);
  assert.equal(isSnareMap(gemMap), true);
  assert.equal(isSealMap(horseMap), false);
  assert.deepEqual(snaresCut(gemMap), { cut: 1, total: 3 });
  assert.equal(shoreFor('KAUSTUBHA').short, 'Gem altar');
});

test('the tree waits inside a thorn hedge', () => {
  assert.equal(shoreFor('PARIJATA').short, 'Thorn hedge');
});

test('the Kalpavriksha waits among fire braziers, and its raid is not won by breaking them', () => {
  assert.equal(shoreFor('KALPAVRIKSHA').short, 'Tree altar');
  assert.match(shoreFor('KALPAVRIKSHA').goal, /fire braziers/);
  assert.equal(isSnareMap([{ type: 'KALPA_ALTAR' }, { type: 'FIRE_BRAZIER' }]), false);
});

test("the amrita waits on its altar inside the asuras' stockade", () => {
  assert.equal(shoreFor('AMRITA').short, 'Amrita altar');
  assert.match(shoreFor('AMRITA').goal, /stockade/);
  assert.equal(isSnareMap([{ type: 'AMRITA_ALTAR' }, { type: 'STOCKADE' }]), false);
});
