import { useCallback, useEffect, useMemo, useState } from 'react';
import { RaidMap } from './RaidMap';
import { clock, dropCount, inDropZone, secondsLeft } from './dropZone';
import { isSealMap, isSnareMap, snaresCut } from '../chapter/shore';
import { astraCard } from './astra';
import type { LossView, RaidInputBody, RaidTool, RaidView } from './types';
import { forgeNote } from '../game/forge';
import './raid.css';

interface Props {
  raid: RaidView;
  busy: boolean;
  serverNow(): number;
  send(body: RaidInputBody): Promise<boolean>;
  onBackToCamp(): void;
  onMessage(message: string): void;
  /** Set when a won raid claimed a treasure from the churn, such as Kamadhenu or the horse. */
  claimed?: string | null;
}

const REASONS = {
  ALL_DESTROYED: 'Every building in the asura camp fell.',
  TIME_UP: 'Time ran out.',
  RETREAT: 'You called the raid off.',
  RAIDERS_GONE: 'Every deva who landed fell.',
} as const;

const ALTAR_REASONS = { ...REASONS, ALL_DESTROYED: "You broke the altar's ward." } as const;

const DAIS_REASONS = { ...REASONS, ALL_DESTROYED: 'You cut every snare. The horse is free.' } as const;

const GEM_REASONS = { ...REASONS, ALL_DESTROYED: 'You broke every seal stone. The gem is free.' } as const;

/** The raid's title: the asura camp, or the place where the treasure waits. */
function titleFor(raid: RaidView): string {
  if (raid.target !== 'ALTAR') return 'Raid on the asura camp';
  if (isSealMap(raid.structures)) return 'Raid on the gem altar';
  if (raid.structures.some((s) => s.type === 'TREE_ALTAR')) return 'Raid on the thorn hedge';
  return isSnareMap(raid.structures) ? 'Raid on the shore dais' : 'Raid on the shore altar';
}

/**
 * A live raid on the asura rival's camp: the timer and score on top, the battle in the middle,
 * and the tray of troops, champion and astra below. Each click sends one input to the server,
 * which steps the battle on its own clock.
 */
