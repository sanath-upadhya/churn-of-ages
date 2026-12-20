import { test } from 'node:test';
import assert from 'node:assert/strict';
import { builderAnimation, builderSpot, buildingAnimation, frameAt, secondBuilderSites } from './animation.ts';
import { ART } from './artManifest.ts';

const at = (type: 'FIELDS' | 'SABHA' | 'ROPE_POST' | 'BARRACKS', level = 1, x = 2, y = 3) => ({ type, x, y, level });

test('finished fields grow their crops through every stage, ending ripe', () => {
  const anim = buildingAnimation(at('FIELDS'), false)!;
  assert.deepEqual(anim.frames, ['fields-0', 'fields-1', 'fields-2', 'fields-3']);
  const seen = new Set<string>();
  for (let t = 0; t < 14000; t += 100) seen.add(frameAt({ ...anim, offsetMs: 0 }, t));
  assert.equal(seen.size, 4);
  assert.equal(anim.still, 'fields-3');
});

test('crops stand ripe longer than any other stage', () => {
  const anim = buildingAnimation(at('FIELDS'), false)!;
  const ripe = anim.durations[anim.frames.indexOf('fields-3')];
  assert.ok(anim.durations.every((d) => d <= ripe));
});

test('frames follow their durations and loop', () => {
  const anim = { ...buildingAnimation(at('FIELDS'), false)!, offsetMs: 0 };
  assert.equal(frameAt(anim, 0), 'fields-0');
  assert.equal(frameAt(anim, 1499), 'fields-0');
  assert.equal(frameAt(anim, 1500), 'fields-1');
  assert.equal(frameAt(anim, 4000), 'fields-2');
  assert.equal(frameAt(anim, 7000), 'fields-3');
  assert.equal(frameAt(anim, 14000), 'fields-0');
  assert.equal(frameAt(anim, -1), 'fields-3');
});

test("two fields on different tiles don't grow in step", () => {
  const a = buildingAnimation(at('FIELDS', 1, 1, 1), false)!;
  const b = buildingAnimation(at('FIELDS', 1, 4, 6), false)!;
  assert.notEqual(a.offsetMs, b.offsetMs);
});

test("Vasuki's tail moves only while the player's shift is pulling", () => {
  assert.equal(buildingAnimation(at('ROPE_POST'), false), null);
  const anim = buildingAnimation(at('ROPE_POST'), true)!;
  assert.deepEqual(anim.frames, ['rope-post-pull-1', 'rope-post-pull-2', 'rope-post-pull-3']);
});

test("the Sabha's flag waves there and back", () => {
  const anim = buildingAnimation(at('SABHA'), false)!;
  assert.deepEqual(anim.frames, ['sabha-0', 'sabha-1', 'sabha-2', 'sabha-1']);
});

test('scaffolding and buildings without frames stand still', () => {
  assert.equal(buildingAnimation(at('FIELDS', 0), false), null);
  assert.equal(buildingAnimation(at('ROPE_POST', 0), true), null);
  assert.equal(buildingAnimation(at('BARRACKS', 0), false), null);
});

test('every frame in an animation is the same size and anchor, so swapping never shifts it', () => {
  for (const anim of [
    buildingAnimation(at('FIELDS'), false)!,
    buildingAnimation(at('SABHA'), false)!,
    buildingAnimation(at('ROPE_POST'), true)!,
    buildingAnimation(at('BARRACKS'), false)!,
    builderAnimation({ x: 1, y: 1, upgradeFinishesAt: '2026-12-19T03:00:00Z' })!,
  ]) {
    const first = ART[anim.frames[0]];
    for (const key of [...anim.frames, anim.still]) {
      const s = ART[key];
      assert.deepEqual([s.width, s.height, s.anchorX, s.anchorY], [first.width, first.height, first.anchorX, first.anchorY]);
    }
  }
});

test("a finished barracks' pennant flutters through four frames", () => {
  const anim = buildingAnimation(at('BARRACKS'), false)!;
  assert.deepEqual(anim.frames, ['barracks-0', 'barracks-1', 'barracks-2', 'barracks-3']);
  assert.equal(anim.still, 'barracks-0');
});

test('a builder hammers only while a build or upgrade timer runs', () => {
  assert.equal(builderAnimation({ x: 2, y: 3, upgradeFinishesAt: null }), null);
  const anim = builderAnimation({ x: 2, y: 3, upgradeFinishesAt: '2026-12-19T03:00:00Z' })!;
  assert.deepEqual(anim.frames, ['builder-raise', 'builder-swing', 'builder-strike', 'builder-follow']);
  assert.equal(anim.still, 'builder-raise');
  const strike = anim.durations[anim.frames.indexOf('builder-strike')];
  assert.ok(strike > anim.durations[anim.frames.indexOf('builder-swing')]);
});

test('a builder stands in front of the footprint, or just inside it at the front of the map', () => {
  assert.deepEqual(builderSpot({ x: 2, y: 3 }, { width: 2, height: 2 }, 10), { x: 2.9, y: 5.55 });
  assert.deepEqual(builderSpot({ x: 2, y: 8 }, { width: 2, height: 2 }, 10), { x: 2.9, y: 9.65 });
});

test('asura fields grow their red millet through every stage, ending ripe', () => {
  const anim = buildingAnimation(at('FIELDS'), false, 'ASURA')!;
  assert.deepEqual(anim.frames, ['asura-fields-0', 'asura-fields-1', 'asura-fields-2', 'asura-fields-3']);
  assert.equal(anim.still, 'asura-fields-3');
});

test("the asura Sabha's banner waves there and back", () => {
  const anim = buildingAnimation(at('SABHA'), false, 'ASURA')!;
  assert.deepEqual(anim.frames, ['asura-sabha-0', 'asura-sabha-1', 'asura-sabha-2', 'asura-sabha-1']);
  assert.equal(anim.still, 'asura-sabha-0');
});

test('asura buildings without frames, and asura scaffolding, stand still', () => {
  for (const type of ['BARRACKS', 'ROPE_POST'] as const) {
    assert.equal(buildingAnimation(at(type), true, 'ASURA'), null);
  }
  assert.equal(buildingAnimation(at('FIELDS', 0), false, 'ASURA'), null);
});

test('asura frames keep one size and anchor per animation', () => {
  for (const anim of [buildingAnimation(at('FIELDS'), false, 'ASURA')!, buildingAnimation(at('SABHA'), false, 'ASURA')!]) {
    const first = ART[anim.frames[0]];
    for (const key of [...anim.frames, anim.still]) {
      const s = ART[key];
      assert.deepEqual([s.width, s.height, s.anchorX, s.anchorY], [first.width, first.height, first.anchorX, first.anchorY]);
    }
  }
});

test('the second builder takes every build after the one that ends first', () => {
  const sites = secondBuilderSites([
    { id: 'b1', upgradeFinishesAt: '2026-12-20T03:10:00Z' },
    { id: 'b2', upgradeFinishesAt: '2026-12-20T03:05:00Z' },
    { id: 'b3', upgradeFinishesAt: null },
  ]);
  assert.deepEqual([...sites], ['b1']);
  assert.equal(secondBuilderSites([{ id: 'b1', upgradeFinishesAt: '2026-12-20T03:10:00Z' }]).size, 0);
  const anim = builderAnimation({ x: 2, y: 3, upgradeFinishesAt: '2026-12-19T03:00:00Z' }, true)!;
  assert.deepEqual(anim.frames, ['builder2-raise', 'builder2-swing', 'builder2-strike', 'builder2-follow']);
});
