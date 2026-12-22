import { formatDuration, secondsUntil } from '../time';
import type { LossView } from '../raid/types';
import type { ChapterView, DefenseView } from './types';
import { shoreFor } from './shore';
import { cameBackLine, championLine, chapterWord } from './words';
import { activeSide, bothLine, keptLine, locksLine } from './side';
import './chapter.css';

interface Props {
  chapter: ChapterView;
  nowMs: number;
  /** Whether your camp has a finished ritual ground, where offerings are made. */
  hasRitualGround?: boolean;
  /** Shows the raid setup, aimed at the altar or at the rival's camp. */
  onAim(target: 'ALTAR' | 'CAMP'): void;
  onWatchReplay(defense: DefenseView): void;
  onDismissDefense(defense: DefenseView): void;
}

/**
 * Where the chapter's treasure stands, just under the churn meter: risen at the altar, held by
 * one side, or won. Below it, the latest asura raid on your camp you haven't looked at yet.
 */
export function KamadhenuBanner({ chapter, nowMs, hasRitualGround = true, onAim, onWatchReplay, onDismissDefense }: Props) {
  if (chapter.status === 'NOT_RISEN') return null;
  const unseen = chapter.defenses.find((d) => !d.seen) ?? null;
  return (
    <section className="kamadhenu" aria-live="polite">
      <Status chapter={chapter} nowMs={nowMs} onAim={onAim} hasRitualGround={hasRitualGround} />
      {unseen && (
        <DefenseCard defense={unseen} treasure={chapter.treasure} nowMs={nowMs} untimed={!!activeSide(chapter)}
          onWatch={() => onWatchReplay(unseen)} onDismiss={() => onDismissDefense(unseen)} />
      )}
    </section>
  );
}

function Status({ chapter, nowMs, onAim, hasRitualGround }: {
  chapter: ChapterView;
  nowMs: number;
  onAim: Props['onAim'];
  hasRitualGround: boolean;
}) {
  const status = <TreasureStatus chapter={chapter} nowMs={nowMs} onAim={onAim} hasRitualGround={hasRitualGround} />;
  const kept = chapter.side && !chapter.side.active && chapter.status !== 'WON' ? keptLine(chapter.side) : null;
  if (!kept) return status;
  return (
    <>
      {status}
      <p className="kamadhenu-side">{kept}</p>
    </>
  );
}

