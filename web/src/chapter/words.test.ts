import { test } from 'node:test';
import assert from 'node:assert/strict';
import { championLine } from './words.ts';

test('the raid card says who led the asura raid and what he did', () => {
  assert.equal(championLine({ champion: null }), '');
  assert.equal(championLine({}), '');
  assert.equal(championLine({ champion: 'Durjaya', astra: null, championFell: false }), ' Durjaya led it.');
  assert.equal(championLine({ champion: 'Durjaya', astra: 'Vayavyastra', championFell: true }),
    ' Durjaya led it and fired the Vayavyastra at your defenders, and fell.');
});
