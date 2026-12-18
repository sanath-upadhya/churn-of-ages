import { useCallback, useEffect, useRef, useState } from 'react';
import { CommandRefused } from '../api';
import type { StateView } from '../types';
import { churnApi } from './churnApi';
import { nextChangeMs } from './project';
import type { ChurnStateView, ChurnView } from './types';

const RESYNC_MS = 60_000;

interface Options {
  /** The camp state that came back with the meter, for the rest of the app. */
  onState(state: StateView): void;
  onError(message: string): void;
  /** Server time now, from the app's ticking clock. */
  nowMs: number;
  /** The rope post's level on the camp map, so the panel updates when its build finishes. */
  ropePostLevel: number;
}

/** Reads the churn meter from the server and sends rope post commands. */
export function useChurn({ onState, onError, nowMs, ropePostLevel }: Options) {
  const [churn, setChurn] = useState<ChurnView | null>(null);
  const [busy, setBusy] = useState(false);
  const lastRefreshRef = useRef(0);

  const accept = useCallback(
    (next: ChurnStateView) => {
      setChurn(next.churn);
      onState(next.state);
    },
    [onState],
  );

  const refresh = useCallback(async () => {
    lastRefreshRef.current = Date.now();
    try {
      accept(await churnApi.state());
    } catch (e) {
      onError(e instanceof CommandRefused ? e.message : 'The server could not be reached.');
    }
  }, [accept, onError]);

  useEffect(() => {
    void refresh();
  }, [refresh, ropePostLevel]);

  // Ask the server again when a shift ends or the meter reaches a treasure.
  useEffect(() => {
    if (!churn) return;
    const sinceLast = Date.now() - lastRefreshRef.current;
    const next = nextChangeMs(churn, nowMs);
    if ((next !== null && next <= nowMs && sinceLast > 2_000) || sinceLast > RESYNC_MS) {
      void refresh();
    }
  }, [churn, nowMs, refresh]);

  const run = useCallback(
    async (command: () => Promise<ChurnStateView>) => {
      setBusy(true);
      try {
        accept(await command());
      } catch (e) {
        onError(e instanceof CommandRefused ? e.message : 'The server could not be reached.');
      } finally {
        setBusy(false);
      }
    },
    [accept, onError],
  );

  return {
    churn,
    busy,
    startShift: (workers: number) => run(() => churnApi.startShift(workers)),
    recallWorkers: () => run(() => churnApi.recallWorkers()),
  };
}
