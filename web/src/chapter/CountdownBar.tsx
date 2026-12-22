import { secondsUntil } from '../time';
import type { ChapterView } from './types';
import { holderLine, nextLine, ringShare, timeLine } from './countdown';
import { needLine } from './svarbhanu';
import { useArtUrl } from '../game/artStyleStore';

/** The gold bar under the churn meter while the finale's countdown runs. */
export function CountdownBar({ chapter, nowMs }: { chapter: ChapterView; nowMs: number }) {
  const art = useArtUrl();
  if (!chapter.countdownEndsAt || chapter.outcome) return null;
  const state = {
    status: chapter.status,
    secondsLeft: secondsUntil(chapter.countdownEndsAt, nowMs),
    raidSeconds: chapter.status === 'HELD_BY_YOU' && chapter.nextRivalRaidAt ? secondsUntil(chapter.nextRivalRaidAt, nowMs) : null,
  };
  const yours = chapter.status === 'HELD_BY_YOU';
  const deg = Math.round(ringShare(state.secondsLeft) * 360);
  return (
    <div className={yours ? 'finale-countdown yours' : 'finale-countdown'} role="status">
      <span className="finale-ring" style={{ background: `conic-gradient(var(--gold, #e6b53c) ${deg}deg, transparent 0)` }}>
        <img src={art('amrita-pot.svg')} alt="" width={20} height={20} />
      </span>
      <strong>{timeLine(state)}</strong>
      <span className="finale-holder">{holderLine(state)}</span>
      <span className="finale-next">{nextLine(state)}</span>
      {chapter.svarbhanu && needLine(chapter.svarbhanu) && (
        <span className="finale-svarbhanu">{needLine(chapter.svarbhanu)}</span>
      )}
    </div>
  );
}
