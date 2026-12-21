import type { BuildingSpecView, BuildingView, CampView } from '../types';
import { builderFree, canAfford, sabhaLevel } from '../rules';
import { formatDuration, secondsUntil } from '../time';
import { Cost } from './Cost';

interface Props {
  camp: CampView;
  building: BuildingView;
  spec: BuildingSpecView;
  nowMs: number;
  busy: boolean;
  onUpgrade(id: string): void;
  onClose(): void;
}

export function BuildingPanel({ camp, building, spec, nowMs, busy, onUpgrade, onClose }: Props) {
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
        || current.tapasPerHour > 0) && (
        <dl className="stats">
          {current.grainPerHour > 0 && (<><dt>Grain</dt><dd>{current.grainPerHour} an hour</dd></>)}
          {current.timberPerHour > 0 && (<><dt>Timber</dt><dd>{current.timberPerHour} an hour</dd></>)}
          {current.storageCap > 0 && (<><dt>Storage</dt><dd>{current.storageCap.toLocaleString()} of grain and timber</dd></>)}
          {current.tapasPerHour > 0 && (<><dt>Tapas</dt><dd>{current.tapasPerHour} an hour</dd></>)}
          {current.tapasStorage > 0 && (<><dt>Stores</dt><dd>{current.tapasStorage.toLocaleString()} tapas</dd></>)}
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
          <Cost level={next} />
          {(next.grainPerHour > 0 || next.timberPerHour > 0) && (
            <p className="hint">
              Produces {next.grainPerHour > 0 ? `${next.grainPerHour} grain` : `${next.timberPerHour} timber`} an hour
            </p>
          )}
          {next.storageCap > 0 && <p className="hint">Stores {next.storageCap.toLocaleString()} of grain and timber</p>}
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
    </section>
  );
}
