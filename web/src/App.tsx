import { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { api, CommandRefused } from './api';
import type { BuildingSpecView, BuildingType, CatalogView, EventView, StateView } from './types';
import { CampMap } from './game/CampMap';
import { ResourceBar } from './components/ResourceBar';
import { BuildMenu } from './components/BuildMenu';
import { BuildingPanel } from './components/BuildingPanel';
import { EventLog } from './components/EventLog';
import { BarracksPanel } from './components/BarracksPanel';
import { useChurn } from './churn/useChurn';
import { ChurnMeter } from './churn/ChurnMeter';
import { RopePostPanel } from './churn/RopePostPanel';
import { RivalPanel } from './rival/RivalPanel';
import { UserMenu } from './auth/UserMenu';
import { useRaid } from './raid/useRaid';

const RESYNC_MS = 60_000;

// The raid screen loads only when a raid starts, which keeps the camp's first download smaller.
const RaidScreen = lazy(() => import('./raid/RaidScreen').then((m) => ({ default: m.RaidScreen })));

export function App() {
  const [catalog, setCatalog] = useState<CatalogView | null>(null);
  const [state, setState] = useState<StateView | null>(null);
  const [events, setEvents] = useState<EventView[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [placing, setPlacing] = useState<BuildingType | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [nowMs, setNowMs] = useState(Date.now());
  // Server time minus browser time, so countdowns follow the server's clock.
  const offsetRef = useRef(0);
  const lastRefreshRef = useRef(0);

  const accept = useCallback((next: StateView) => {
    offsetRef.current = Date.parse(next.serverTime) - Date.now();
    setNowMs(Date.now() + offsetRef.current);
    setState(next);
    if (next.events.length > 0) {
      setEvents((old) => [...next.events].reverse().concat(old).slice(0, 50));
    }
  }, []);

  const refresh = useCallback(async () => {
    lastRefreshRef.current = Date.now();
    try {
      accept(await api.state());
    } catch (e) {
      setMessage(e instanceof CommandRefused ? e.message : 'The server could not be reached.');
    }
  }, [accept]);

  useEffect(() => {
    api.catalog().then(setCatalog).catch(() => setMessage('The server could not be reached.'));
    void refresh();
  }, [refresh]);

  // Tick once a second; ask the server again whenever a timer has run out.
  useEffect(() => {
    const id = window.setInterval(() => {
      const now = Date.now() + offsetRef.current;
      setNowMs(now);
      if (!state) return;
      const sinceLast = Date.now() - lastRefreshRef.current;
      const timerDone =
        state.camp.buildings.some((b) => b.upgradeFinishesAt !== null && Date.parse(b.upgradeFinishesAt) <= now) ||
        state.camp.army.queue.some((t) => Date.parse(t.nextUnitAt) <= now);
      if ((timerDone && sinceLast > 2_000) || sinceLast > RESYNC_MS) {
        void refresh();
      }
    }, 1_000);
    return () => window.clearInterval(id);
  }, [state, refresh]);

  useEffect(() => {
    if (!message) return;
    const id = window.setTimeout(() => setMessage(null), 4_000);
    return () => window.clearTimeout(id);
  }, [message]);

  const specs = useMemo(
    () => new Map<BuildingType, BuildingSpecView>((catalog?.buildings ?? []).map((s) => [s.type, s])),
    [catalog],
  );

  const run = useCallback(
    async (command: () => Promise<StateView>) => {
      setBusy(true);
      try {
        accept(await command());
        return true;
      } catch (e) {
        setMessage(e instanceof CommandRefused ? e.message : 'The server could not be reached.');
        return false;
      } finally {
        setBusy(false);
      }
    },
    [accept],
  );

  const onTileClick = useCallback(
    async (x: number, y: number) => {
      if (!placing || busy) return;
      const type = placing;
      if (await run(() => api.placeBuilding(type, x, y))) {
        setPlacing(null);
      }
    },
    [placing, busy, run],
  );

  const sceneView = useMemo(
    () =>
      state && catalog
        ? { camp: state.camp, specs, nowMs, selectedId, placing: placing ? specs.get(placing) ?? null : null }
        : null,
    [state, catalog, specs, nowMs, selectedId, placing],
  );

  const ropePostLevel = Math.max(0, ...(state?.camp.buildings ?? []).filter((b) => b.type === 'ROPE_POST').map((b) => b.level));
  const rope = useChurn({ onState: accept, onError: setMessage, nowMs, ropePostLevel });
  const raid = useRaid({ onError: setMessage, onBackToCamp: refresh });

  if (!state || !catalog || !sceneView) {
    return (
      <div className="loading">
        {/* Signing out stays possible even when the camp can't load. */}
        <div className="loading-user">
          <UserMenu />
        </div>
        <h1>Churn of Ages</h1>
        <p>{message ?? 'Opening your camp…'}</p>
      </div>
    );
  }

  const selected = state.camp.buildings.find((b) => b.id === selectedId) ?? null;

  return (
    <div className="app">
      <header className="top">
        <div className="title">
          <h1>Churn of Ages</h1>
          <span className="subtitle">Deva camp</span>
        </div>
        <div className="top-right">
          <ResourceBar camp={state.camp} nowMs={nowMs} />
          <UserMenu />
        </div>
      </header>
      {raid.raid ? (
        <Suspense fallback={<p className="loading">Sailing to the asura camp…</p>}>
          <RaidScreen
            raid={raid.raid}
            busy={raid.busy}
            serverNow={raid.serverNow}
            send={raid.send}
            onBackToCamp={() => void raid.backToCamp()}
            onMessage={setMessage}
          />
        </Suspense>
      ) : (
        <>
          {rope.churn && <ChurnMeter churn={rope.churn} nowMs={nowMs} />}

          <main className="body">
            <div className="map-frame">
              <CampMap
                view={sceneView}
                onTileClick={onTileClick}
                onBuildingClick={(id) => {
                  setSelectedId(id);
                  setPlacing(null);
                }}
                onCancelPlacing={() => setPlacing(null)}
              />
            </div>
            <aside className="side">
              {selected ? (
                <>
                  <BuildingPanel
                    camp={state.camp}
                    building={selected}
                    spec={specs.get(selected.type)!}
                    nowMs={nowMs}
                    busy={busy}
                    onUpgrade={(id) => void run(() => api.upgradeBuilding(id))}
                    onClose={() => setSelectedId(null)}
                  />
                  {selected.type === 'BARRACKS' && (
                    <BarracksPanel
                      camp={state.camp}
                      units={catalog.training.units}
                      nowMs={nowMs}
                      busy={busy}
                      onTrain={(unitType, count) => void run(() => api.trainUnits(unitType, count))}
                      onCancel={(batchId) => void run(() => api.cancelTraining(batchId))}
                    />
                  )}
                </>
              ) : (
                <BuildMenu
                  camp={state.camp}
                  catalog={catalog.buildings}
                  nowMs={nowMs}
                  placing={placing}
                  onPlace={(type) => {
                    setPlacing(type);
                    setSelectedId(null);
                  }}
                />
              )}
              {rope.churn && (
                <RopePostPanel
                  churn={rope.churn}
                  camp={state.camp}
                  nowMs={nowMs}
                  busy={rope.busy || busy}
                  onStart={(workers) => void rope.startShift(workers)}
                  onRecall={() => void rope.recallWorkers()}
                />
              )}
              <RivalPanel
                nowMs={nowMs}
                camp={state.camp}
                units={catalog.training.units}
                busy={raid.busy || busy}
                onStartRaid={(units) => void raid.start(units)}
              />
              <EventLog events={events} specs={specs} units={catalog.training.units} />
            </aside>
          </main>
        </>
      )}

      {message && <div className="toast" role="status">{message}</div>}
    </div>
  );
}
