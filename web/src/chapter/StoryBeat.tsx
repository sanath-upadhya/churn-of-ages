import type { Beat } from './beat';
import './chapter.css';
import { useArtUrl } from '../game/artStyleStore';

interface Props {
  beat: Beat;
  onClose(): void;
}

/** A small story card for a meter beat. */
export function StoryBeat({ beat, onClose }: Props) {
  const art = useArtUrl();
  return (
    <div className="chapter-shade" role="dialog" aria-modal="true" aria-labelledby="story-beat-title">
      <section className="panel chapter-opening story-beat">
        <p className="chapter-kicker">The finale, {Math.round(beat.at / 100)}%</p>
        <h2 id="story-beat-title">{beat.title}</h2>
        <img src={art(beat.art)} alt={beat.alt} width={340} height={210} />
        <p>{beat.line}</p>
        <button type="button" onClick={onClose}>
          Back to camp
        </button>
      </section>
    </div>
  );
}
