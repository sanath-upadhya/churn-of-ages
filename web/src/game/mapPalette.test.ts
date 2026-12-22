import { test } from 'node:test';
import assert from 'node:assert/strict';
import { MAP_PALETTES, mapPalette } from './mapPalette.ts';

test('Pattachitra keeps the ocean of milk and sand ground', () => {
  assert.equal(mapPalette('pattachitra').sea, 0xe4ebf0);
  assert.equal(mapPalette('pattachitra').ground, 0xe8d2a2);
});

test('a style without its own map colours uses Pattachitra\'s', () => {
  if (!MAP_PALETTES.mysore) assert.deepEqual(mapPalette('mysore'), mapPalette('pattachitra'));
});

test('Warli paints the ground red-brown with white edges', () => {
  assert.equal(mapPalette('warli').ground, 0x8e3b1f);
  assert.equal(mapPalette('warli').outline, 0xf6eedc);
});

test('Gond paints the ground spring green with ink edges', () => {
  assert.equal(mapPalette('gond').ground, 0xbfd57e);
  assert.equal(mapPalette('gond').outline, 0x1d1a17);
});

test('Mysore painting paints a sage ground and a deep green sea with gold waves', () => {
  assert.equal(mapPalette('mysore').ground, 0xaab38c);
  assert.equal(mapPalette('mysore').sea, 0x3f6458);
  assert.equal(mapPalette('mysore').wave, 0xc8a44e);
});

test('comic book and Thangka paint Pattachitra\'s map until their art tasks give them colours', () => {
  if (!MAP_PALETTES.comic) assert.deepEqual(mapPalette('comic'), mapPalette('pattachitra'));
  if (!MAP_PALETTES.thangka) assert.deepEqual(mapPalette('thangka'), mapPalette('pattachitra'));
});
