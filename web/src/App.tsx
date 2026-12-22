import { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { api, CommandRefused } from './api';
import type { BuildingSpecView, BuildingType, CatalogView, EventView, StateView } from './types';
import { ResourceBar } from './components/ResourceBar';
import { BuildMenu } from './components/BuildMenu';
import { BuildingPanel } from './components/BuildingPanel';
import { EventLog } from './components/EventLog';
import { BarracksPanel } from './components/BarracksPanel';
import { ForgePanel } from './components/ForgePanel';
import { useChurn } from './churn/useChurn';
import { ChurnMeter } from './churn/ChurnMeter';
import { RopePostPanel } from './churn/RopePostPanel';
import { RivalPanel } from './rival/RivalPanel';
import { UserMenu } from './auth/UserMenu';
import { useArtStyle } from './game/artStyleStore';
import { useSavedArtStyle } from './game/useSavedArtStyle';
import { useRaid } from './raid/useRaid';
import type { RaidTarget } from './raid/types';
import { useChapter } from './chapter/useChapter';
import { KamadhenuBanner } from './chapter/KamadhenuBanner';
import { PoisonPanel } from './chapter/PoisonPanel';
import { AstrasPanel } from './chapter/AstrasPanel';
import { RaidWarningBar } from './chapter/RaidWarningBar';
import { CountdownBar } from './chapter/CountdownBar';
import { MohiniPanel } from './chapter/MohiniPanel';
import { FinaleEnd, FinaleOverBar, finaleEndSeen, forgetSeenCards, markFinaleEndSeen } from './chapter/FinaleEnd';
import { WatchtowerPanel } from './chapter/WatchtowerPanel';
import { ChapterComplete, completeCardSeen, markCompleteCardSeen } from './chapter/ChapterComplete';
import {
  ChapterOpening, EventRising, hasOpening, hasRising, markOpeningSeen, markRisingSeen, openingSeen, risingSeen,
} from './chapter/ChapterOpening';
import type { DefenseView } from './chapter/types';
import { StoryBeat } from './chapter/StoryBeat';
import { SvarbhanuCard, markSvarbhanuSeen, svarbhanuSeen } from './chapter/SvarbhanuCard';
import { dueBeat, markBeatSeen } from './chapter/beat';
import { projectedProgress } from './churn/project';
import { startLive, stopLive, usePollingFallback, useReconnectingNote } from './live/connection';

const RESYNC_MS = 60_000;

// The raid screen loads only when a raid starts, which keeps the camp's first download smaller.
// The map engine is most of the download, so the camp map loads on its own: the resource bar, the
// churn meter and the side panels show while it arrives, and a new release that doesn't touch the
// engine leaves the cached engine file in place.
const CampMap = lazy(() => import('./game/CampMap').then((m) => ({ default: m.CampMap })));
const RaidScreen = lazy(() => import('./raid/RaidScreen').then((m) => ({ default: m.RaidScreen })));
const ReplayScreen = lazy(() => import('./chapter/ReplayScreen').then((m) => ({ default: m.ReplayScreen })));

export function App() {
  // The art style saved on the player's account; the camp map redraws when it changes.
  useSavedArtStyle();
  const artStyle = useArtStyle((s) => s.style);
  const [catalog, setCatalog] = useState<CatalogView | null>(null);
  const [state, setState] = useState<StateView | null>(null);
  const [events, setEvents] = useState<EventView[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [placing, setPlacing] = useState<BuildingType | null>(null);
  /** The building picked up to move, by id. */
  const [moving, setMoving] = useState<string | null>(null);
  // Picking a poisoned tile of the camp to cleanse, in chapter three.
  const [picking, setPicking] = useState(false);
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

  // The live socket, open while the camp is on screen (signed in). The server pushes the camp
  // (with the meter) when a timer runs out, so the checks below only run while it's away.
  useEffect(() => {
    startLive();
    return () => stopLive();
  }, []);
  const reconnecting = useReconnectingNote();
  const polling = usePollingFallback();

  // Tick once a second for the countdowns; while the socket is away, also ask the server again
  // whenever a timer has run out.
  useEffect(() => {
    const id = window.setInterval(() => {
      const now = Date.now() + offsetRef.current;
      setNowMs(now);
      if (!state || !polling) return;
      const sinceLast = Date.now() - lastRefreshRef.current;
      const timerDone =
        state.camp.buildings.some((b) => b.upgradeFinishesAt !== null && Date.parse(b.upgradeFinishesAt) <= now) ||
        state.camp.army.queue.some((t) => Date.parse(t.nextUnitAt) <= now);
      if ((timerDone && sinceLast > 2_000) || sinceLast > RESYNC_MS) {
        void refresh();
      }
    }, 1_000);
    return () => window.clearInterval(id);
  }, [state, polling, refresh]);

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

  const ropePostLevel = Math.max(0, ...(state?.camp.buildings ?? []).filter((b) => b.type === 'ROPE_POST').map((b) => b.level));
  const rope = useChurn({ onState: accept, onError: setMessage, nowMs, ropePostLevel });

  // The rope post's plaque on the map shows how many workers are on the shift right now.
  const churnView = rope.churn;
  const mine = churnView ? churnView.sides[churnView.playerSide] : null;
  const onShift = mine !== null && mine.shiftEndsAt !== null && Date.parse(mine.shiftEndsAt) > nowMs;
  const ropeWorkers = churnView ? (onShift ? mine?.workers ?? 0 : 0) : null;
  const ropeSlots = churnView ? churnView.ropePost.workerSlots : null;

  const sceneView = useMemo(
    () =>
      state && catalog
        ? {
            camp: state.camp,
            specs,
            nowMs,
            selectedId,
            placing: placing ? specs.get(placing) ?? null : null,
            picking,
            moving: moving ? state.camp.buildings.find((b) => b.id === moving) ?? null : null,
            ropeShift: ropeWorkers === null || ropeSlots === null ? null : { workers: ropeWorkers, slots: ropeSlots },
          }
        : null,
    [state, catalog, specs, nowMs, selectedId, placing, picking, moving, ropeWorkers, ropeSlots],
  );

  const raid = useRaid({ onError: setMessage, onBackToCamp: refresh });
  const [raidTarget, setRaidTarget] = useState<RaidTarget>('CAMP');
  const [replay, setReplay] = useState<DefenseView | null>(null);
  const [cardsSeen, setCardsSeen] = useState(0);
  const [endOpen, setEndOpen] = useState(false);
  const raidActive = raid.raid?.status === 'ACTIVE';
  const story = useChapter({ onCampChanged: refresh, paused: raidActive || replay !== null, onError: setMessage });
  const chapter = story.chapter;
  const poison = chapter?.status === 'EVENT' && chapter.poison && !chapter.poison.containedAt ? chapter.poison : null;
  const cleanse = story.cleanse;

  const onTileClick = useCallback(
    async (x: number, y: number) => {
      if (busy) return;
      if (picking) {
        if (!state?.camp.poisoned.some((t) => t.x === x && t.y === y)) {
          setMessage('The poison doesn\u2019t cover that tile.');
          return;
        }
        if (await cleanse(x, y)) setPicking(false);
        return;
      }
      if (moving) {
        const id = moving;
        if (await run(() => api.moveBuilding(id, x, y))) setMoving(null);
        return;
      }
      if (!placing) return;
      const type = placing;
      if (await run(() => api.placeBuilding(type, x, y))) {
        setPlacing(null);
      }
    },
    [placing, picking, moving, busy, run, cleanse, state],
  );

  const onWallRun = useCallback(
    async (from: { x: number; y: number }, to: { x: number; y: number }) => {
      if (busy || placing !== 'WALL') return;
      if (await run(() => api.placeWallRun(from.x, from.y, to.x, to.y))) setPlacing(null);
    },
    [placing, busy, run],
  );
  // Nothing left to cleanse once the poison is gone.
  useEffect(() => {
    if (!poison && picking) setPicking(false);
  }, [poison, picking]);

  // A raid that just ended may have claimed the treasure: look again so its result card can say so.
  const raidStatus = raid.raid?.status;
  const refreshChapter = story.refresh;
  useEffect(() => {
    if (raidStatus === 'FINISHED') void refreshChapter();
  }, [raidStatus, refreshChapter]);

  // The newest won chapter whose card this browser hasn't shown, then the next chapter's opening.
  // cardsSeen only makes these read again once a card is closed.
  const completeCard = useMemo(
    // The finale's own ending has its card, below.
    () => [...(chapter?.completed ?? [])].reverse()
      .find((c) => c.treasureKey !== 'AMRITA' && !completeCardSeen(c.chapter)) ?? null,
    [chapter?.completed, cardsSeen],
  );
  const showOpening = useMemo(
    () => !!chapter && !completeCard && hasOpening(chapter.chapter) && !openingSeen(chapter.chapter),
    [chapter?.chapter, completeCard, cardsSeen],
  );
  // Then, once, the card for an event such as the poison when it rises.
  const showRising = useMemo(
    () => !!chapter && !completeCard && !showOpening
      && ['EVENT', 'AT_ALTAR', 'HELD_BY_YOU', 'HELD_BY_RIVAL'].includes(chapter.status)
      && hasRising(chapter.treasureKey) && !risingSeen(chapter.treasureKey),
    [chapter?.status, chapter?.treasureKey, completeCard, showOpening, cardsSeen],
  );
  // In the finale, Chandra's and Lakshmi's story cards as the meter passes 93% and 96%.
  const beat = !chapter || completeCard || showOpening || showRising || !rope.churn
    ? null
    : dueBeat(chapter.chapter, projectedProgress(rope.churn, nowMs));
  // In the finale, once, the card for Svarbhanu's visit: caught or gone with the amrita.
  const svarbhanu = chapter?.svarbhanu && chapter.svarbhanu.status !== 'NOT_YET' && !completeCard && !showOpening
    && !showRising && !beat && !svarbhanuSeen(chapter.svarbhanu) ? chapter.svarbhanu : null;

  // Once the finale is over: how it went, and a new campaign or another try.
  const summary = chapter?.summary ?? null;
  const showEnd = !!summary && !completeCard && !showOpening && !showRising && !beat && !svarbhanu
    && (endOpen || !finaleEndSeen(summary));

  const finished = raid.raid;
  const claimed =
    finished?.result?.victory &&
    chapter &&
    (chapter.status === 'HELD_BY_YOU' || chapter.status === 'WON') &&
    chapter.heldSince !== null &&
    Date.parse(chapter.heldSince) >= Date.parse(finished.startedAt)
      ? chapter.treasure
      : null;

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
          {reconnecting && <span className="live-note" role="status">Reconnecting…</span>}
        </div>
        <div className="top-right">
          <ResourceBar camp={state.camp} nowMs={nowMs} />
          <UserMenu raidActive={raidActive} />
        </div>
      </header>
      {replay ? (
        <Suspense fallback={<p className="loading">Loading the replay…</p>}>
          <ReplayScreen
            defense={replay}
            treasure={chapter?.treasure ?? 'Kamadhenu'}
            onBackToCamp={() => {
              setReplay(null);
              void refresh();
            }}
          />
        </Suspense>
      ) : raid.raid ? (
        <Suspense fallback={<p className="loading">Sailing to the asura camp…</p>}>
          <RaidScreen
            raid={raid.raid}
            busy={raid.busy}
            serverNow={raid.serverNow}
            send={raid.send}
            onBackToCamp={() => void raid.backToCamp()}
            onMessage={setMessage}
            claimed={claimed}
          />
        </Suspense>
      ) : (
        <>
          {rope.churn && <ChurnMeter churn={rope.churn} nowMs={nowMs} />}
          {chapter && <CountdownBar chapter={chapter} nowMs={nowMs} />}
          {chapter?.summary && !showEnd && <FinaleOverBar summary={chapter.summary} onOpen={() => setEndOpen(true)} />}
          {chapter && (
            <MohiniPanel
              chapter={chapter}
              tapas={state.camp.resources.TAPAS?.amount ?? 0}
              nowMs={nowMs}
              busy={story.busy || busy}
              onCall={() => void story.callMohini()}
            />
          )}
          {chapter?.raidWarning && <RaidWarningBar warning={chapter.raidWarning} nowMs={nowMs} />}
          {chapter && (
            <KamadhenuBanner
              chapter={chapter}
              nowMs={nowMs}
              hasRitualGround={state.camp.buildings.some((b) => b.type === 'RITUAL_GROUND' && b.level > 0)}
              onAim={(target) => {
                setRaidTarget(target);
                setSelectedId(null);
                document.getElementById('raid-setup')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
              }}
              onWatchReplay={(defense) => {
                setReplay(defense);
                void story.markSeen(defense.id);
              }}
              onDismissDefense={(defense) => void story.markSeen(defense.id)}
            />
          )}

          <main className="body">
            <div className="map-frame">
              <Suspense fallback={<div className="camp-map-space"><p className="loading">Drawing the island…</p></div>}>
                <CampMap
                  key={artStyle}
                  view={sceneView}
                  onTileClick={onTileClick}
                  onWallRun={onWallRun}
                  onBuildingClick={(id) => {
                    setSelectedId(id);
                    setPlacing(null);
                  }}
                  onCancelPlacing={() => {
                    setPlacing(null);
                    setPicking(false);
                    setMoving(null);
                  }}
                />
              </Suspense>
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
                    moving={moving === selected.id}
                    onUpgrade={(id) => void run(() => api.upgradeBuilding(id))}
                    onRaiseWalls={(level) => void run(() => api.raiseWalls(level))}
                    onMove={(on) => {
                      setMoving(on ? selected.id : null);
                      if (on) setPlacing(null);
                    }}
                    onClose={() => {
                      setSelectedId(null);
                      setMoving(null);
                    }}
                  />
                  {(selected.type === 'BARRACKS' || selected.type === 'STABLE' || selected.type === 'SIEGE_WORKSHOP') && (
                    <BarracksPanel
                      camp={state.camp}
                      building={selected.type}
                      units={catalog.training.units}
                      nowMs={nowMs}
                      busy={busy}
                      onTrain={(unitType, count) => void run(() => api.trainUnits(unitType, count))}
                      onCancel={(batchId) => void run(() => api.cancelTraining(batchId))}
                    />
                  )}
                  {selected.type === 'WATCHTOWER' && selected.level > 0 && specs.get('WATCHTOWER') && (
                    <WatchtowerPanel
                      level={selected.level}
                      spec={specs.get('WATCHTOWER')!}
                      warning={chapter?.raidWarning ?? null}
                      nowMs={nowMs}
                    />
                  )}
                  {selected.type === 'FORGE' && selected.level > 0 && catalog.forge && (
                    <ForgePanel
                      camp={state.camp}
                      catalog={catalog.forge}
                      forgeLevel={selected.level}
                      nowMs={nowMs}
                      busy={busy}
                      onForge={(line) => void run(() => api.forgeUpgrade(line))}
                    />
                  )}
                  {selected.type === 'RITUAL_GROUND' && selected.level > 0 && chapter?.astras && (
                    <AstrasPanel astras={chapter.astras} camp={state.camp} />
                  )}
                  {selected.type === 'RITUAL_GROUND' && selected.level > 0 && poison && (
                    <PoisonPanel
                      poison={poison}
                      camp={state.camp}
                      nowMs={nowMs}
                      busy={story.busy || busy}
                      picking={picking}
                      defenses={chapter?.defenses ?? []}
                      onOffer={(count) => void story.offer(count)}
                      onPick={(on) => {
                        setPicking(on);
                        if (on) setPlacing(null);
                      }}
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
                altarOpen={chapter?.altarOpen ?? false}
                treasureKey={chapter?.treasureKey ?? null}
                target={raidTarget}
                onTarget={setRaidTarget}
                onStartRaid={(units, target) => void raid.start(units, target)}
              />
              <EventLog events={events} specs={specs} units={catalog.training.units} />
            </aside>
          </main>
        </>
      )}

      {completeCard && chapter && (
        <ChapterComplete
          completed={completeCard}
          nextTitle={chapter.chapter > completeCard.chapter ? chapter.title : null}
          poison={chapter.chapter === completeCard.chapter ? chapter.poison : null}
          onClose={() => {
            markCompleteCardSeen(completeCard.chapter);
            setCardsSeen((n) => n + 1);
          }}
        />
      )}
      {showOpening && chapter && (
        <ChapterOpening
          chapter={chapter.chapter}
          title={chapter.title}
          onBegin={() => {
            markOpeningSeen(chapter.chapter);
            setCardsSeen((n) => n + 1);
          }}
        />
      )}
      {showRising && chapter && (
        <EventRising
          chapter={chapter.chapter}
          event={chapter.treasureKey}
          onClose={() => {
            markRisingSeen(chapter.treasureKey);
            setCardsSeen((n) => n + 1);
          }}
        />
      )}
      {beat && (
        <StoryBeat
          beat={beat}
          onClose={() => {
            markBeatSeen(beat);
            setCardsSeen((n) => n + 1);
          }}
        />
      )}
      {svarbhanu && (
        <SvarbhanuCard
          view={svarbhanu}
          onClose={() => {
            markSvarbhanuSeen(svarbhanu);
            setCardsSeen((n) => n + 1);
          }}
        />
      )}
      {showEnd && summary && (
        <FinaleEnd
          summary={summary}
          busy={story.busy}
          onStay={() => {
            markFinaleEndSeen(summary);
            setEndOpen(false);
            setCardsSeen((n) => n + 1);
          }}
          onRetry={() => {
            void story.retryFinale().then((ok) => {
              if (!ok) return;
              markFinaleEndSeen(summary);
              forgetSeenCards(true);
              setEndOpen(false);
              setCardsSeen((n) => n + 1);
            });
          }}
          onNewCampaign={(difficulty) => {
            void story.newCampaign(difficulty).then((ok) => {
              if (!ok) return;
              forgetSeenCards(false);
              setEndOpen(false);
              setCardsSeen((n) => n + 1);
            });
          }}
        />
      )}
      {message && <div className="toast" role="status">{message}</div>}
    </div>
  );
}
