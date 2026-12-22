import type { BuildingSpecView, BuildingView, CampView } from '../types';
import { builderFree, canAfford, raiseAllSeconds, sabhaLevel, wallsAtLevel } from '../rules';
import { formatDuration, secondsUntil } from '../time';
import { Cost } from './Cost';

interface Props {
  camp: CampView;
  building: BuildingView;
  spec: BuildingSpecView;
  nowMs: number;
  busy: boolean;
  /** Whether this building is picked up to move. */
  moving: boolean;
  onUpgrade(id: string): void;
  /** Raise every finished wall at this level to the next, together. */
  onRaiseWalls(fromLevel: number): void;
  onMove(on: boolean): void;
  onClose(): void;
}

export function BuildingPanel({
  camp, building, spec, nowMs, busy, moving, onUpgrade, onRaiseWalls, onMove, onClose,
}: Props) {
  const current = building.level > 0 ? spec.levels[building.level - 1] : null;
  const next = spec.levels[building.level] ?? null;
  const upgrading = building.upgradeFinishesAt !== null;
  const left = upgrading ? secondsUntil(building.upgradeFinishesAt!, nowMs) : 0;

  let reason: string | null = null;
  if (!next) reason = 'Highest level';
  else if (spec.type !== 'SABHA' && next.level > sabhaLevel(camp)) reason = `Needs Sabha level ${next.level}`;
  else if (!builderFree(camp, nowMs)) reason = 'Builder busy';
  else if (!canAfford(camp, next, nowMs)) reason = 'Not enough resources';

  return (
    <section className="panel">
      <div className="panel-head">
        <h2>{spec.name}</h2>
        <button type="button" className="link" onClick={onClose}>Back to build menu</button>
      </div>
      <p className="level-line">
        {building.level === 0 ? 'Under construction' : `Level ${building.level} of ${spec.levels.length}`}
      </p>
      <p className="build-desc">{spec.description}</p>

      {current && (current.grainPerHour > 0 || current.timberPerHour > 0 || current.storageCap > 0
        || current.tapasPerHour > 0 || (current.orePerHour ?? 0) > 0) && (
        <dl className="stats">
          {current.grainPerHour > 0 && (<><dt>Grain</dt><dd>{current.grainPerHour} an hour</dd></>)}
          {current.timberPerHour > 0 && (<><dt>Timber</dt><dd>{current.timberPerHour} an hour</dd></>)}
          {current.storageCap > 0 && (<><dt>Storage</dt><dd>{current.storageCap.toLocaleString()} of grain, timber and ore</dd></>)}
          {current.tapasPerHour > 0 && (<><dt>Tapas</dt><dd>{current.tapasPerHour} an hour</dd></>)}
          {current.tapasStorage > 0 && (<><dt>Stores</dt><dd>{current.tapasStorage.toLocaleString()} tapas</dd></>)}
          {(current.orePerHour ?? 0) > 0 && (<><dt>Ore</dt><dd>{current.orePerHour} an hour</dd></>)}
        </dl>
      )}

      {upgrading ? (
        <div className="upgrade-box">
          <p>
            {building.level === 0 ? 'Building' : `Upgrading to level ${building.level + 1}`}:{' '}
            <strong>{left > 0 ? formatDuration(left) : 'finishing'}</strong> left
          </p>
        </div>
      ) : next ? (
        <div className="upgrade-box">
          <p>Level {next.level} costs</p>
          <Cost level={next} cutPercent={camp.buildTimeCutPercent} />
          {(next.grainPerHour > 0 || next.timberPerHour > 0) && (
            <p className="hint">
              Produces {next.grainPerHour > 0 ? `${next.grainPerHour} grain` : `${next.timberPerHour} timber`} an hour
            </p>
          )}
          {next.storageCap > 0 && <p className="hint">Stores {next.storageCap.toLocaleString()} of grain, timber and ore</p>}
          {(next.orePerHour ?? 0) > 0 && <p className="hint">Digs {next.orePerHour} ore an hour</p>}
          {next.tapasPerHour > 0 && (
            <p className="hint">Makes {next.tapasPerHour} tapas an hour and stores {next.tapasStorage.toLocaleString()}</p>
          )}
          <button type="button" disabled={reason !== null || busy} onClick={() => onUpgrade(building.id)}>
            {reason ?? `Upgrade to level ${next.level}`}
          </button>
        </div>
      ) : (
        <p className="hint">This building is at its highest level.</p>
      )}

      {spec.type === 'WALL' && building.level > 0 && !upgrading && next && (
        <RaiseEveryWall camp={camp} spec={spec} level={building.level} nowMs={nowMs} busy={busy} onRaise={onRaiseWalls} />
      )}

      {building.level > 0 && !upgrading && (
        <div className="upgrade-box">
          {moving ? (
            <>
              <p className="hint">Click where it should stand. Right-click or press Esc to cancel.</p>
              <button type="button" className="secondary" onClick={() => onMove(false)}>Cancel move</button>
            </>
          ) : (
            <>
              <p className="hint">Pick it up and set it down somewhere free. Moving is free and instant.</p>
              <button type="button" className="secondary" disabled={busy} onClick={() => onMove(true)}>Move</button>
            </>
          )}
        </div>
      )}
    </section>
  );
}

interface RaiseProps {
  camp: CampView;
  spec: BuildingSpecView;
  level: number;
  nowMs: number;
  busy: boolean;
  onRaise(fromLevel: number): void;
}

/** Every finished wall at this level goes up a level together, as one build for one builder. */
function RaiseEveryWall({ camp, spec, level, nowMs, busy, onRaise }: RaiseProps) {
  const next = spec.levels[level];
  const count = wallsAtLevel(camp, level);
  if (!next || count < 2) return null;
  const total = { ...next, grain: next.grain * count, timber: next.timber * count, buildSeconds: raiseAllSeconds(next.buildSeconds, count) };
  let reason: string | null = null;
  if (next.level > sabhaLevel(camp)) reason = `Needs Sabha level ${next.level}`;
  else if (!builderFree(camp, nowMs)) reason = 'Builder busy';
  else if (!canAfford(camp, total, nowMs)) reason = 'Not enough resources';
  return (
    <div className="upgrade-box">
      <p>
        Raise every wall: <strong>{count} walls</strong> at level {level} go to level {next.level} together, as one
        build for one builder.
      </p>
      <Cost level={total} cutPercent={camp.buildTimeCutPercent} />
      <button type="button" disabled={reason !== null || busy} onClick={() => onRaise(level)}>
        {reason ?? `Raise all ${count}`}
      </button>
    </div>
  );
}
