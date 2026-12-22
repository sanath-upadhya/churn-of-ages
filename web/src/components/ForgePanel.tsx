import type { ReactNode } from 'react';
import type { CampView, ForgeCatalogView, ForgeLine } from '../types';
import { canAfford, quickerSeconds } from '../rules';
import { formatDuration, secondsUntil } from '../time';
import { forgeBonus } from '../game/forge';

interface Props {
  camp: CampView;
  catalog: ForgeCatalogView;
  /** The forge building's own level: each line can only be forged up to it. */
  forgeLevel: number;
  nowMs: number;
  busy: boolean;
  onForge: (line: ForgeLine) => void;
}

const LINES: { line: ForgeLine; name: string; what: string }[] = [
  { line: 'WEAPONS', name: 'Weapons', what: 'Sharper blades and heads: your troops and siege units hit harder.' },
  { line: 'ARMOR', name: 'Armour', what: 'Mail and shields: your troops and siege units take more before they fall.' },
];

/**
 * The forge's two lines, from chapter six. One job runs at a time; each level adds its share to
 * every troop and siege unit you send on a raid or keep at home, but not to your champion.
 */
export function ForgePanel({ camp, catalog, forgeLevel, nowMs, busy, onForge }: Props) {
  const forge = camp.army.forge ?? { weapons: 0, armor: 0, job: null, jobFinishesAt: null };
  const maxLevel = catalog.levels.length;
  const jobRunning = forge.job !== null && forge.jobFinishesAt !== null && secondsUntil(forge.jobFinishesAt, nowMs) > 0;
  return (
    <section className="panel forge-panel" aria-labelledby="forge-title">
      <h3 id="forge-title">Forge</h3>
      <p className="hint">One line at a time. Your champion fights with their own arms.</p>
      <ul className="forge-lines">
        {LINES.map(({ line, name, what }) => {
          const level = line === 'WEAPONS' ? forge.weapons : forge.armor;
          const next = catalog.levels.find((l) => l.level === level + 1);
          const working = jobRunning && forge.job === line;
          let action: ReactNode;
          if (working) {
            action = (
              <span className="forge-working">
                Forging level {level + 1}, {formatDuration(secondsUntil(forge.jobFinishesAt!, nowMs))} left
              </span>
            );
          } else if (!next) {
            action = <span className="forge-done">At its best</span>;
          } else if (next.level > forgeLevel) {
            action = <span className="hint">Upgrade the forge to level {next.level} first</span>;
          } else {
            const afford = canAfford(camp, { grain: next.grain, timber: next.timber, ore: next.ore }, nowMs);
            action = (
              <>
                <span className="cost">
                  {next.grain > 0 && <span className="cost-grain">{next.grain} grain</span>}
                  {next.timber > 0 && <span className="cost-timber">{next.timber} timber</span>}
                  {next.ore > 0 && <span className="cost-ore">{next.ore} ore</span>}
                  <span className="cost-time">
                    {quickerSeconds(next.seconds, camp.buildTimeCutPercent) < next.seconds && (
                      <><s>{formatDuration(next.seconds)}</s>{' '}</>
                    )}
                    {formatDuration(quickerSeconds(next.seconds, camp.buildTimeCutPercent))}
                  </span>
                </span>
                <button
                  type="button"
                  disabled={busy || jobRunning || !afford}
                  title={jobRunning ? 'The forge is busy with the other line.' : afford ? undefined : 'Not enough yet.'}
                  onClick={() => onForge(line)}
                >
                  Forge level {next.level}
                </button>
              </>
            );
          }
          return (
            <li key={line} className="forge-line">
              <div className="forge-line-head">
                <strong>{name}</strong>
                <span className="forge-pips" aria-label={`Level ${level} of ${maxLevel}`}>
                  {Array.from({ length: maxLevel }, (_, i) => (
                    <span key={i} className={`forge-pip${i < level ? ' on' : ''}`} />
                  ))}
                </span>
                <span className="forge-bonus">
                  {level > 0 ? forgeBonus(line, level, catalog.percentPerLevel) : 'Not forged yet'}
                </span>
              </div>
              <p className="forge-what">{what}</p>
              <div className="forge-action">{action}</div>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
