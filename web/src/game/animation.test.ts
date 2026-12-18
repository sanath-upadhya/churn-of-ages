import { test } from 'node:test';
import assert from 'node:assert/strict';
import { buildingAnimation, frameAt } from './animation.ts';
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
  assert.equal(buildingAnimation(at('BARRACKS'), false), null);
});

test('every frame in an animation is the same size and anchor, so swapping never shifts it', () => {
  for (const anim of [
    buildingAnimation(at('FIELDS'), false)!,
    buildingAnimation(at('SABHA'), false)!,
    buildingAnimation(at('ROPE_POST'), true)!,
  ]) {
    const first = ART[anim.frames[0]];
    for (const key of [...anim.frames, anim.still]) {
      const s = ART[key];
      assert.deepEqual([s.width, s.height, s.anchorX, s.anchorY], [first.width, first.height, first.anchorX, first.anchorY]);
    }
  }
});
