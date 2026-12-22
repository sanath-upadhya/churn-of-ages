import { test } from 'node:test';
import assert from 'node:assert/strict';
import { artPath } from './artStyles.ts';
import { STYLE_FILES } from './artStyleFiles.ts';
import { mapPalette } from './mapPalette.ts';

const comic = STYLE_FILES.comic ?? [];

test('comic book paints a bright grass ground and a blue sea with white waves, edged in black ink', () => {
  const p = mapPalette('comic');
  assert.equal(p.ground, 0xcfe28d);
  assert.equal(p.sea, 0x2aa2df);
  assert.equal(p.seaCss, '#2aa2df');
  assert.equal(p.wave, 0xffffff);
  assert.equal(p.outline, 0x141414);
});

test('comic book draws the chapter-one camp and its builders in its own style', () => {
  for (const file of ['sabha-0.svg', 'barracks-0.svg', 'fields-3.svg', 'timber-yard.svg', 'wall-x.svg', 'rope-post-rest.svg',
    'scaffold-2x2.svg', 'builder-strike.svg', 'builder2-strike.svg']) {
    assert.ok(comic.includes(file), `${file} has a comic book drawing`);
    assert.equal(artPath('comic', file, STYLE_FILES), `art/comic/${file}`);
  }
});
