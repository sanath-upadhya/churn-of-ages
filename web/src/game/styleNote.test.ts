import { test } from 'node:test';
import assert from 'node:assert/strict';
import { styleChangeNote } from './styleNote.ts';

test('the note names the new style', () => {
  assert.equal(styleChangeNote('Warli', false), 'Now showing your camp in Warli');
});

test('during a raid the note says the change waits for the raid to end', () => {
  assert.equal(styleChangeNote('Warli', true), 'Your camp will show in Warli after this raid');
});