function TreasureStatus({ chapter, nowMs, onAim, hasRitualGround }: {
  chapter: ChapterView;
  nowMs: number;
  onAim: Props['onAim'];
  hasRitualGround: boolean;
}) {
  const name = chapter.treasure;
  const side = activeSide(chapter);
  const left = (iso: string | null) => (iso ? formatDuration(secondsUntil(iso, nowMs)) : '');
  switch (chapter.status) {
    case 'AT_ALTAR':
      return (
        <div className="kamadhenu-status">
          <div>
            <h2>{name} has risen at {shoreFor(chapter.treasureKey).place}</h2>
            <p>
              {shoreFor(chapter.treasureKey).goal}{' '}
              {chapter.playerWindow
                ? `You pulled more on the rope, so the first raid window is yours. ${left(chapter.windowEndsAt)} left.`
                : 'The asuras pulled more on the rope, so the first raid window is theirs.'}
              {chapter.guards.length > 0 && ` Guarded by ${guardLine(chapter.guards)}.`}
              {side && ` ${locksLine(side)}`}
            </p>
          </div>
          {chapter.altarOpen && (
            <button type="button" onClick={() => onAim('ALTAR')}>
              {shoreFor(chapter.treasureKey).raid}
            </button>
          )}
        </div>
      );
    case 'HELD_BY_RIVAL':
      return (
        <div className="kamadhenu-status rival">
          <div>
            <h2>The asuras hold {name}</h2>
            <p>
              {side
                ? `Win a raid on their camp to take it before the ${side.locksWith} rises at ${side.locksAtPercent}%. ${locksLine(side)}`
                : chapter.rivalKeepsAt
                  ? `Win a raid on their camp to take it, or they keep it in ${left(chapter.rivalKeepsAt)}. You kept the ${chapter.side?.treasure ?? 'other treasure'}, so chapter ${chapterWord(chapter.chapter)} ends then either way.`
                  : `Win a raid on their camp to take it. Hold it for ${chapter.holdMinutes} minutes to finish chapter ${chapterWord(chapter.chapter)}.`}
            </p>
          </div>
          <button type="button" onClick={() => onAim('CAMP')}>
            Raid their camp
          </button>
        </div>
      );
    case 'HELD_BY_YOU':
      return (
        <div className="kamadhenu-status yours">
          <div>
            <h2>You hold {name}</h2>
            <p>
              {side
                ? `Keep it until the ${side.locksWith} rises at ${side.locksAtPercent}%, and it is yours for good`
                : <><strong>{left(chapter.holdEndsAt)}</strong> left to hold</>}
              {chapter.grainBonusPercent > 0 && ` · grain +${chapter.grainBonusPercent}% while you hold it`}
              {chapter.raidSpeedPercent > 0 && ` · your raiders move ${chapter.raidSpeedPercent}% faster while you hold it`}
              {(chapter.wallBonusPercent ?? 0) > 0 && ` · your walls have ${chapter.wallBonusPercent}% more hit points while you hold him`}
              {(chapter.buildTimeCutPercent ?? 0) > 0 && ` · your builds and forge jobs take ${chapter.buildTimeCutPercent}% less time while you hold it`}.
              {chapter.nextRivalRaidAt && secondsUntil(chapter.nextRivalRaidAt, nowMs) > 0
                ? ` The asuras may raid in ${left(chapter.nextRivalRaidAt)}.`
                : ' The asuras may raid at any moment.'}
            </p>
          </div>
        </div>
      );
    case 'EVENT': {
      const p = chapter.poison;
      const offered = p ? p.yourOffered + p.rivalOffered : 0;
      const yourShare = offered > 0 && p ? Math.round((100 * p.yourOffered) / offered) : null;
      return (
        <div className="kamadhenu-status poison">
          <div>
            <h2>{name} is spreading</h2>
            <p>
              {p
                ? `It covers ${p.yourTiles} tiles of your camp and ${p.rivalTiles} of theirs. Fields and timber yards on it make half. `
                : ''}
              {p?.nextSpreadAt && secondsUntil(p.nextSpreadAt, nowMs) > 0
                ? `It spreads again in ${left(p.nextSpreadAt)}.`
                : 'It spreads again at any moment.'}{' '}
              {hasRitualGround
                ? 'Select your ritual ground to make offerings and contain it.'
                : 'Build a ritual ground, from Sabha level 2, to make offerings and contain it.'}
            </p>
            {p && (
              <div className="containment">
                <span className="containment-label">Containment</span>
                <span className="containment-bar" role="progressbar" aria-valuemin={0} aria-valuemax={100}
                  aria-valuenow={p.percent} aria-label="Containment">
                  <span className="containment-fill" style={{ width: `${p.percent}%` }} />
                  <span className="containment-text">{p.percent}% contained</span>
                </span>
                <span className="containment-share">
                  {yourShare === null
                    ? `The side that gives more earns Neelakantha\u2019s blessing: rope workers pull ${p.blessingPercent}% harder.`
                    : `Your share ${yourShare}%, asuras ${100 - yourShare}%. The bigger share earns Neelakantha\u2019s blessing.`}
                </span>
              </div>
            )}
          </div>
        </div>
      );
    }
    case 'WON':
      if (chapter.event) {
        const done = chapter.completed.find((c) => c.chapter === chapter.chapter);
        return (
          <div className="kamadhenu-status yours">
            <div>
              <h2>The poison is contained</h2>
              <p>
                Chapter {chapterWord(chapter.chapter)} is complete.
                {done && done.pullBonusPercent > 0 && (done.yours
                  ? ` Neelakantha\u2019s blessing is yours: your rope workers pull ${done.pullBonusPercent}% harder.`
                  : ' The asuras gave more, so the blessing is theirs.')}
              </p>
            </div>
          </div>
        );
      }
      if (chapter.side) {
        const done = chapter.completed.find((c) => c.chapter === chapter.chapter);
        return (
          <div className="kamadhenu-status yours">
            <div>
              <h2>Chapter {chapterWord(chapter.chapter)} is complete</h2>
              <p>{done ? bothLine(done) : ''}</p>
            </div>
          </div>
        );
      }
      return (
        <div className="kamadhenu-status yours">
          <div>
            <h2>{name} is yours</h2>
            <p>
              Chapter {chapterWord(chapter.chapter)} is complete.
              {chapter.grainBonusPercent > 0 && ` Grain +${chapter.grainBonusPercent}% for good.`}
              {chapter.raidSpeedPercent > 0 && ` Your raiders move ${chapter.raidSpeedPercent}% faster for good.`}
              {(chapter.wallBonusPercent ?? 0) > 0 && ` Your walls have ${chapter.wallBonusPercent}% more hit points for good.`}
              {(chapter.buildTimeCutPercent ?? 0) > 0 && ` Your builds, upgrades, wall raises and forge jobs take ${chapter.buildTimeCutPercent}% less time for good.`}
            </p>
          </div>
        </div>
      );
    default:
      return null;
  }
}

