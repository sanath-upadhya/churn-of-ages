import type { BuildingSpecView, BuildingType, EventView } from '../types';

interface Props {
  events: EventView[];
  specs: Map<BuildingType, BuildingSpecView>;
}

export function EventLog({ events, specs }: Props) {
  return (
    <section className="panel event-log">
      <h2>Camp log</h2>
      {events.length === 0 ? (
        <p className="hint">What happens in your camp shows up here.</p>
      ) : (
        <ol>
          {events.slice(0, 12).map((e, i) => (
            <li key={`${e.at}-${e.buildingId}-${e.type}-${i}`}>
              <time>{new Date(e.at).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</time>
              {describe(e, specs.get(e.buildingType)?.name ?? e.buildingType)}
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}

function describe(e: EventView, name: string): string {
  switch (e.type) {
    case 'BUILDING_PLACED':
      return `Started building ${name}.`;
    case 'UPGRADE_STARTED':
      return `Started upgrading ${name} to level ${e.level}.`;
    case 'UPGRADE_FINISHED':
      return e.level === 1 ? `${name} is built.` : `${name} reached level ${e.level}.`;
  }
}
