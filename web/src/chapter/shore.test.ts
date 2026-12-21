import { test } from 'node:test';
import assert from 'node:assert/strict';
import { isSnareMap, shoreFor, snaresCut } from './shore.ts';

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
