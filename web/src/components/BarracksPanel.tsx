import { useState } from 'react';
import type { CampView, UnitSpecView, UnitType } from '../types';
import { projectedAmount, formatDuration, secondsUntil } from '../time';
import { finishedSoFar, freeSpace, maxTrainable, trainBlocker, trainedBy } from '../training';

interface Props {
  camp: CampView;
  units: UnitSpecView[];
  nowMs: number;
  busy: boolean;
  onTrain(unitType: UnitType, count: number): void;
  onCancel(batchId: string): void;
}

/**
 * Training in the barracks. Every barracks in the camp shares one queue and one army, so
 * this panel shows the same thing whichever barracks is selected.
 */
export function BarracksPanel({ camp, units, nowMs, busy, onTrain, onCancel }: Props) {
  const army = camp.army;
  const names = new Map(units.map((u) => [u.type, u]));
  const trained = trainedBy(camp, nowMs);

  if (army.barracksLevel < 1) {
    return (
      <section className="panel barracks">
        <h2>Training</h2>
        <p className="hint">Training opens once the barracks is built.</p>
      </section>
    );
  }

  return (
    <section className="panel barracks">
      <h2>Training</h2>
      <dl className="stats">
        <dt>Army space</dt>
        <dd>{army.armyUsed} of {army.armySpace} used</dd>
        <dt>Queue</dt>
        <dd>{army.queue.length} of {army.queueSlots} batches</dd>
      </dl>

      <h3>Your army</h3>
      <ul className="army-list">
        {units.map((u) => (
          <li key={u.type}>
            <span className="army-count">{trained[u.type] ?? 0}</span> {plural(u, trained[u.type] ?? 0)}
          </li>
        ))}
      </ul>

      <h3>Train</h3>
      <ul className="build-list">
        {units.map((u) => (
          <TrainRow key={u.type} camp={camp} unit={u} nowMs={nowMs} busy={busy} onTrain={onTrain} />
        ))}
      </ul>

      {army.queue.length > 0 && (
        <>
          <h3>In training</h3>
          <ol className="queue-list">
            {army.queue.map((batch, i) => {
              const unit = names.get(batch.unitType)!;
              const done = finishedSoFar(batch, nowMs);
              const started = Date.parse(batch.startsAt) <= nowMs;
              const allLeft = secondsUntil(batch.finishesAt, nowMs);
              return (
                <li key={batch.id} className="queue-item">
                  <div className="queue-head">
                    <span className="build-name">{batch.count} {plural(unit, batch.count)}</span>
                    <button type="button" className="link" disabled={busy} onClick={() => onCancel(batch.id)}>
                      Cancel
                    </button>
                  </div>
                  {started ? (
                    <>
                      <progress max={batch.count} value={done} />
                      <p className="hint">
                        {done} of {batch.count} trained
                        {done < batch.count && <>, all done in <strong>{formatDuration(allLeft)}</strong></>}
                      </p>
                    </>
                  ) : (
                    <p className="hint">
                      {i === 0 ? 'Starting' : 'Waiting'}: starts in {formatDuration(secondsUntil(batch.startsAt, nowMs))}
                    </p>
                  )}
                </li>
              );
            })}
          </ol>
          <p className="hint">Cancelling gives back the full cost of the units not yet trained.</p>
        </>
      )}
    </section>
  );
}

function TrainRow(props: {
  camp: CampView;
  unit: UnitSpecView;
  nowMs: number;
  busy: boolean;
  onTrain(unitType: UnitType, count: number): void;
}) {
  const { camp, unit, nowMs, busy, onTrain } = props;
  const [count, setCount] = useState(1);
  const have = {
    grain: Math.floor(projectedAmount(camp, 'GRAIN', nowMs)),
    timber: Math.floor(projectedAmount(camp, 'TIMBER', nowMs)),
  };
  const locked = unit.barracksLevel > camp.army.barracksLevel;
  const max = maxTrainable(camp, unit, have);
  const blocker = trainBlocker(camp, unit, count, nowMs);
  const spaceLimit = Math.max(1, Math.floor(freeSpace(camp) / unit.housing));

  return (
    <li className={`build-item${locked ? ' locked' : ''}`}>
      <div className="build-head">
        <span className="build-name">{unit.name}</span>
        <span className="build-count">
          {locked ? `Barracks level ${unit.barracksLevel}` : `${unit.hitpoints} HP, ${unit.damagePerSecond} dmg/s`}
        </span>
      </div>
      <p className="build-desc">{unit.description}</p>
      <p className="unit-stats">
        {unit.range > 1 ? `Range ${unit.range} tiles` : 'Fights hand to hand'}
        {' · '}
        <span className="cost-grain">{unit.grain} grain</span>
        {unit.timber > 0 && <> <span className="cost-timber">{unit.timber} timber</span></>}
        {' · '}
        <span className="cost-time">{formatDuration(unit.trainSeconds)}</span> each
      </p>
      {!locked && (
        <div className="build-foot">
          <label className="count-field">
            <span className="sr-only">How many {plural(unit, 2)}</span>
            <button type="button" className="step" aria-label="One fewer" disabled={count <= 1}
              onClick={() => setCount((c) => Math.max(1, c - 1))}>−</button>
            <input
              type="number"
              min={1}
              max={spaceLimit}
              value={count}
              onChange={(e) => setCount(clamp(Number(e.target.value), spaceLimit))}
            />
            <button type="button" className="step" aria-label="One more" disabled={count >= spaceLimit}
              onClick={() => setCount((c) => clamp(c + 1, spaceLimit))}>+</button>
            {max > 1 && (
              <button type="button" className="link max" onClick={() => setCount(max)}>Max {max}</button>
            )}
          </label>
          <button
            type="button"
            disabled={blocker !== null || busy}
            title={blocker ?? `${unit.grain * count} grain${unit.timber ? `, ${unit.timber * count} timber` : ''}, ${formatDuration(unit.trainSeconds * count)}`}
            onClick={() => onTrain(unit.type, count)}
          >
            {blocker ?? `Train ${count}`}
          </button>
        </div>
      )}
    </li>
  );
}

function clamp(n: number, max: number): number {
  if (!Number.isFinite(n)) return 1;
  return Math.max(1, Math.min(max, Math.floor(n)));
}

function plural(unit: UnitSpecView, n: number): string {
  const name = unit.name.toLowerCase();
  return n === 1 ? name : `${name}s`;
}
