import { test } from 'node:test';
import assert from 'node:assert/strict';
import { afterClose, GRACE_MS, pollingNeeded, showReconnecting } from './liveState.ts';

test('no polling while the socket is live', () => {
  assert.equal(pollingNeeded('live', 0, 60_000), false);
});

test('polling waits out a short drop, then switches back on', () => {
  assert.equal(pollingNeeded('down', 10_000, 10_000 + GRACE_MS - 1), false);
  assert.equal(pollingNeeded('down', 10_000, 10_000 + GRACE_MS), true);
  assert.equal(pollingNeeded('connecting', 0, GRACE_MS), true);
});

test('a tab that gave up the socket polls at once', () => {
  assert.equal(pollingNeeded('off', 10_000, 10_000), true);
  assert.equal(pollingNeeded('idle', 10_000, 10_000), true);
});

test('the reconnecting note shows only while trying, after the grace period', () => {
  assert.equal(showReconnecting('down', 0, GRACE_MS - 1), false);
  assert.equal(showReconnecting('down', 0, GRACE_MS), true);
  assert.equal(showReconnecting('connecting', 0, GRACE_MS), true);
  assert.equal(showReconnecting('off', 0, 60_000), false);
  assert.equal(showReconnecting('live', 0, 60_000), false);
});

test("the server's close codes decide what happens next", () => {
  assert.equal(afterClose(4401), 'signed-out');
  assert.equal(afterClose(4409), 'off');
  assert.equal(afterClose(1006), 'down');
  assert.equal(afterClose(1000), 'down');
});
