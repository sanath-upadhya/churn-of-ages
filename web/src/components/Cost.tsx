import type { LevelView } from '../types';
import { formatDuration } from '../time';

export function Cost({ level }: { level: LevelView }) {
  return (
    <span className="cost">
      {level.grain > 0 && <span className="cost-grain">{level.grain} grain</span>}
      {level.timber > 0 && <span className="cost-timber">{level.timber} timber</span>}
      {(level.ore ?? 0) > 0 && <span className="cost-ore">{level.ore} ore</span>}
      {level.grain === 0 && level.timber === 0 && (level.ore ?? 0) === 0 && <span>Free</span>}
      <span className="cost-time">{formatDuration(level.buildSeconds)}</span>
    </span>
  );
}
