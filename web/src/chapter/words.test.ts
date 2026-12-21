import { test } from 'node:test';
import assert from 'node:assert/strict';
import { cameBackLine, championLine } from './words.ts';

test('the raid card says who led the asura raid and what he did', () => {
  assert.equal(championLine({ champion: null }), '');
  assert.equal(championLine({}), '');
  assert.equal(championLine({ champion: 'Durjaya', astra: null, championFell: false }), ' Durjaya led it.');
  assert.equal(championLine({ champion: 'Durjaya', astra: 'Vayavyastra', championFell: true }),
    ' Durjaya led it and fired the Vayavyastra at your defenders, and fell.');
});

test('it says who the Parijata tree brought back', () => {
  assert.equal(cameBackLine([]), '');
  assert.equal(cameBackLine(undefined), '');
  assert.equal(cameBackLine([{ name: 'Guardian', count: 1 }]), ' 1 Guardian was brought back by the Parijata tree.');
  assert.equal(cameBackLine([{ name: 'Guardian', count: 2 }, { name: 'Sky archer', count: 1 }]),
    ' 2 Guardians, 1 Sky archer were brought back by the Parijata tree.');
});

test('it says when Durjaya fired his gust twice', () => {
  assert.equal(championLine({ champion: 'Durjaya', astra: 'Vayavyastra', astrasFired: 2 }),
    ' Durjaya led it and fired the Vayavyastra twice at your defenders.');
  assert.equal(championLine({ champion: 'Durjaya', astra: 'Vayavyastra', astrasFired: 1 }),
    ' Durjaya led it and fired the Vayavyastra at your defenders.');
});
