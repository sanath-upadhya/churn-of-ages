import { useState } from 'react';
import type { CampView, TrainingBuilding, UnitSpecView, UnitType } from '../types';
import { projectedAmount, formatDuration, secondsUntil } from '../time';
import { batchesAt, finishedSoFar, freeRoom, freeSpace, maxTrainable, trainBlocker, trainedBy, trainingLevel } from '../training';

interface Props {
  camp: CampView;
  /** Which building's training to show: the barracks, the stable for riders, or the siege workshop. */
  building: TrainingBuilding;
  /** Every unit the camp's side trains; the panel shows the ones this building trains. */
  units: UnitSpecView[];
  nowMs: number;
  busy: boolean;
  onTrain(unitType: UnitType, count: number): void;
  onCancel(batchId: string): void;
}

/**
 * Training in the barracks or the stable. Every barracks in the camp shares one queue and one
 * army, so this panel shows the same thing whichever barracks is selected. The stable trains
 * riders in a queue of its own, side by side with the barracks; riders still take army space.
 */
export function BarracksPanel({ camp, building, units: allUnits, nowMs, busy, onTrain, onCancel }: Props) {
  const army = camp.army;
  const stable = building === 'STABLE';
  const siege = building === 'SIEGE_WORKSHOP';
  const units = allUnits.filter((u) => (u.trainedAt ?? 'BARRACKS') === building);
  const names = new Map(allUnits.map((u) => [u.type, u]));
  const trained = trainedBy(camp, nowMs);
  const queue = batchesAt(camp, allUnits, building);
  const title = stable ? 'Riders' : siege ? 'Siege units' : 'Training';
  const where = stable ? 'stable' : siege ? 'siege workshop' : 'barracks';

  if (trainingLevel(camp, building) < 1) {
    return (
      <section className="panel barracks">
        <h2>{title}</h2>
        <p className="hint">Training opens once the {where} is built.</p>
      </section>
    );
  }

  return (
    <section className="panel barracks">
      <h2>{title}</h2>
      <dl className="stats">
        <dt>Army space</dt>
        <dd>{army.armyUsed} of {army.armySpace} used</dd>
        {stable && (
          <>
            <dt>Stable</dt>
            <dd>{army.ridersUsed} of {army.riderCap} riders</dd>
          </>
        )}
        {siege && (
          <>
            <dt>Workshop</dt>
            <dd>{army.siegeUsed ?? 0} of {army.siegeCap ?? 0} siege units</dd>
          </>
        )}
        <dt>Queue</dt>
        <dd>{queue.length} of {stable ? army.stableSlots : siege ? army.siegeSlots ?? 0 : army.queueSlots} batches</dd>
      </dl>

      <h3>{stable ? 'Your riders' : siege ? 'Your siege units' : 'Your army'}</h3>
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
          <TrainRow key={u.type} camp={camp} unit={u} units={allUnits} nowMs={nowMs} busy={busy} onTrain={onTrain} />
        ))}
      </ul>

      {queue.length > 0 && (
        <>
          <h3>In training</h3>
          <ol className="queue-list">
            {queue.map((batch, i) => {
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
  units: UnitSpecView[];
  nowMs: number;
  busy: boolean;
  onTrain(unitType: UnitType, count: number): void;
}) {
  const { camp, unit, units, nowMs, busy, onTrain } = props;
  const [count, setCount] = useState(1);
  const have = {
    grain: Math.floor(projectedAmount(camp, 'GRAIN', nowMs)),
    timber: Math.floor(projectedAmount(camp, 'TIMBER', nowMs)),
  };
  const locked = unit.barracksLevel > trainingLevel(camp, unit.trainedAt);
  const buildingName = unit.trainedAt === 'STABLE' ? 'Stable' : unit.trainedAt === 'SIEGE_WORKSHOP' ? 'Workshop' : 'Barracks';
  const max = maxTrainable(camp, unit, have);
  const blocker = trainBlocker(camp, unit, count, nowMs, units);
  const spaceLimit = Math.max(
    1,
    Math.min(Math.floor(freeSpace(camp) / unit.housing), freeRoom(camp, unit.trainedAt)),
  );

  return (
    <li className={`build-item${locked ? ' locked' : ''}`}>
      <div className="build-head">
        <span className="build-name">{unit.name}</span>
        <span className="build-count">
          {locked
            ? `${buildingName} level ${unit.barracksLevel}`
            : `${unit.hitpoints} HP, ${unit.damagePerSecond} dmg/s`}
        </span>
      </div>
      <p className="build-desc">{unit.description}</p>
      <p className="unit-stats">
        {unit.range > 1 ? `Range ${unit.range} tiles` : 'Fights hand to hand'}
        {unit.housing > 1 && ` · ${unit.housing} army spaces`}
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
