import { test } from 'node:test';
import assert from 'node:assert/strict';
import { pullShare } from './project.ts';
import type { ChurnView } from './types.ts';

function churn(deva: number, asura: number): ChurnView {
  const side = (pull: number) => ({
    workers: null, pullPerHour: 0, shiftStartedAt: null, shiftEndsAt: null, pullSinceLastTreasure: pull, totalPull: pull,
  });
  return { sides: { DEVA: side(deva), ASURA: side(asura) } } as unknown as ChurnView;
}

test('pull share says who gets the first raid window, ties going to you', () => {
  assert.equal(pullShare(churn(0, 0)), null);
  assert.deepEqual(pullShare(churn(300, 700)), { deva: 30, asura: 70, devaLead: false });
  assert.deepEqual(pullShare(churn(500, 500)), { deva: 50, asura: 50, devaLead: true });
});