export function RaidScreen({ raid, busy, serverNow, send, onBackToCamp, onMessage, claimed = null }: Props) {
  const [tool, setTool] = useState<RaidTool | null>(null);
  const [confirmEnd, setConfirmEnd] = useState(false);
  const [nowMs, setNowMs] = useState(serverNow());
  const active = raid.status === 'ACTIVE';
  const astra = astraCard(raid.astra, raid.champion, raid.tick, raid.tickMillis);

  useEffect(() => {
    if (!active) return;
    const id = window.setInterval(() => setNowMs(serverNow()), 250);
    return () => window.clearInterval(id);
  }, [active, serverNow]);

  // Put the tool down once it has nothing left to do.
  useEffect(() => {
    if (!tool) return;
    const done =
      !active ||
      (tool.kind === 'troop' && (raid.troops.find((t) => t.type === tool.unit)?.remaining ?? 0) === 0) ||
      (tool.kind === 'champion' && raid.champion.state !== 'READY') ||
      (tool.kind === 'astra' && !astraCard(raid.astra, raid.champion, raid.tick, raid.tickMillis).canFire);
    if (done) setTool(null);
  }, [tool, raid, active]);

  const onGroundClick = useCallback(
    (x: number, y: number) => {
      if (!tool || !active) return;
      const at = { x: round(x), y: round(y) };
      if (tool.kind === 'astra') {
        void send({ kind: 'FIRE_ASTRA', ...at });
        setTool(null);
        return;
      }
      if (!inDropZone(raid, at.x, at.y)) {
        onMessage('Land troops on the shaded band along the edge, away from buildings.');
        return;
      }
      if (tool.kind === 'champion') {
        void send({ kind: 'DROP_CHAMPION', ...at });
        return;
      }
      const troop = raid.troops.find((t) => t.type === tool.unit);
      const count = troop ? dropCount(troop.remaining, raid.maxDrop) : 0;
      if (count > 0) void send({ kind: 'DROP_TROOPS', unit: tool.unit, count, ...at });
    },
    [tool, active, raid, send, onMessage],
  );

  const view = useMemo(() => ({ raid, tool }), [raid, tool]);
  // Once the raid is over, the clock stops where the battle ended.
  const timeLeft = active
    ? secondsLeft(Date.parse(raid.endsAt), nowMs)
    : Math.floor(((raid.durationTicks - raid.tick) * raid.tickMillis) / 1000);

  return (
    <div className="raid">
      <div className="raid-bar">
        <div className="raid-title">
          <h2>{titleFor(raid)}</h2>
          <span className="hint">{hintFor(raid, tool)}</span>
        </div>
        <dl className="raid-score">
          <div>
            <dt>Time left</dt>
            <dd className={timeLeft <= 30 && active ? 'raid-urgent' : undefined}>{clock(timeLeft)}</dd>
          </div>
          {isSnareMap(raid.structures) ? (
            <div>
              <dt>{isSealMap(raid.structures) ? 'Seals broken' : 'Snares cut'}</dt>
              <dd>{snaresCut(raid.structures).cut} of {snaresCut(raid.structures).total}</dd>
            </div>
          ) : (
            <div>
              <dt>Destroyed</dt>
              <dd>{raid.destructionPercent}%</dd>
            </div>
          )}
          {(raid.poisoned?.length ?? 0) > 0 && (
            <div title={`Troops of either side on the poison lose ${raid.poisonDamagePerSecond ?? 0} hitpoints a second`}>
              <dt>Poison</dt>
              <dd>-{raid.poisonDamagePerSecond ?? 0} hp a second</dd>
            </div>
          )}
          {(raid.spellbound ?? 0) > 0 && (
            <div title="Mohini's dance holds these asura guards, and Durjaya, out of the fight">
              <dt>Spellbound</dt>
              <dd>{raid.spellbound} guards</dd>
            </div>
          )}
          {raid.raiderSpeedPercent > 0 && (
            <div>
              <dt>Horse</dt>
              <dd>+{raid.raiderSpeedPercent}% speed</dd>
            </div>
          )}
          <div>
            <dt>Loot</dt>
            <dd>
              <span className="cost-grain">{raid.lootGrain} grain</span>{' '}
              <span className="cost-timber">{raid.lootTimber} timber</span>
              {raid.lootTapas > 0 && (<>{' '}<span className="cost-tapas">{raid.lootTapas} tapas</span></>)}
              {(raid.lootOre ?? 0) > 0 && (<>{' '}<span className="cost-ore">{raid.lootOre} ore</span></>)}
            </dd>
          </div>
        </dl>
      </div>

      <div className="raid-field">
        <RaidMap view={view} onGroundClick={onGroundClick} onCancel={() => setTool(null)} />
        {raid.result && <ResultCard raid={raid} busy={busy} claimed={claimed} onBackToCamp={onBackToCamp} />}
      </div>

      <div className="raid-tray" role="toolbar" aria-label="Raid tray">
        {raid.troops.map((t) => {
          const picked = tool?.kind === 'troop' && tool.unit === t.type;
          const forged = forgeNote(raid.raiderForge);
          return (
            <button
              type="button"
              key={t.type}
              className={`raid-card${picked ? ' picked' : ''}`}
              disabled={!active || t.remaining === 0}
              aria-pressed={picked}
              onClick={() => setTool(picked ? null : { kind: 'troop', unit: t.type })}
            >
              <span className="raid-card-name">{t.name}s</span>
              <span className="raid-card-count">
                {t.remaining} of {t.brought} left
              </span>
              <span className="raid-card-note">{dropCount(t.remaining, raid.maxDrop)} a click</span>
              {forged && <span className="raid-card-forge">{forged}</span>}
            </button>
          );
        })}
        {raid.hasChampion && (
        <>
        <button
          type="button"
          className={`raid-card champion${tool?.kind === 'champion' ? ' picked' : ''}`}
          disabled={!active || raid.champion.state !== 'READY'}
          aria-pressed={tool?.kind === 'champion'}
          title={raid.champion.description}
          onClick={() => setTool(tool?.kind === 'champion' ? null : { kind: 'champion' })}
        >
          <span className="raid-card-name">{raid.champion.name}</span>
          <span className="raid-card-count">{championLine(raid)}</span>
          <span className="raid-card-note">Champion</span>
        </button>
        <button
          type="button"
          className={`raid-card astra${tool?.kind === 'astra' ? ' picked' : ''}`}
          disabled={!active || !astra.canFire}
          aria-pressed={tool?.kind === 'astra'}
          title={raid.astra.description}
          onClick={() => setTool(tool?.kind === 'astra' ? null : { kind: 'astra' })}
        >
          <span className="raid-card-name">
            {raid.astra.name}
            {astra.pips.length > 1 && (
              <span className="astra-pips" aria-label={`${astra.pips.filter((p) => p !== 'spent').length} of ${astra.pips.length} blasts left`}>
                {astra.pips.map((p, i) => <span key={i} className={`astra-pip ${p}`} />)}
              </span>
            )}
          </span>
          <span className="raid-card-count">{astra.line}</span>
          <span className="raid-card-note">{astra.note}</span>
        </button>
        </>
        )}
        <div className="raid-end">
          {confirmEnd ? (
            <>
              <span className="hint">Call the raid off now?</span>
              <button
                type="button"
                disabled={!active}
                onClick={() => {
                  setConfirmEnd(false);
                  void send({ kind: 'RETREAT' });
                }}
              >
                Yes, end it
              </button>
              <button type="button" className="link" onClick={() => setConfirmEnd(false)}>
                Keep fighting
              </button>
            </>
          ) : (
            <button type="button" className="raid-end-button" disabled={!active} onClick={() => setConfirmEnd(true)}>
              End raid
            </button>
          )}
        </div>
      </div>
    </div>
  );
}

