import { useEffect, useState } from 'react';
import type { CampView } from '../types';
import { projectedAmount, formatDuration, secondsUntil } from '../time';
import { latestRisen, percent, projectedProgress } from './project';
import type { ChurnView } from './types';
import { shoreFor } from '../chapter/shore';

interface Props {
  churn: ChurnView;
  camp: CampView;
  nowMs: number;
  busy: boolean;
  onStart(workers: number): void;
  onRecall(): void;
}

/** Station workers at the rope post, watch the shift, and see what rose. */
export function RopePostPanel({ churn, camp, nowMs, busy, onStart, onRecall }: Props) {
  const post = churn.ropePost;
  const mine = churn.sides[churn.playerSide];
  const [workers, setWorkers] = useState(Math.max(1, post.workerSlots));
  useEffect(() => {
    // Default to a full rope post whenever it gains slots.
    setWorkers(Math.max(1, post.workerSlots));
  }, [post.workerSlots]);

  const shiftLeft = mine.shiftEndsAt ? secondsUntil(mine.shiftEndsAt, nowMs) : 0;
  const onShift = mine.shiftEndsAt !== null && shiftLeft > 0;
  const stopped = projectedProgress(churn, nowMs) >= churn.limit;
  const cost = workers * post.grainPerWorker;
  const grain = Math.floor(projectedAmount(camp, 'GRAIN', nowMs));
  const risen = latestRisen(churn);

  let reason: string | null = null;
  if (stopped) reason = 'The meter has stopped';
  else if (grain < cost) reason = 'Not enough grain';

  return (
    <section className="panel rope-post">
      <h2>Rope post</h2>
      {risen && <RisenNote churn={churn} />}
      {!post.built ? (
        <p className="hint">Build a rope post, then station workers there to pull Vasuki and move the churn meter.</p>
      ) : post.level === 0 ? (
        <p className="hint">Your rope post is still being built. Workers can pull once it's finished.</p>
      ) : onShift ? (
        <div className="shift-box">
          <p>
            <strong>{mine.workers} {mine.workers === 1 ? 'worker is' : 'workers are'}</strong> pulling,
            adding {percent(mine.pullPerHour, churn.meterFull)} to the meter an hour.
          </p>
          <p>Shift ends in <strong>{formatDuration(shiftLeft)}</strong>.</p>
          <button type="button" className="secondary" disabled={busy} onClick={onRecall}>
            Call workers home
          </button>
          <p className="hint">Calling them home early doesn't give their grain back.</p>
        </div>
      ) : (
        <div className="shift-box">
          <p className="hint">
            Level {post.level} holds {post.workerSlots} workers. Each eats {post.grainPerWorker} grain for a{' '}
            {formatDuration(post.shiftSeconds)} shift and adds {percent(post.pullPerWorkerPerHour, churn.meterFull)} an hour.
          </p>
          <div className="worker-picker">
            <button type="button" className="step" aria-label="Fewer workers" disabled={workers <= 1}
              onClick={() => setWorkers((w) => Math.max(1, w - 1))}>−</button>
            <span className="worker-count">{workers} {workers === 1 ? 'worker' : 'workers'}</span>
            <button type="button" className="step" aria-label="More workers" disabled={workers >= post.workerSlots}
              onClick={() => setWorkers((w) => Math.min(post.workerSlots, w + 1))}>+</button>
            <span className="cost-grain">{cost} grain</span>
          </div>
          <button type="button" disabled={busy || reason !== null} onClick={() => onStart(workers)}>
            {reason ?? 'Start pulling'}
          </button>
        </div>
      )}
      <p className="hint pull-share">
        Your pull since the last treasure: {Math.round(mine.pullSinceLastTreasure)}. The side that pulled more
        gets the first raid when the next treasure rises.
      </p>
    </section>
  );
}

function RisenNote({ churn }: { churn: ChurnView }) {
  const risen = latestRisen(churn)!;
  const first = risen.firstRaid;
  const youFirst = first === churn.playerSide;
  return (
    <div className="risen-note">
      <strong>{risen.name} has risen at {shoreFor(risen.key).place}.</strong>{' '}
      {first === null
        ? 'Both sides pulled the same, so neither gets the first raid.'
        : youFirst
          ? 'You pulled more, so the first raid is yours.'
          : 'The asuras pulled more, so they get the first raid.'}{' '}
      Raids arrive in a later update.
    </div>
  );
}
