import { useCallback, useEffect, useRef, useState } from 'react';
import { CommandRefused } from '../api';
import { useLiveStream, useOnLiveConnect, usePollingFallback } from '../live/connection';
import type { UnitType } from '../types';
import { raidApi } from './raidApi';
import type { CurrentRaidView, RaidInputBody, RaidTarget, RaidView } from './types';

/**
 * How often to ask the server for the battle while a raid runs, when the live socket is away.
 * Normally the server pushes a frame every 200 ms instead.
 */
const POLL_MS = 250;

interface Options {
  onError(message: string): void;
  /** Called after the player leaves a finished raid, so the camp can be read again with its loot and losses. */
  onBackToCamp(): void;
}

/** Keeps the newer of two views of the same raid, since a pushed frame or a slow poll can land after a faster input. */
function newer(old: RaidView | null, next: RaidView): RaidView {
  if (!old || old.id !== next.id) return next;
  if (old.status === 'FINISHED' && next.status === 'ACTIVE') return old;
  if (next.status === 'FINISHED' && old.status === 'ACTIVE') return next;
  return next.tick >= old.tick ? next : old;
}

/**
 * The player's live raid. Reads it once on load (so a raid survives a page reload) and each time
 * the live socket connects, follows the frames the server pushes while it runs (polling instead
 * while the socket is away), and sends the player's drops, astra and retreat over REST. The
 * server decides every hit.
 */
export function useRaid({ onError, onBackToCamp }: Options) {
  const [raid, setRaid] = useState<RaidView | null>(null);
  const [busy, setBusy] = useState(false);
  // Server time minus browser time, so the raid timer follows the server's clock.
  const offsetRef = useRef(0);
  const inFlight = useRef(false);
  // Raids the player has left: a frame still on its way mustn't bring the finished screen back.
  const dismissed = useRef(new Set<string>());

  const accept = useCallback((next: RaidView | null, serverTime?: string) => {
    if (serverTime) offsetRef.current = Date.parse(serverTime) - Date.now();
    setRaid((old) => (next === null ? null : newer(old, next)));
  }, []);

  const refresh = useCallback(async () => {
    if (inFlight.current) return;
    inFlight.current = true;
    try {
      const current = await raidApi.current();
      accept(current.raid, current.serverTime);
    } catch {
      // A missed poll is fine; the next one catches up.
    } finally {
      inFlight.current = false;
    }
  }, [accept]);

  useEffect(() => {
    void refresh();
  }, [refresh]);
  useOnLiveConnect(() => void refresh());

  useLiveStream<CurrentRaidView>('/user/queue/raid', (frame) => {
    if (!frame.raid || dismissed.current.has(frame.raid.id)) return;
    accept(frame.raid, frame.serverTime);
  });

  const running = raid?.status === 'ACTIVE';
  const polling = usePollingFallback();
  useEffect(() => {
    if (!running || !polling) return;
    const id = window.setInterval(() => void refresh(), POLL_MS);
    return () => window.clearInterval(id);
  }, [running, polling, refresh]);

  const fail = useCallback(
    (e: unknown) => {
      if (e instanceof CommandRefused && (e.error.code === 'RAID_OVER' || e.error.code === 'NO_RAID')) {
        void refresh();
        return;
      }
      onError(e instanceof CommandRefused ? e.message : 'The server could not be reached.');
    },
    [onError, refresh],
  );

  const start = useCallback(
    async (units: Partial<Record<UnitType, number>>, target: RaidTarget = 'CAMP') => {
      setBusy(true);
      try {
        const view = await raidApi.start(units, target);
        accept(view, view.serverTime);
      } catch (e) {
        fail(e);
      } finally {
        setBusy(false);
      }
    },
    [accept, fail],
  );

  const send = useCallback(
    async (body: RaidInputBody) => {
      try {
        const view = await raidApi.input(body);
        accept(view, view.serverTime);
        return true;
      } catch (e) {
        fail(e);
        return false;
      }
    },
    [accept, fail],
  );

  const backToCamp = useCallback(async () => {
    setBusy(true);
    if (raid) dismissed.current.add(raid.id);
    try {
      await raidApi.dismiss();
      setRaid(null);
      onBackToCamp();
    } catch (e) {
      fail(e);
    } finally {
      setBusy(false);
    }
  }, [fail, onBackToCamp, raid]);

  const serverNow = useCallback(() => Date.now() + offsetRef.current, []);

  return { raid, busy, start, send, backToCamp, serverNow };
}
