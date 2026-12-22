import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ART_STYLES, BASE_ART_STYLE, artPath, isArtStyle, readyArtStyles, styleHas, usableArtStyle } from './artStyles.ts';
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
  assert.equal(isArtStyle('comic'), true);
  assert.equal(isArtStyle('thangka'), true);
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

test('there are six styles, three across in two rows in the picker', () => {
  assert.deepEqual(
    ART_STYLES.map((s) => s.id),
    ['pattachitra', 'warli', 'gond', 'mysore', 'comic', 'thangka'],
  );
});

test('a style that is not ready yet is drawn in Pattachitra, even when the player saved it', () => {
  for (const style of ART_STYLES) {
    assert.equal(usableArtStyle(style.id), style.ready ? style.id : BASE_ART_STYLE, style.name);
  }
  assert.equal(usableArtStyle('cubist'), BASE_ART_STYLE);
  assert.equal(usableArtStyle(null), BASE_ART_STYLE);
});

test('every drawing a style lacks, sprites and story cards alike, falls back to Pattachitra', () => {
  // Every file the game asks for: the camp and raid sprites, plus anything a finished style has
  // drawn (which takes in the story cards).
  const every = new Set([...Object.values(ART).map((s) => s.file), ...Object.values(STYLE_FILES).flat()]);
  assert.ok([...every].some((f) => f.startsWith('story-')), 'the story cards are in the list');
  for (const style of ART_STYLES) {
    for (const file of every) {
      const own = styleHas(style.id, file, STYLE_FILES);
      assert.equal(artPath(style.id, file, STYLE_FILES), `art/${own ? style.id : BASE_ART_STYLE}/${file}`);
    }
  }
});

test('comic book and Thangka have no drawings of their own yet, so they draw all in Pattachitra', () => {
  for (const id of ['comic', 'thangka'] as const) {
    if (STYLE_FILES[id]?.length) continue; // that style's art task has started
    assert.equal(artPath(id, 'sabha-0.svg', STYLE_FILES), 'art/pattachitra/sabha-0.svg');
    assert.equal(artPath(id, 'story-chapter-2.svg', STYLE_FILES), 'art/pattachitra/story-chapter-2.svg');
  }
});
