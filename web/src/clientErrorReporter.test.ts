import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createReporter, MOST_REPORTS, type ClientError } from './clientErrorReporter.ts';

function reporter() {
  const sent: ClientError[] = [];
  return { sent, report: createReporter((e) => sent.push(e)) };
}

test('an error is sent once, however often it is thrown', () => {
  const { sent, report } = reporter();
  for (let frame = 0; frame < 60; frame++) report('error', new TypeError('no such tile'));
  assert.equal(sent.length, 1);
  assert.equal(sent[0].message, 'TypeError: no such tile');
  assert.ok(sent[0].stack.length > 0);
});

test('one page load sends only a few', () => {
  const { sent, report } = reporter();
  for (let n = 0; n < 50; n++) report('error', new Error(`error ${n}`));
  assert.equal(sent.length, MOST_REPORTS);
});

test('things that are not errors are reported too, and harmless ones are not', () => {
  const { sent, report } = reporter();
  report('unhandled_rejection', 'just text');
  report('unhandled_rejection', undefined);
  report('error', 'ResizeObserver loop completed with undelivered notifications.');
  assert.deepEqual(sent.map((e) => e.message), ['just text', 'undefined']);
});
