import { secondsUntil } from '../time';
import type { ChapterView } from './types';
import { mohiniText } from './mohini';
import { useArtUrl } from '../game/artStyleStore';

/** Mohini's ruse under the countdown: the button to call her, then the spell while it lasts. */
export function MohiniPanel({
  chapter,
  tapas,
  nowMs,
  busy,
  onCall,
}: {
  chapter: ChapterView;
  tapas: number;
  nowMs: number;
  busy: boolean;
  onCall: () => void;
}) {
  const art = useArtUrl();
  const v = chapter.mohini;
  if (!v || chapter.outcome) return null;
  const spellSeconds = v.spellEndsAt ? secondsUntil(v.spellEndsAt, nowMs) : 0;
  const text = mohiniText(v, tapas, spellSeconds);
  if (!text) return null;
  return (
    <section className={v.spellOn ? 'mohini-panel spell' : 'mohini-panel'} aria-label="Mohini">
      <img src={art('story-mohini.svg')} alt="" className="mohini-art" />
      <div>
        <h3>{text.title}</h3>
        {text.lines.map((l) => (
          <p key={l}>{l}</p>
        ))}
        {text.button && (
          <button type="button" className="primary" disabled={busy || text.blocked !== null} onClick={onCall}>
            {text.button}
          </button>
        )}
        {text.blocked && <p className="hint">{text.blocked}</p>}
      </div>
    </section>
  );
}
