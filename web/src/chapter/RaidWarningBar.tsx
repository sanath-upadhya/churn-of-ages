import { secondsUntil } from '../time';
import type { RaidWarningView } from './types';
import { warningLine } from './watch';
import { useArtUrl } from '../game/artStyleStore';

/** The red bar under the churn meter while your watchtower sees an asura raid coming. */
export function RaidWarningBar({ warning, nowMs }: { warning: RaidWarningView; nowMs: number }) {
  const art = useArtUrl();
  const left = secondsUntil(warning.at, nowMs);
  return (
    <div className="raid-warning" role="alert">
      <img className="raid-warning-bell" src={art('raid-warning.svg')} alt="" width={28} height={28} />
      <span>{warningLine(warning, left)}</span>
    </div>
  );
}
