import { useEffect, useMemo, useRef, useState } from 'react';
import { RaidMap } from '../raid/RaidMap';
import { clock } from '../raid/dropZone';
import type { LossView, RaidView } from '../raid/types';
import { chapterApi } from './chapterApi';
import type { DefenseView } from './types';
import '../raid/raid.css';

/** How often to show the next frame. The server sends one per second of battle, so this plays at 5x. */
const FRAME_MS = 200;

interface Props {
  defense: DefenseView;
  treasure: string;
  onBackToCamp(): void;
}

/**
 * Plays back an asura raid on your camp. The server replays the battle from its record once and
 * sends every frame in one answer; this plays them on the raid map.
 */
export function ReplayScreen({ defense, treasure, onBackToCamp }: Props) {
  const [frames, setFrames] = useState<RaidView[] | null>(null);
  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(true);
  const [failed, setFailed] = useState(false);
  const indexRef = useRef(0);
  indexRef.current = index;

  useEffect(() => {
    let current = true;
    setFrames(null);
    setIndex(0);
    chapterApi
      .replayFrames(defense.id)
      .then((r) => {
        if (current) setFrames(r.frames);
      })
      .catch(() => {
        if (current) {
          setFailed(true);
          setPlaying(false);
        }
      });
    return () => {
      current = false;
    };
  }, [defense.id]);

  const finished = frames !== null && index >= frames.length - 1;
  useEffect(() => {
    if (!playing || !frames || finished) return;
    const id = window.setInterval(() => {
      const next = Math.min(indexRef.current + 1, frames.length - 1);
      setIndex(next);
      if (next >= frames.length - 1) setPlaying(false);
    }, FRAME_MS);
    return () => window.clearInterval(id);
  }, [playing, frames, finished]);

  const frame = frames?.[index] ?? null;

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
                  {defense.lootTapas > 0 && (<>, <span className="cost-tapas">{defense.lootTapas} tapas</span></>)}
                  {(defense.lootOre ?? 0) > 0 && (<>, <span className="cost-ore">{defense.lootOre} ore</span></>)}
                </dd>
                {(defense.wallsBroken ?? 0) > 0 && (
                  <>
                    <dt>Walls broken</dt>
                    <dd>{defense.wallsBroken}</dd>
                  </>
                )}
                <dt>You lost</dt>
                <dd>{losses(defense.yourLosses)}</dd>
                {(defense.yourReturned?.length ?? 0) > 0 && (
                  <>
                    <dt>Came back</dt>
                    <dd>{losses(defense.yourReturned ?? [])}, under the Parijata tree</dd>
                  </>
                )}
                <dt>Asuras lost</dt>
                <dd>{losses(defense.theirLosses)}</dd>
              </dl>
              <div className="replay-actions">
                <button type="button" className="link" onClick={() => {
                    setIndex(0);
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
