import { useEffect, useMemo, useRef, useState } from 'react';
import { RaidMap } from '../raid/RaidMap';
import { clock } from '../raid/dropZone';
import type { LossView, RaidView } from '../raid/types';
import { chapterApi } from './chapterApi';
import type { DefenseView } from './types';
import '../raid/raid.css';

/** Battle ticks to step per frame, and how often: 10 ticks (1s of battle) every 200ms plays at 5x. */
const STEP_TICKS = 10;
const FRAME_MS = 200;

interface Props {
  defense: DefenseView;
  treasure: string;
  onBackToCamp(): void;
}

/**
 * Plays back an asura raid on your camp. The server replays the battle from its record to each
 * tick asked for, so this only asks for the next frame and draws it on the raid map.
 */
export function ReplayScreen({ defense, treasure, onBackToCamp }: Props) {
  const [frame, setFrame] = useState<RaidView | null>(null);
  const [playing, setPlaying] = useState(true);
  const [failed, setFailed] = useState(false);
  const [finished, setFinished] = useState(false);
  const tickRef = useRef(0);
  const inFlight = useRef(false);


  useEffect(() => {
    if (!playing) return;
    const id = window.setInterval(async () => {
      if (inFlight.current) return;
      inFlight.current = true;
      try {
        const next = await chapterApi.replay(defense.id, tickRef.current);
        setFrame(next);
        // The server caps the tick at the battle's end, so a frame short of the one asked for is the last.
        if (next.tick < tickRef.current || next.tick >= next.durationTicks) {
          setPlaying(false);
          setFinished(true);
        } else {
          tickRef.current = next.tick + STEP_TICKS;
        }
      } catch {
        setFailed(true);
        setPlaying(false);
      } finally {
        inFlight.current = false;
      }
    }, FRAME_MS);
    return () => window.clearInterval(id);
  }, [playing, defense.id]);

  const view = useMemo(() => (frame ? { raid: frame, tool: null } : null), [frame]);
  const over = finished && !failed;

  return (
    <div className="raid">
      <div className="raid-bar">
        <div className="raid-title">
          <h2>Replay: asura raid on your camp</h2>
          <span className="hint">{failed ? 'The replay could not be loaded.' : over ? 'The raid is over.' : 'Played back at 5x speed.'}</span>
        </div>
        {frame && (
          <dl className="raid-score">
            <div>
              <dt>Battle time</dt>
              <dd>{clock(Math.floor((frame.tick * frame.tickMillis) / 1000))}</dd>
            </div>
            <div>
              <dt>Destroyed</dt>
              <dd>{frame.destructionPercent}%</dd>
            </div>
          </dl>
        )}
      </div>
      <div className="raid-field">
        {view ? (
          <RaidMap view={view} onGroundClick={() => undefined} onCancel={() => undefined} />
        ) : (
          <p className="loading">{failed ? 'The replay could not be loaded.' : 'Loading the replay…'}</p>
        )}
        {over && (
          <div className="raid-result-shade">
            <section className="panel raid-result" aria-live="polite">
              <h2 className={defense.held ? 'raid-win' : 'raid-loss'}>{defense.held ? 'Your camp held' : 'Your camp fell'}</h2>
              {defense.tookTreasure && <p className="hint">The asuras carried {treasure} back to their camp.</p>}
              <dl className="stats">
                <dt>Destroyed</dt>
                <dd>{defense.destructionPercent}%</dd>
                <dt>They took</dt>
                <dd>
                  <span className="cost-grain">{defense.lootGrain} grain</span>,{' '}
                  <span className="cost-timber">{defense.lootTimber} timber</span>
                </dd>
                <dt>You lost</dt>
                <dd>{losses(defense.yourLosses)}</dd>
                <dt>Asuras lost</dt>
                <dd>{losses(defense.theirLosses)}</dd>
              </dl>
              <div className="replay-actions">
                <button type="button" className="link" onClick={() => {
                    tickRef.current = 0;
                    setFinished(false);
                    setPlaying(true);
                  }}>
                  Watch again
                </button>
                <button type="button" onClick={onBackToCamp}>
                  Back to camp
                </button>
              </div>
            </section>
          </div>
        )}
      </div>
      <div className="raid-tray">
        <div className="raid-end">
          <button type="button" className="link" disabled={over || failed} onClick={() => setPlaying((p) => !p)}>
            {playing ? 'Pause' : 'Play'}
          </button>
          <button type="button" className="raid-end-button" onClick={onBackToCamp}>
            Back to camp
          </button>
        </div>
      </div>
    </div>
  );
}

function losses(list: LossView[]): string {
  const parts = list.filter((l) => l.count > 0).map((l) => `${l.count} ${l.count === 1 ? l.name : `${l.name}s`}`);
  return parts.length > 0 ? parts.join(', ') : 'Nobody';
}
