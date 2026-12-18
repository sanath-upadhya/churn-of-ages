import type { CampView } from '../types';
import { projectedAmount } from '../time';

interface Props {
  camp: CampView;
  nowMs: number;
}

export function ResourceBar({ camp, nowMs }: Props) {
  const busy = camp.buildings.filter(
    (b) => b.upgradeFinishesAt !== null && Date.parse(b.upgradeFinishesAt) > nowMs,
  ).length;
  return (
    <div className="resource-bar">
      <Resource label="Grain" className="grain" amount={projectedAmount(camp, 'GRAIN', nowMs)}
        cap={camp.storageCap} rate={camp.resources.GRAIN.ratePerHour} />
      <Resource label="Timber" className="timber" amount={projectedAmount(camp, 'TIMBER', nowMs)}
        cap={camp.storageCap} rate={camp.resources.TIMBER.ratePerHour} />
      <div className="chip army" title="Trained units and units in training, against the space your barracks give">
        <span className="chip-label">Army</span>
        <span className="chip-value">{camp.army.armyUsed} / {camp.army.armySpace}</span>
      </div>
      <div className="chip builders" title="Each builder works on one building at a time">
        <span className="chip-label">Builders</span>
        <span className="chip-value">{camp.builders - busy} of {camp.builders} free</span>
      </div>
    </div>
  );
}

function Resource(props: { label: string; className: string; amount: number; cap: number; rate: number }) {
  const full = props.amount >= props.cap;
  return (
    <div className={`chip ${props.className}${full ? ' full' : ''}`}>
      <span className="chip-label">{props.label}</span>
      <span className="chip-value">
        {Math.floor(props.amount).toLocaleString()}
        <span className="chip-cap"> / {props.cap.toLocaleString()}</span>
      </span>
      <span className="chip-rate">{full ? 'Storage full' : `+${props.rate.toLocaleString()} an hour`}</span>
    </div>
  );
}
