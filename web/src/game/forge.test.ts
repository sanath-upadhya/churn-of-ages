import { test } from 'node:test';
import assert from 'node:assert/strict';
import { forgeBonus, forgeNote } from './forge.ts';

test('troops forged at no level carry no note', () => {
  assert.equal(forgeNote(undefined), null);
  assert.equal(forgeNote({ weapons: 0, armor: 0, job: null, jobFinishesAt: null }), null);
});

test('the note names each forged line with its level', () => {
  assert.equal(forgeNote({ weapons: 2, armor: 1, job: null, jobFinishesAt: null }), 'Weapons 2, armour 1');
  assert.equal(forgeNote({ weapons: 0, armor: 3, job: 'WEAPONS', jobFinishesAt: null }), 'Armour 3');
});

test('each level adds its share of damage or hitpoints', () => {
  assert.equal(forgeBonus('WEAPONS', 2, 10), '+20% damage');
  assert.equal(forgeBonus('ARMOR', 3, 10), '+30% hitpoints');
});
