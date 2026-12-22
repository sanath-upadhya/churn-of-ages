import type { SvarbhanuView } from './types';
import { cardFor } from './svarbhanu';
import './chapter.css';
import { useArtUrl } from '../game/artStyleStore';

function seenKey(v: SvarbhanuView): string {
  return `churn-of-ages.svarbhanu-${v.at ?? 'none'}-seen`;
}

export function svarbhanuSeen(v: SvarbhanuView): boolean {
  try {
    return window.localStorage.getItem(seenKey(v)) === '1';
  } catch {
    return false;
  }
}

export function markSvarbhanuSeen(v: SvarbhanuView): void {
  try {
    window.localStorage.setItem(seenKey(v), '1');
  } catch {
    // Private mode: the card may show again next visit, which is fine.
  }
}

/** Shown once after Svarbhanu comes in the finale: caught under the chakra, or gone with the amrita. */
export function SvarbhanuCard({ view, onClose }: { view: SvarbhanuView; onClose(): void }) {
  const art = useArtUrl();
  const card = cardFor(view);
  if (!card) return null;
  const caught = view.status === 'CAUGHT';
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="svarbhanu-title">
      <section className="panel chapter-opening">
        <p className="chapter-kicker">{card.kicker}</p>
        <h2 id="svarbhanu-title">{card.title}</h2>
        {caught ? (
          <img src={art('story-svarbhanu.svg')} width={720} height={440}
            alt="Under a night sky the Sun and the Moon point out an unmasked asura among the devas, as a spinning golden discus comes down over him and the Sun darkens at one edge." />
        ) : (
          <img className="svarbhanu-sprite" src={art('svarbhanu-disguised.svg')} width={180} height={140}
            alt="An asura in a deva guardian's dress holds out a cup; his shadow on the ground has horns." />
        )}
        {card.lines.map((line) => (
          <p key={line}>{line}</p>
        ))}
        <button type="button" onClick={onClose}>
          Back to camp
        </button>
      </section>
    </div>
  );
}
