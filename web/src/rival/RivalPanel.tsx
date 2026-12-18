import { formatDuration, secondsUntil } from '../time';
import type { RivalView } from './types';
import { useRival } from './useRival';
import './rival.css';

const DIFFICULTY_NAMES = { EASY: 'Easy', NORMAL: 'Normal', HARD: 'Hard' } as const;

/** One-decimal percent of the meter, from meter points (100 points = 1%). */
function meterPercent(points: number): string {
  return `${(points / 100).toFixed(1).replace(/\.0$/, '')}%`;
}

/**
 * The computer-run asura rival: its camp level, army and pull on the shared churn meter.
 * Stands on its own beside the camp; it doesn't touch the map. `nowMs` is the app's
 * ticking server-time clock, so countdowns move between reads.
 */
export function RivalPanel({ nowMs }: { nowMs: number }) {
  const { rival, failed } = useRival();

  if (!rival) {
    return (
      <section className="panel rival-panel">
        <h2>Asura rival</h2>
        <p className="hint">{failed ? 'The rival could not be reached.' : 'Looking across the ocean…'}</p>
      </section>
    );
  }
  return <RivalDetails rival={rival} nowMs={nowMs} />;
}

function RivalDetails({ rival, nowMs }: { rival: RivalView; nowMs: number }) {
  const { army, rope } = rival;
  const building = rival.buildings.filter((b) => b.upgradeFinishesAt !== null);
  const bothSides = rope.totalPull + rope.playerTotalPull;
  const asuraShare = bothSides > 0 ? (rope.totalPull / bothSides) * 100 : 50;
  const onShift = rope.shiftEndsAt !== null && secondsUntil(rope.shiftEndsAt, nowMs) > 0;

  return (
    <section className="panel rival-panel">
      <div className="panel-head">
        <h2>Asura rival</h2>
        <span className="rival-difficulty">{DIFFICULTY_NAMES[rival.difficulty]}</span>
      </div>
      <p className="level-line">Camp level {rival.campLevel} · {rival.buildings.length} buildings</p>
      {building.length > 0 && (
        <p className="hint">
          Building now:{' '}
          {building
            .map((b) => `${b.name} to level ${b.level + 1} (${formatDuration(secondsUntil(b.upgradeFinishesAt!, nowMs))})`)
            .join(', ')}
        </p>
      )}

      <h3 className="rival-subhead">Army</h3>
      <ul className="rival-army">
        {army.units.map((u) => (
          <li key={u.type}>
            <span>{u.name}s</span>
            <strong>{u.trained}</strong>
            {u.inTraining > 0 && <span className="hint">+{u.inTraining} training</span>}
          </li>
        ))}
      </ul>
      <p className="hint">
        {army.barracksLevel === 0
          ? 'No barracks yet.'
          : `Room for ${army.armySpace} troops, ${army.armyUsed} used.`}
      </p>

      <h3 className="rival-subhead">Pull on the churn meter</h3>
      <div className="rival-tug" aria-label={`Asuras ${Math.round(asuraShare)}% of all pulling`}>
        <div className="rival-tug-asura" style={{ width: `${asuraShare}%` }} />
      </div>
      <div className="rival-tug-legend">
        <span>Asuras {meterPercent(rope.totalPull)}</span>
        <span>You {meterPercent(rope.playerTotalPull)}</span>
      </div>
      <p className="hint">
        {onShift
          ? `${rope.workers} ${rope.workers === 1 ? 'worker is' : 'workers are'} pulling, adding ${meterPercent(rope.pullPerHour)} an hour. Shift ends in ${formatDuration(secondsUntil(rope.shiftEndsAt!, nowMs))}.`
          : 'No asura workers at the rope right now.'}
      </p>

      {rival.recentMoves.length > 0 && (
        <>
          <h3 className="rival-subhead">Latest moves</h3>
          <ol className="rival-moves">
            {rival.recentMoves.slice(0, 5).map((m, i) => (
              <li key={`${m.at}-${i}`}>
                <span>{m.text}</span>
                <span className="hint">{formatDuration(-secondsUntil(m.at, nowMs))} ago</span>
              </li>
            ))}
          </ol>
        </>
      )}
    </section>
  );
}
