import { useCallback, useEffect, useRef, useState } from 'react';
import { CommandRefused } from '../api';
import { useLiveStream, useOnLiveConnect, usePollingFallback } from '../live/connection';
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

/**
 * The churn meter, with the camp that comes with it. Read once and on each live-socket connect,
 * then pushed by the server when a shift ends, a treasure rises or a build finishes; read at
 * those moments from here only while the socket is away. Sends rope post commands over REST.
 */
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
  useOnLiveConnect(() => void refresh());
  useLiveStream<ChurnStateView>('/user/queue/churn', accept);

  // While the socket is away: ask the server again when a shift ends or the meter reaches a treasure.
  const polling = usePollingFallback();
  useEffect(() => {
    if (!churn || !polling) return;
    const sinceLast = Date.now() - lastRefreshRef.current;
    const next = nextChangeMs(churn, nowMs);
    if ((next !== null && next <= nowMs && sinceLast > 2_000) || sinceLast > RESYNC_MS) {
      void refresh();
    }
  }, [churn, nowMs, polling, refresh]);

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
