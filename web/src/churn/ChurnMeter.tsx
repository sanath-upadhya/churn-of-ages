import type { ChurnView } from './types';
import { latestRisen, nextTreasure, percent, projectedProgress, pullPerHourNow, pullShare } from './project';

interface Props {
  churn: ChurnView;
  nowMs: number;
}

/** How close to the chapter's treasure, in meter points, the rival starts to sprint (RivalPacing.forChapter). */
const SPRINT_WINDOW = 500;

/** The shared churn meter, across the top of the camp. */
export function ChurnMeter({ churn, nowMs }: Props) {
  const progress = projectedProgress(churn, nowMs);
  const full = churn.meterFull;
  const next = nextTreasure(churn);
  const perHour = pullPerHourNow(churn, nowMs);
  const stopped = progress >= churn.limit;
  const deva = churn.sides.DEVA;
  const asura = churn.sides.ASURA;
  const pulling = (s: typeof deva) => s.shiftEndsAt !== null && Date.parse(s.shiftEndsAt) > nowMs;
  // Who is ahead for the first raid window on this chapter's treasure, once it has a rival to beat.
  const contested = next && next.points <= churn.limit ? next : undefined;
  const since = latestRisen(churn);
  const share = contested ? pullShare(churn) : null;
  // Near the treasure the rival pulls harder than you to win the first raid window.
  const sprinting = !!contested && churn.limit - progress <= SPRINT_WINDOW && asura.pullPerHour > deva.pullPerHour;

  return (
    <section className="churn-meter" aria-label="Churn meter">
      <div className="churn-head">
        <h2>Churn meter</h2>
        <span className="churn-value">{percent(progress, full)}</span>
        <span className="churn-status">
          {stopped
            ? 'The meter has stopped for this chapter.'
            : next
              ? `${next.name} rises at ${percent(next.points, full)}.`
              : ''}
          {!stopped && perHour > 0 && ` Moving ${percent(perHour, full)} an hour.`}
        </span>
        <span className="churn-sides">
          <span className={`side deva${pulling(deva) ? ' pulling' : ''}`}>
            Devas {pulling(deva) ? `+${Math.round(deva.pullPerHour)} an hour` : 'resting'}
          </span>
          <span className={`side asura${pulling(asura) ? ' pulling' : ''}`}>
            Asuras {pulling(asura) ? `${sprinting ? 'pulling hard, ' : ''}+${Math.round(asura.pullPerHour)} an hour` : 'not pulling yet'}
          </span>
        </span>
      </div>
      <div
        className="churn-track"
        role="meter"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Number(((progress / full) * 100).toFixed(1))}
      >
        <div className="churn-later" style={{ left: `${(churn.limit / full) * 100}%` }} title="Later chapters" />
        <div className="churn-fill" style={{ width: `${(progress / full) * 100}%` }} />
        {churn.treasures.map((t) => (
          <div
            key={t.key}
            className={`churn-mark${t.roseAt ? ' risen' : ''}${t.points > churn.limit ? ' later' : ''}${t.event ? ' event' : ''}`}
            style={{ left: `${(t.points / full) * 100}%` }}
            title={`${t.name} at ${percent(t.points, full)}`}
          >
            <span>{t.name}</span>
          </div>
        ))}
      </div>
      {contested && (
        <div className="churn-share">
          <span className="churn-share-label">Pull since {since ? since.name : 'the start'}</span>
          {share ? (
            <>
              <div className="churn-share-bar" role="img" aria-label={`Devas ${share.deva}%, asuras ${share.asura}%`}>
                <span className="deva" style={{ width: `${share.deva}%` }}>Devas {share.deva}%</span>
                <span className="asura" style={{ width: `${share.asura}%` }}>Asuras {share.asura}%</span>
              </div>
              <span className="churn-share-note">
                {share.devaLead
                  ? `You lead: the first raid window on ${contested.name} would be yours.`
                  : `The asuras lead: they would get the first raid window on ${contested.name}.`}
              </span>
            </>
          ) : (
            <span className="churn-share-note">
              The side that pulls more before {contested.name} rises gets the first raid window.
            </span>
          )}
        </div>
      )}
    </section>
  );
}
