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
          {collapseWalls(events).slice(0, 12).map((e, i) => (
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

/**
 * Walls finished together (a run, or every wall raised at once) read as one line, with their count,
 * not a line for each wall.
 */
export function collapseWalls(events: EventView[]): EventView[] {
  const out: EventView[] = [];
  for (const e of events) {
    const last = out[out.length - 1];
    if (
      last && 'buildingId' in last && 'buildingId' in e
      && e.type === 'UPGRADE_FINISHED' && last.type === 'UPGRADE_FINISHED'
      && e.buildingType === 'WALL' && last.buildingType === 'WALL'
      && e.at === last.at && e.level === last.level
    ) {
      out[out.length - 1] = { ...last, count: (last.count ?? 1) + 1 };
    } else {
      out.push(e);
    }
  }
  return out;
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
      if ((e.count ?? 1) > 1) {
        return e.level === 1 ? `${e.count} walls are built.` : `${e.count} walls reached level ${e.level}.`;
      }
      return e.level === 1 ? `${name} is built.` : `${name} reached level ${e.level}.`;
    case 'WALLS_PLACED':
      return `Started laying a run of ${e.count ?? 1} walls.`;
    case 'WALLS_RAISED':
      return `Started raising ${e.count ?? 1} walls to level ${e.level}.`;
    case 'BUILDING_MOVED':
      return `Moved ${name}.`;
    case 'FORGE_STARTED':
      return `The forge started on ${forgeLine(e.buildingId)} level ${e.level}.`;
    case 'FORGE_FINISHED':
      return `The forge finished ${forgeLine(e.buildingId)} level ${e.level}.`;
  }
}

function forgeLine(line: string): string {
  return line === 'ARMOR' ? 'armour' : 'weapons';
}
