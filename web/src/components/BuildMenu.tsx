import type { BuildingSpecView, BuildingType, CampView } from '../types';
import { builderFree, canAfford, countOf, maxCount } from '../rules';
import { Cost } from './Cost';

interface Props {
  camp: CampView;
  catalog: BuildingSpecView[];
  nowMs: number;
  placing: BuildingType | null;
  onPlace(type: BuildingType | null): void;
}

export function BuildMenu({ camp, catalog, nowMs, placing, onPlace }: Props) {
  const free = builderFree(camp, nowMs);
  return (
    <section className="panel">
      <h2>Build</h2>
      {placing === 'WALL' ? (
        <p className="hint">
          Click a tile for one wall, or drag along a row or column to lay a run: the whole run is one build. Right-click
          or press Esc to cancel.
        </p>
      ) : placing ? (
        <p className="hint">Click a spot on the map to place it. Right-click or press Esc to cancel.</p>
      ) : (
        <p className="hint">Choose a building, then click where it should go. Click a building on the map to upgrade it.</p>
      )}
      <ul className="build-list">
        {catalog
          .filter((spec) => spec.type !== 'SABHA' && spec.maxCountBySabhaLevel.some((n) => n > 0))
          .map((spec) => {
            const have = countOf(camp, spec.type);
            const max = maxCount(spec, camp);
            const first = spec.levels[0];
            const reason =
              have >= max ? 'Raise the Sabha to build more'
                : !free ? 'Builder busy'
                  : !canAfford(camp, first, nowMs) ? 'Not enough resources'
                    : null;
            const active = placing === spec.type;
            return (
              <li key={spec.type} className={`build-item${active ? ' active' : ''}`}>
                <div className="build-head">
                  <span className="build-name">{spec.name}</span>
                  <span className="build-count">{have} / {max}</span>
                </div>
                <p className="build-desc">{spec.description}</p>
                <div className="build-foot">
                  <Cost level={first} cutPercent={camp.buildTimeCutPercent} />
                  <button
                    type="button"
                    disabled={!active && reason !== null}
                    title={reason ?? undefined}
                    onClick={() => onPlace(active ? null : spec.type)}
                  >
                    {active ? 'Cancel' : reason ?? 'Place'}
                  </button>
                </div>
              </li>
            );
          })}
      </ul>
    </section>
  );
}
