import type { LevelView } from '../types';
import { formatDuration } from '../time';
import { quickerSeconds } from '../rules';

/** A level's cost and build time; with {@code cutPercent}, the full time struck out beside the shorter one. */
export function Cost({ level, cutPercent }: { level: LevelView; cutPercent?: number }) {
  const quick = quickerSeconds(level.buildSeconds, cutPercent);
  return (
    <span className="cost">
      {level.grain > 0 && <span className="cost-grain">{level.grain} grain</span>}
      {level.timber > 0 && <span className="cost-timber">{level.timber} timber</span>}
      {(level.ore ?? 0) > 0 && <span className="cost-ore">{level.ore} ore</span>}
      {level.grain === 0 && level.timber === 0 && (level.ore ?? 0) === 0 && <span>Free</span>}
      <span className="cost-time">
        {quick < level.buildSeconds && <><s>{formatDuration(level.buildSeconds)}</s>{' '}</>}
        {formatDuration(quick)}
      </span>
    </span>
  );
}