function DefenseCard({ defense, treasure, nowMs, untimed, onWatch, onDismiss }: {
  defense: DefenseView;
  treasure: string;
  nowMs: number;
  /** Whether the treasure has no hold timer: a side treasure such as the Kaustubha gem. */
  untimed: boolean;
  onWatch(): void;
  onDismiss(): void;
}) {
  const ago = formatDuration(-secondsUntil(defense.at, nowMs));
  const title = defense.held
    ? 'Asura raid held off'
    : defense.tookTreasure
      ? `The asuras took ${treasure}`
      : 'The asuras raided your camp';
  const theirs = lossLine(defense.theirLosses);
  const yours = lossLine(defense.yourLosses);
  return (
    <div className={`kamadhenu-defense${defense.held ? ' held' : ' lost'}`}>
      <div>
        <h3>{title}</h3>
        <p>
          {theirs ? `${theirs} fell at your camp. ` : ''}
          You lost {yours || 'nobody'}
          {defense.lootGrain + defense.lootTimber + defense.lootTapas + (defense.lootOre ?? 0) > 0 && `, ${lootLine(defense)}`}.
          {(defense.wallsBroken ?? 0) > 0 && ` ${wallsLine(defense.wallsBroken ?? 0)}`}
          {cameBackLine(defense.yourReturned)}
          {defense.tookTreasure && (untimed
            ? ' Win a raid on their camp to take it back.'
            : ' Win a raid on their camp to take her back; the hold timer starts over.')}
          {championLine(defense)}
          <span className="hint"> {ago} ago</span>
        </p>
      </div>
      <div className="kamadhenu-defense-actions">
        <button type="button" onClick={onWatch}>
          Watch replay
        </button>
        <button type="button" className="link" onClick={onDismiss}>
          Dismiss
        </button>
      </div>
    </div>
  );
}

/** The sentence about walls the raid broke, which stay broken until laid again. */
export function wallsLine(n: number): string {
  return `They broke ${n} ${n === 1 ? 'wall' : 'walls'}; lay ${n === 1 ? 'it' : 'them'} again to close the ${n === 1 ? 'gap' : 'gaps'}.`;
}

export function lootLine(d: Pick<DefenseView, 'lootGrain' | 'lootTimber' | 'lootTapas' | 'lootOre'>): string {
  const parts = [`${d.lootGrain} grain`, `${d.lootTimber} timber`];
  if (d.lootTapas > 0) parts.push(`${d.lootTapas} tapas`);
  if ((d.lootOre ?? 0) > 0) parts.push(`${d.lootOre} ore`);
  return `${parts.slice(0, -1).join(', ')} and ${parts[parts.length - 1]}`;
}

function guardLine(guards: ChapterView['guards']): string {
  return guards.map((g) => `${g.count} ${g.count === 1 ? g.name : `${g.name}s`}`).join(' and ');
}

function lossLine(list: LossView[]): string {
  return list
    .filter((l) => l.count > 0)
    .map((l) => `${l.count} ${l.count === 1 ? l.name : `${l.name}s`}`)
    .join(', ');
}
