import { useCallback, useEffect, useRef, useState } from 'react';
import { CommandRefused } from '../api';
import type { UnitType } from '../types';
import { raidApi } from './raidApi';
import type { RaidInputBody, RaidTarget, RaidView } from './types';

/** How often to ask the server for the battle while a raid runs. The server steps it on its own clock. */
const POLL_MS = 250;

interface Options {
  onError(message: string): void;
  /** Called after the player leaves a finished raid, so the camp can be read again with its loot and losses. */
  onBackToCamp(): void;
}

/** Keeps the newer of two views of the same raid, since a slow poll can land after a faster input. */
function newer(old: RaidView | null, next: RaidView): RaidView {
  if (!old || old.id !== next.id) return next;
  if (old.status === 'FINISHED' && next.status === 'ACTIVE') return old;
  if (next.status === 'FINISHED' && old.status === 'ACTIVE') return next;
  return next.tick >= old.tick ? next : old;
}

/**
 * The player's live raid. Reads it once on load (so a raid survives a page reload), polls it
 * while it runs, and sends the player's drops, astra and retreat. The server decides every hit.
 */
export function useRaid({ onError, onBackToCamp }: Options) {
  const [raid, setRaid] = useState<RaidView | null>(null);
  const [busy, setBusy] = useState(false);
  // Server time minus browser time, so the raid timer follows the server's clock.
  const offsetRef = useRef(0);
  const inFlight = useRef(false);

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

  const running = raid?.status === 'ACTIVE';
  useEffect(() => {
    if (!running) return;
    const id = window.setInterval(() => void refresh(), POLL_MS);
    return () => window.clearInterval(id);
  }, [running, refresh]);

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
    try {
      await raidApi.dismiss();
      setRaid(null);
      onBackToCamp();
    } catch (e) {
      fail(e);
    } finally {
      setBusy(false);
    }
  }, [fail, onBackToCamp]);

  const serverNow = useCallback(() => Date.now() + offsetRef.current, []);

  return { raid, busy, start, send, backToCamp, serverNow };
}
