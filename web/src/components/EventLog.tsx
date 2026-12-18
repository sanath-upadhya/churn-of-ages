import type { BuildingSpecView, BuildingType, EventView, UnitSpecView } from '../types';

interface Props {
  events: EventView[];
  specs: Map<BuildingType, BuildingSpecView>;
  units: UnitSpecView[];
}

export function EventLog({ events, specs, units }: Props) {
  const unitNames = new Map(units.map((u) => [u.type, u.name.toLowerCase()]));
  return (
    <section className="panel event-log">
      <h2>Camp log</h2>
      {events.length === 0 ? (
        <p className="hint">What happens in your camp shows up here.</p>
      ) : (
        <ol>
          {events.slice(0, 12).map((e, i) => (
            <li key={`${e.at}-${'buildingId' in e ? e.buildingId : e.batchId}-${e.type}-${i}`}>
              <time>{new Date(e.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</time>
              {'buildingId' in e && e.buildingId
                ? describe(e, specs.get(e.buildingType)?.name ?? e.buildingType)
                : describeTraining(e, unitNames)}
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}

function describeTraining(e: EventView, names: Map<string, string>): string {
  if (!('batchId' in e)) return '';
  const name = names.get(e.unitType) ?? e.unitType.toLowerCase();
  const units = `${e.count} ${e.count === 1 ? name : `${name}s`}`;
  switch (e.type) {
    case 'TRAINING_STARTED':
      return `Started training ${units}.`;
    case 'UNITS_TRAINED':
      return `${capitalize(units)} joined your army.`;
    case 'TRAINING_CANCELLED':
      return e.count > 0 ? `Cancelled training ${units}; their cost came back.` : 'Cancelled a training batch.';
  }
}

function capitalize(s: string): string {
  return s.charAt(0).toUpperCase() + s.slice(1);
}

function describe(e: EventView, name: string): string {
  if (!('buildingId' in e)) return '';
  switch (e.type) {
    case 'BUILDING_PLACED':
      return `Started building ${name}.`;
    case 'UPGRADE_STARTED':
      return `Started upgrading ${name} to level ${e.level}.`;
    case 'UPGRADE_FINISHED':
      return e.level === 1 ? `${name} is built.` : `${name} reached level ${e.level}.`;
  }
}
