import { useState, type ReactNode } from 'react';
import { formatDuration, secondsUntil } from '../time';
import { trainedBy } from '../training';
import type { CampView, UnitSpecView, UnitType } from '../types';
import type { RaidTarget } from '../raid/types';
import type { RivalView } from './types';
import { useRival } from './useRival';
import { shoreFor } from '../chapter/shore';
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
interface Props {
  nowMs: number;
  camp: CampView;
  units: UnitSpecView[];
  busy: boolean;
  /** Whether the shore altar is open for you to raid now. */
  altarOpen: boolean;
  /** The chapter's treasure, which says whether it waits on the altar or the dais. */
  treasureKey: string | null;
  /** Where the next raid goes: the rival's camp, or the shore altar while it's open. */
  target: RaidTarget;
  onTarget(target: RaidTarget): void;
  onStartRaid(units: Partial<Record<UnitType, number>>, target: RaidTarget): void;
}

export function RivalPanel({ nowMs, ...raid }: Props) {
  const { rival, failed } = useRival();

  if (!rival) {
    return (
      <section className="panel rival-panel">
        <h2>Asura rival</h2>
        <p className="hint">{failed ? 'The rival could not be reached.' : 'Looking across the ocean…'}</p>
      </section>
    );
  }
  return (
    <RivalDetails rival={rival} nowMs={nowMs}>
      <RaidSetup nowMs={nowMs} {...raid} />
    </RivalDetails>
  );
}

function RivalDetails({ rival, nowMs, children }: { rival: RivalView; nowMs: number; children: ReactNode }) {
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
      {children}
    </section>
  );
}

/** Pick how many of each trained troop to take, then start a live raid on the rival's camp. */
function RaidSetup({ nowMs, camp, units, busy, altarOpen, treasureKey, target, onTarget, onStartRaid }: Props) {
  const aim: RaidTarget = altarOpen ? target : 'CAMP';
  const shore = shoreFor(treasureKey);
  const trained = trainedBy(camp, nowMs);
  const [picked, setPicked] = useState<Partial<Record<UnitType, number>>>({});
  const available = units.filter((u) => (trained[u.type] ?? 0) > 0);
  const chosen = Object.fromEntries(
    units.map((u) => [u.type, Math.min(picked[u.type] ?? trained[u.type] ?? 0, trained[u.type] ?? 0)] as const).filter(([, n]) => n > 0),
  ) as Partial<Record<UnitType, number>>;
  const total = Object.values(chosen).reduce((a, b) => a + (b ?? 0), 0);

  return (
    <div className="raid-setup" id="raid-setup">
      <h3 className="rival-subhead">{aim === 'ALTAR' ? `Raid ${shore.place}` : 'Raid their camp'}</h3>
      {altarOpen && (
        <div className="raid-target" role="group" aria-label="Where to raid">
          <button type="button" aria-pressed={aim === 'ALTAR'} onClick={() => onTarget('ALTAR')}>
            {shore.short}
          </button>
          <button type="button" aria-pressed={aim === 'CAMP'} onClick={() => onTarget('CAMP')}>
            Their camp
          </button>
        </div>
      )}
      {available.length === 0 ? (
        <p className="hint">Train troops in the barracks to raid the asura camp.</p>
      ) : (
        <>
          <ul>
            {available.map((u) => {
              const max = trained[u.type] ?? 0;
              return (
                <li key={u.type}>
                  <label htmlFor={`raid-${u.type}`}>{u.name}s</label>
                  <span className="count-field">
                    <input
                      id={`raid-${u.type}`}
                      type="number"
                      min={0}
                      max={max}
                      value={chosen[u.type] ?? 0}
                      onChange={(e) => {
                        const n = Math.max(0, Math.min(max, Math.floor(Number(e.target.value) || 0)));
                        setPicked((old) => ({ ...old, [u.type]: n }));
                      }}
                    />
                    <span className="hint">of {max}</span>
                  </span>
                </li>
              );
            })}
          </ul>
          <p className="hint">
            {aim === 'ALTAR'
              ? `${shore.goal} Troops who fall leave your army.`
              : 'Troops who fall in the raid leave your army. The rest come home.'}
          </p>
          <button type="button" disabled={busy || total === 0} onClick={() => onStartRaid(chosen, aim)}>
            {aim === 'ALTAR' ? shore.raid : 'Start raid'}
          </button>
        </>
      )}
    </div>
  );
}
