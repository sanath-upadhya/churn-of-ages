import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ART_STYLES, BASE_ART_STYLE, artPath, isArtStyle, readyArtStyles, styleHas } from './artStyles.ts';
import { ART } from './artManifest.ts';
import { STYLE_FILES } from './artStyleFiles.ts';

const files = { warli: ['sabha-0.svg'] };

test('Pattachitra has every drawing', () => {
  assert.equal(artPath('pattachitra', 'sabha-0.svg', files), 'art/pattachitra/sabha-0.svg');
  assert.equal(styleHas('pattachitra', 'anything.svg', files), true);
});

test('a style uses its own drawing when it has one', () => {
  assert.equal(artPath('warli', 'sabha-0.svg', files), 'art/warli/sabha-0.svg');
});

test('a style falls back to Pattachitra for a drawing it does not have yet', () => {
  assert.equal(artPath('warli', 'barracks-0.svg', files), 'art/pattachitra/barracks-0.svg');
  assert.equal(artPath('gond', 'sabha-0.svg', files), 'art/pattachitra/sabha-0.svg');
});

test('only known styles are styles', () => {
  assert.equal(isArtStyle('warli'), true);
  assert.equal(isArtStyle('mysore'), true);
  assert.equal(isArtStyle('cubist'), false);
  assert.equal(isArtStyle(undefined), false);
});

test('the base style is always ready to pick', () => {
  assert.ok(readyArtStyles().some((s) => s.id === BASE_ART_STYLE));
});

test('a style shown in the picker has every camp and raid sprite', () => {
  for (const style of readyArtStyles()) {
    const missing = Object.values(ART)
      .map((s) => s.file)
      .filter((file) => !styleHas(style.id, file, STYLE_FILES));
    assert.deepEqual(missing, [], `${style.name} is marked ready but has no drawing for these`);
  }
});

test('every style folder belongs to a known style', () => {
  for (const folder of Object.keys(STYLE_FILES)) {
    assert.ok(ART_STYLES.some((s) => s.id === folder), `web/public/art/${folder}/ is not a style in ART_STYLES`);
  }
});
