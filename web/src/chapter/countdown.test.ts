import { test } from 'node:test';
import assert from 'node:assert/strict';
import { holderLine, nextLine, ringShare, timeLine } from './countdown.ts';

test('the bar reads the countdown and who holds the amrita', () => {
  const held = { status: 'HELD_BY_YOU', secondsLeft: 41 * 60 + 12, raidSeconds: 6 * 60 };
  assert.equal(timeLine(held), 'Amrita countdown 41:12');
  assert.equal(holderLine(held), 'You hold the amrita');
  assert.equal(nextLine(held), 'Next asura raid in about 6 min. They raid every 8 minutes.');
});

test('the asuras holding it asks for a raid on their camp', () => {
  const theirs = { status: 'HELD_BY_RIVAL', secondsLeft: 600, raidSeconds: null };
  assert.equal(holderLine(theirs), 'The asuras hold the amrita');
  assert.equal(nextLine(theirs), 'Win a raid on their camp to take it back.');
});

test('at the altar and after the end', () => {
  const altar = { status: 'AT_ALTAR', secondsLeft: 0, raidSeconds: null };
  assert.equal(holderLine(altar), 'The amrita waits on the shore altar');
  assert.equal(timeLine(altar), 'The countdown has ended');
});

test('the ring empties over the hour', () => {
  assert.equal(ringShare(3_600), 1);
  assert.equal(ringShare(1_800), 0.5);
  assert.equal(ringShare(-5), 0);
});
