import { secondsUntil } from '../time';
import type { BuildingSpecView } from '../types';
import type { RaidWarningView } from './types';
import { armsLine, countdown, reachLine, warningReason } from './watch';

interface Props {
  level: number;
  spec: BuildingSpecView;
  warning: RaidWarningView | null;
  nowMs: number;
}

/** The watchtower's panel, from chapter six: how far it sees, and the raid it sees coming. */
export function WatchtowerPanel({ level, spec, warning, nowMs }: Props) {
  const reach = spec.levels.find((l) => l.level === level)?.warningSeconds ?? 0;
  const top = spec.levels[spec.levels.length - 1];
  return (
    <section className="panel watch-panel" aria-labelledby="watch-title">
      <h3 id="watch-title">Watchtower</h3>
      <p>
        Sees asura raids {reachLine(reach)} before they land.
        {top && top.level > level && top.warningSeconds ? ` Level ${top.level} sees ${reachLine(top.warningSeconds)} out.` : ''}
      </p>
      {warning ? (
        <div className="watch-coming">
          <div className="watch-coming-head">
            <strong>Asuras coming</strong>
            <span className="watch-clock">{countdown(secondsUntil(warning.at, nowMs))}</span>
          </div>
          <p>About {warning.troops} {warning.troops === 1 ? 'troop' : 'troops'}, {warningReason(warning)}.</p>
          {armsLine(warning) && <p>{armsLine(warning)}</p>}
          <p className="hint">Troops still training when the raid lands won&rsquo;t fight. Walls being raised will.</p>
        </div>
      ) : (
        <p className="hint">No raid in sight.</p>
      )}
    </section>
  );
}