function ResultCard({ raid, busy, claimed, onBackToCamp }: {
  raid: RaidView;
  busy: boolean;
  claimed: string | null;
  onBackToCamp(): void;
}) {
  const result = raid.result!;
  const snares = isSnareMap(raid.structures);
  const reasons = raid.target !== 'ALTAR' ? REASONS
    : isSealMap(raid.structures) ? GEM_REASONS : snares ? DAIS_REASONS : ALTAR_REASONS;
  return (
    <div className="raid-result-shade">
      <section className="panel raid-result" aria-live="polite">
        <h2 className={result.victory ? 'raid-win' : 'raid-loss'}>{result.victory ? 'Victory' : 'Defeat'}</h2>
        <p className="hint">{reasons[result.reason]}</p>
        {claimed && <p className="raid-claim">{claimed} is yours. Hold it to finish the chapter.</p>}
        <dl className="stats">
          {snares ? (
            <>
              <dt>Snares cut</dt>
              <dd>{snaresCut(raid.structures).cut} of {snaresCut(raid.structures).total}</dd>
            </>
          ) : (
            <>
              <dt>Destroyed</dt>
              <dd>
                {result.destructionPercent}%{result.sabhaDestroyed ? ', Sabha included' : ''}
              </dd>
            </>
          )}
          <dt>Loot</dt>
          <dd>
            <span className="cost-grain">{result.lootGrain} grain</span>,{' '}
            <span className="cost-timber">{result.lootTimber} timber</span>
            {result.lootTapas > 0 && (<>, <span className="cost-tapas">{result.lootTapas} tapas</span></>)}
            {(result.lootOre ?? 0) > 0 && (<>, <span className="cost-ore">{result.lootOre} ore</span></>)}
          </dd>
          {(result.wallsBroken ?? 0) > 0 && (
            <>
              <dt>Walls broken</dt>
              <dd>{result.wallsBroken}</dd>
            </>
          )}
          {(result.astraTapas ?? 0) > 0 && (
            <>
              <dt>Extra astra blasts</dt>
              <dd><span className="cost-tapas">{result.astraTapas} tapas</span> paid</dd>
            </>
          )}
          <dt>You lost</dt>
          <dd>{losses(result.raiderLosses, result.championFell ? raid.champion.name : null)}</dd>
          {(result.raiderReturned?.length ?? 0) > 0 && (
            <>
              <dt>Came back</dt>
              <dd>{losses(result.raiderReturned ?? [], null)}, under the Parijata tree</dd>
            </>
          )}
          <dt>Asuras lost</dt>
          <dd>{losses(result.defenderLosses, null)}</dd>
          {(result.defenderReturned?.length ?? 0) > 0 && (
            <>
              <dt>Came back for them</dt>
              <dd>{losses(result.defenderReturned ?? [], null)}, under the Parijata tree</dd>
            </>
          )}
        </dl>
        <button type="button" disabled={busy} onClick={onBackToCamp}>
          Back to camp
        </button>
      </section>
    </div>
  );
}

function losses(list: LossView[], champion: string | null): string {
  const parts = list.filter((l) => l.count > 0).map((l) => `${l.count} ${l.count === 1 ? l.name : `${l.name}s`}`);
  if (champion) parts.push(`${champion} fell`);
  return parts.length > 0 ? parts.join(', ') : 'Nobody';
}

function championLine(raid: RaidView): string {
  switch (raid.champion.state) {
    case 'READY':
      return 'Ready to land';
    case 'ON_FIELD': {
      const me = raid.fighters.find((f) => f.champion && f.side === 'RAIDER');
      return me ? `${Math.ceil(me.hp)} of ${me.maxHp} hp` : 'On the field';
    }
    case 'FALLEN':
      return 'Fallen';
  }
}


function hintFor(raid: RaidView, tool: RaidTool | null): string {
  if (raid.status !== 'ACTIVE') return 'The raid is over.';
  if (!tool) {
    const guard = raid.fighters.find((f) => f.champion && f.side === 'DEFENDER');
    const notes = [
      guard ? `${guard.name} guards their Sabha.` : null,
      (raid.poisoned?.length ?? 0) > 0 ? 'Troops on the poison lose hitpoints.' : null,
    ].filter((n) => n !== null);
    return ['Pick troops below, then click the shaded edge to land them.', ...notes].join(' ');
  }
  if (tool.kind === 'astra') return `Click where ${raid.astra.name} should strike. Right-click to put it down.`;
  if (tool.kind === 'champion') return `Click the shaded edge to land ${raid.champion.name}.`;
  return 'Click the shaded edge to land troops. Right-click to put them down.';
}

function round(n: number): number {
  return Math.round(n * 100) / 100;
}
