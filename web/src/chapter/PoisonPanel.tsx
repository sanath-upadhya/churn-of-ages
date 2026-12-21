import type { CampView } from '../types';
import { canAfford } from '../rules';
import { formatDuration, secondsUntil } from '../time';
import { poisonNews } from './news';
import type { CostView, DefenseView, PoisonView } from './types';

interface Props {
  poison: PoisonView;
  camp: CampView;
  nowMs: number;
  busy: boolean;
  /** Whether a click on the map picks a tile to cleanse. */
  picking: boolean;
  /** The rival's raids on your camp, newest first, for the list of what happened. */
  defenses?: DefenseView[];
  onOffer(count: number): void;
  onPick(picking: boolean): void;
}

function CostLine({ cost, per }: { cost: CostView; per: string }) {
  return (
    <span className="cost">
      {cost.grain > 0 && <span className="cost-grain">{cost.grain} grain</span>}
      {cost.timber > 0 && <span className="cost-timber">{cost.timber} timber</span>}
      {cost.tapas > 0 && <span className="cost-tapas">{cost.tapas} tapas</span>}
      <span className="cost-time">{per}</span>
    </span>
  );
}

function times(cost: CostView, n: number): CostView {
  return { grain: cost.grain * n, timber: cost.timber * n, tapas: cost.tapas * n };
}

/**
 * The ritual ground's part in chapter three: offerings that contain the poison, and cleansing a
 * tile of your camp until the poison spreads back to it.
 */
export function PoisonPanel({ poison, camp, nowMs, busy, picking, defenses = [], onOffer, onPick }: Props) {
  const news = poisonNews(poison.events ?? [], defenses, poison.roseAt);
  const most = poison.maxOffering;
  const left = Math.max(0, poison.goal - poison.yourOffered - poison.rivalOffered);
  const many = Math.min(most, left);
  const canOne = left > 0 && canAfford(camp, poison.offering, nowMs);
  const canMany = many > 1 && canAfford(camp, times(poison.offering, many), nowMs);
  const canCleanse = poison.yourTiles > 0 && canAfford(camp, poison.cleansing, nowMs);

  return (
    <section className="panel poison-panel">
      <h2>The poison</h2>
      <div className="poison-card">
        <h3>Make an offering</h3>
        <p className="hint">Adds 1 point to containment, and to your share of it.</p>
        <CostLine cost={poison.offering} per="each" />
        <div className="poison-actions">
          <button type="button" disabled={busy || !canOne} onClick={() => onOffer(1)}>Offer 1</button>
          {many > 1 && (
            <button type="button" className="secondary" disabled={busy || !canMany} onClick={() => onOffer(many)}>
              Offer {many}
            </button>
          )}
        </div>
        {left > 0 && !canOne && <p className="hint">Not enough grain and tapas for an offering yet.</p>}
      </div>
      <div className="poison-card">
        <h3>Cleanse a tile</h3>
        <p className="hint">Clears one tile of your camp until the poison spreads back.</p>
        <CostLine cost={poison.cleansing} per="a tile" />
        <div className="poison-actions">
          {picking ? (
            <button type="button" className="secondary" onClick={() => onPick(false)}>Stop picking</button>
          ) : (
            <button type="button" className="secondary" disabled={busy || !canCleanse} onClick={() => onPick(true)}>
              Pick a tile
            </button>
          )}
        </div>
        {picking && <p className="hint">Click a poisoned tile on the map. Esc stops picking.</p>}
      </div>
      <dl className="stats">
        <dt>Containment</dt><dd>{poison.yourOffered + poison.rivalOffered} of {poison.goal}</dd>
        <dt>Your offerings</dt><dd>{poison.yourOffered}</dd>
        <dt>Asura offerings</dt><dd>{poison.rivalOffered}</dd>
        <dt>Your poisoned tiles</dt><dd>{poison.yourTiles} of {camp.mapWidth * camp.mapHeight}</dd>
      </dl>
      {news.length > 0 && (
        <>
          <h3>Lately</h3>
          <ul className="poison-news">
            {news.map((n, i) => (
              <li key={`${n.at}-${i}`}>
                <span className="hint">{formatDuration(Math.max(0, -secondsUntil(n.at, nowMs)))} ago</span> {n.text}
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  );
}
