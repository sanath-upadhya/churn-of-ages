import { test } from 'node:test';
import assert from 'node:assert/strict';
import { activeSide, bothLine, keptLine, locksLine } from './side.ts';
import type { SideView } from './types.ts';

const gem: SideView = {
  treasureKey: 'KAUSTUBHA', treasure: 'Kaustubha gem', status: 'HELD_BY_YOU', active: true, risesAtPercent: 70,
  locksWithKey: 'PARIJATA', locksWith: 'Parijata tree', locksAtPercent: 75,
};

test('the side treasure counts as fought over only while it is active', () => {
  assert.equal(activeSide({ side: gem }), gem);
  assert.equal(activeSide({ side: { ...gem, active: false, status: 'KEPT_BY_YOU' } }), null);
  assert.equal(activeSide({ side: null }), null);
  assert.equal(activeSide({}), null);
});

test('the banner says when the gem locks and who keeps it', () => {
  assert.equal(locksLine(gem), 'Whoever holds it when the Parijata tree rises at 75% keeps it for good.');
  assert.equal(keptLine({ ...gem, status: 'KEPT_BY_RIVAL' }),
    'The asuras kept the Kaustubha gem, so you need to keep the Parijata tree.');
  assert.match(keptLine({ ...gem, status: 'KEPT_BY_YOU' }) ?? '', /yours for good/);
  assert.equal(keptLine(gem), null);
});

test('a won chapter with two treasures says which you kept', () => {
  const c = { treasure: 'Parijata tree', sideTreasure: 'Kaustubha gem' };
  assert.equal(bothLine({ ...c, yours: true, sideYours: true }), 'You kept both the Kaustubha gem and the Parijata tree.');
  assert.equal(bothLine({ ...c, yours: false, sideYours: true }), 'You kept the Kaustubha gem; the asuras kept the Parijata tree.');
  assert.equal(bothLine({ ...c, yours: true, sideYours: false }), 'You kept the Parijata tree; the asuras kept the Kaustubha gem.');
});
