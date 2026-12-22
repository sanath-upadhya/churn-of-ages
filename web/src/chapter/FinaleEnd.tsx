import { useState } from 'react';
import type { SummaryView } from './types';
import { DIFFICULTIES, type Difficulty, endSeenKey, endText, seenKeys, summaryRows } from './finaleEnd';
import './chapter.css';
import { useArtUrl } from '../game/artStyleStore';

interface Props {
  summary: SummaryView;
  busy: boolean;
  /** Closes the card; the camp stays as it is. */
  onStay(): void;
  onRetry(): void;
  onNewCampaign(difficulty: Difficulty): void;
}

/** The end of the campaign: the finale won or lost, how it went, and what to do next. */
export function FinaleEnd({ summary, busy, onStay, onRetry, onNewCampaign }: Props) {
  const art = useArtUrl();
  const [picking, setPicking] = useState(false);
  const [difficulty, setDifficulty] = useState<Difficulty>(summary.difficulty ?? 'NORMAL');
  const text = endText(summary);
  const won = summary.outcome === 'WON';
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="finale-end-title">
      <section className="panel chapter-complete chapter-opening finale-end">
        <p className={won ? 'chapter-kicker finale-won' : 'chapter-kicker finale-lost'}>{text.kicker}</p>
        <h2 id="finale-end-title">{picking ? 'Start a new campaign' : text.title}</h2>
        {picking ? (
          <>
            <p>
              A new campaign gives you a fresh camp and starts again at chapter one, against a new asura rival. Your
              camp as it is now is gone for good.
            </p>
            <fieldset className="finale-difficulty">
              <legend>Difficulty</legend>
              {DIFFICULTIES.map((d) => (
                <label key={d.key}>
                  <input
                    type="radio"
                    name="difficulty"
                    value={d.key}
                    checked={difficulty === d.key}
                    onChange={() => setDifficulty(d.key)}
                  />
                  <strong>{d.name}</strong> <span>{d.line}</span>
                </label>
              ))}
            </fieldset>
            <div className="finale-buttons">
              <button type="button" disabled={busy} onClick={() => setPicking(false)}>
                Back
              </button>
              <button type="button" className="primary" disabled={busy} onClick={() => onNewCampaign(difficulty)}>
                Start the new campaign
              </button>
            </div>
          </>
        ) : (
          <>
            <img src={art(text.art)} alt={text.alt} width={720} height={440} />
            {text.lines.map((l) => (
              <p key={l}>{l}</p>
            ))}
            <dl className="finale-summary">
              {summaryRows(summary).map(([label, value]) => (
                <div key={label}>
                  <dt>{label}</dt>
                  <dd>{value}</dd>
                </div>
              ))}
            </dl>
            <div className="finale-buttons">
              {won ? (
                <>
                  <button type="button" disabled={busy} onClick={onStay}>
                    Stay in your camp
                  </button>
                  <button type="button" className="primary" disabled={busy} onClick={() => setPicking(true)}>
                    Start a new campaign
                  </button>
                </>
              ) : (
                <>
                  <button type="button" disabled={busy} onClick={() => setPicking(true)}>
                    Start a new campaign
                  </button>
                  <button type="button" className="primary" disabled={busy} onClick={onRetry}>
                    Try the finale again
                  </button>
                </>
              )}
            </div>
          </>
        )}
      </section>
    </div>
  );
}

/** The bar under the meter once the ending's card is closed, to open it again. */
export function FinaleOverBar({ summary, onOpen }: { summary: SummaryView; onOpen(): void }) {
  const won = summary.outcome === 'WON';
  return (
    <div className={won ? 'finale-countdown yours finale-over' : 'finale-countdown finale-over'} role="status">
      <strong>{won ? 'The churning is done. The amrita is yours.' : 'The asuras hold the amrita.'}</strong>
      <button type="button" onClick={onOpen}>
        {won ? 'See how it went' : 'See how it went or try again'}
      </button>
    </div>
  );
}

function storageKeys(): string[] {
  const keys: string[] = [];
  for (let i = 0; i < window.localStorage.length; i++) {
    const k = window.localStorage.key(i);
    if (k) keys.push(k);
  }
  return keys;
}

/** Whether this browser closed this ending's card already. */
export function finaleEndSeen(summary: SummaryView): boolean {
  try {
    return window.localStorage.getItem(endSeenKey(summary)) === '1';
  } catch {
    return false;
  }
}

export function markFinaleEndSeen(summary: SummaryView): void {
  try {
    window.localStorage.setItem(endSeenKey(summary), '1');
  } catch {
    // Private mode: the card may show again next visit, which is fine.
  }
}

/**
 * Forgets which story cards this browser has shown: all of them for a new campaign, or only the
 * finale's (the amrita rising and the Chandra and Lakshmi cards) when it is tried again.
 */
export function forgetSeenCards(onlyFinale: boolean): void {
  try {
    const only = onlyFinale ? /(beat-|amrita-rising|svarbhanu-)/ : undefined;
    for (const k of seenKeys(storageKeys(), only)) window.localStorage.removeItem(k);
  } catch {
    // Private mode: nothing was kept.
  }
}
