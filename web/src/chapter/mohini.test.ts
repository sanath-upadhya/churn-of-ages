import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mohiniText } from './mohini.ts';
import type { MohiniView } from './types.ts';

const ready: MohiniView = { canCall: true, calledAt: null, spellEndsAt: null, spellOn: false, tapas: 100, spellMinutes: 10 };

test('offers Mohini while the asuras hold the amrita', () => {
  const t = mohiniText(ready, 140, 0)!;
  assert.equal(t.button, 'Call Mohini for 100 tapas');
  assert.equal(t.blocked, null);
  assert.match(t.lines[0], /10 minutes/);
});

test('says how much tapas is missing', () => {
  assert.equal(mohiniText(ready, 60, 0)!.blocked, 'You have 60 tapas and need 100.');
});

test('shows the spell while it lasts, with no button', () => {
  const t = mohiniText({ ...ready, canCall: false, spellOn: true, calledAt: 'x', spellEndsAt: 'y' }, 0, 125)!;
  assert.equal(t.button, null);
  assert.match(t.lines[0], /3 minutes more/);
});

test('shows nothing once the ruse is spent or you hold the pot', () => {
  assert.equal(mohiniText({ ...ready, canCall: false }, 500, 0), null);
});
