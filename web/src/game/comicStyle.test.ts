import { test } from 'node:test';
import assert from 'node:assert/strict';
import { ART_STYLES, artPath } from './artStyles.ts';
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

test('comic book draws every fighter, both champions, Airavata and the astras', () => {
  for (const file of ['unit-GUARDIAN-idle.svg', 'unit-SKY_ARCHER-attack.svg', 'unit-DANAVA_WARRIOR-walk1.svg',
    'unit-GANDHARVA_RIDER-attack.svg', 'unit-GAJA_RAM-idle.svg', 'champion-astra.svg', 'champion-gem-idle.svg',
    'durjaya-astra.svg', 'airavata-trumpet.svg', 'blast-2.svg', 'gust-0.svg', 'flying-stone-1.svg']) {
    assert.ok(comic.includes(file), `${file} has a comic book drawing`);
  }
});

test('comic book draws the camp buildings and treasures of chapters two to seven', () => {
  for (const file of ['stable.svg', 'ritual-ground.svg', 'poison-full.svg', 'siege-workshop.svg', 'blessed-wall-x.svg',
    'gem-altar.svg', 'tree-altar.svg', 'ore-pit.svg', 'forge.svg', 'watchtower.svg', 'kalpa-altar.svg', 'camp-amrita.svg']) {
    assert.ok(comic.includes(file), `${file} has a comic book drawing`);
  }
});

test('comic book draws the asura camp and every raid-only piece', () => {
  for (const file of ['asura-sabha-0.svg', 'asura-barracks.svg', 'asura-wall-c.svg', 'asura-rope-post-pull-2.svg',
    'asura-forge.svg', 'stockade-gate.svg', 'hedge-x.svg', 'snare-taut.svg', 'seal-stone-broken.svg', 'fire-brazier.svg',
    'raid-warning.svg', 'amrita-pot.svg', 'svarbhanu-disguised.svg']) {
    assert.ok(comic.includes(file), `${file} has a comic book drawing`);
  }
});

test('comic book is ready in the picker and has its own 14 story cards', () => {
  assert.equal(ART_STYLES.find((s) => s.id === 'comic')?.ready, true);
  const cards = comic.filter((f) => f.startsWith('story-'));
  assert.equal(cards.length, 14);
  assert.equal(artPath('comic', 'story-chapter-2.svg', STYLE_FILES), 'art/comic/story-chapter-2.svg');
});
