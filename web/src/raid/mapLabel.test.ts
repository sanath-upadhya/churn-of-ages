import { test } from 'node:test';
import assert from 'node:assert/strict';
import { raidDefender, raidMapLabel } from './mapLabel.ts';

test("a replay of the rival's raid shows your own deva camp", () => {
  const replay = { status: 'REPLAY', target: 'CAMP' } as const;
  assert.equal(raidMapLabel(replay), 'Your camp');
  assert.equal(raidDefender(replay), 'DEVA');
});

test("your raid on the rival's camp shows the asura camp, live or finished", () => {
  for (const status of ['ACTIVE', 'FINISHED'] as const) {
    const raid = { status, target: 'CAMP' } as const;
    assert.equal(raidMapLabel(raid), 'Asura camp');
    assert.equal(raidDefender(raid), 'ASURA');
  }
});

test('a raid on the shore altar is labelled as the altar', () => {
  assert.equal(raidMapLabel({ status: 'ACTIVE', target: 'ALTAR' }), 'Shore altar');
  assert.equal(raidDefender({ status: 'ACTIVE' }), 'ASURA');
});

test("the horse's treasure raid is labelled as the dais", () => {
  const raid = { status: 'ACTIVE', target: 'ALTAR', structures: [{ type: 'DAIS' }, { type: 'SNARE' }] } as const;
  assert.equal(raidMapLabel(raid), 'Shore dais');
});

test("the gem's treasure raid is labelled as the gem altar", () => {
  const raid = { status: 'ACTIVE', target: 'ALTAR', structures: [{ type: 'GEM_ALTAR' }, { type: 'SEAL_STONE' }] } as const;
  assert.equal(raidMapLabel(raid), 'Gem altar');
});

test("the tree's treasure raid is labelled as the thorn hedge", () => {
  const raid = { status: 'ACTIVE', target: 'ALTAR', structures: [{ type: 'TREE_ALTAR' }, { type: 'THORN_HEDGE' }] } as const;
  assert.equal(raidMapLabel(raid), 'Thorn hedge');
});

test("the Kalpavriksha's treasure raid is labelled as the tree altar", () => {
  const raid = { status: 'ACTIVE', target: 'ALTAR', structures: [{ type: 'KALPA_ALTAR' }, { type: 'FIRE_BRAZIER' }] } as const;
  assert.equal(raidMapLabel(raid), 'Tree altar');
});

test("the finale's treasure raid is labelled as the amrita altar", () => {
  const raid = { status: 'ACTIVE', target: 'ALTAR', structures: [{ type: 'AMRITA_ALTAR' }, { type: 'STOCKADE' }] } as const;
  assert.equal(raidMapLabel(raid), 'Amrita altar');
});
