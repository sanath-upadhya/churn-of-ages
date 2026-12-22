import { test } from 'node:test';
import assert from 'node:assert/strict';
import { artPath, readyArtStyles } from './artStyles.ts';
import { STYLE_FILES } from './artStyleFiles.ts';
import { mapPalette } from './mapPalette.ts';

test('Thangka paints a meadow ground, a lapis sea with pale waves and blue-green cliffs', () => {
  const p = mapPalette('thangka');
  assert.equal(p.ground, 0x86b47c);
  assert.equal(p.sea, 0x1f4a9a);
  assert.equal(p.seaCss, '#1f4a9a');
  assert.equal(p.wave, 0xcfe0f5);
  assert.equal(p.cliff, 0x4f7ea6);
});

test('Thangka uses its own drawings for the camp it has drawn', () => {
  assert.equal(artPath('thangka', 'sabha-0.svg', STYLE_FILES), 'art/thangka/sabha-0.svg');
  assert.equal(artPath('thangka', 'barracks-0.svg', STYLE_FILES), 'art/thangka/barracks-0.svg');
});

test('Thangka draws every fighter frame', () => {
  for (const file of ['unit-GUARDIAN-idle.svg', 'unit-DANAVA_WARRIOR-attack.svg', 'champion-astra.svg', 'durjaya-gem-idle.svg']) {
    assert.equal(artPath('thangka', file, STYLE_FILES), `art/thangka/${file}`);
  }
});

test('Thangka draws the deva camp buildings from chapters two to seven', () => {
  for (const file of ['stable.svg', 'siege-workshop.svg', 'forge.svg', 'watchtower.svg', 'camp-amrita.svg']) {
    assert.equal(artPath('thangka', file, STYLE_FILES), `art/thangka/${file}`);
  }
});

test('Thangka draws the asura camp, the raid pieces and the panel pictures', () => {
  for (const file of ['asura-sabha-0.svg', 'stockade-gate.svg', 'fire-brazier.svg', 'raid-warning.svg', 'svarbhanu-disguised.svg']) {
    assert.equal(artPath('thangka', file, STYLE_FILES), `art/thangka/${file}`);
  }
});

test('Thangka has its own story cards and can be picked', () => {
  for (const file of ['story-chapter-3.svg', 'story-chapter-3-end.svg', 'story-lakshmi.svg', 'story-victory.svg']) {
    assert.equal(artPath('thangka', file, STYLE_FILES), `art/thangka/${file}`);
  }
  assert.ok(readyArtStyles().some((s) => s.id === 'thangka'));
});
