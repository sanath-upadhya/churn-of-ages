import { useCallback, useEffect, useState } from 'react';
import { useLiveStream, useOnLiveConnect, usePollingFallback } from '../live/connection';
import { rivalApi } from './rivalApi';
import type { RivalView } from './types';

/** How often to ask the server what the rival has done, while the live socket is away. */
const POLL_MS = 20_000;

/**
 * The computer-run rival. Read once, and again each time the live socket connects; after that the
 * server pushes the rival whenever its turn comes. Polls as before while the socket is away.
 */
export function useRival() {
  const [rival, setRival] = useState<RivalView | null>(null);
  const [failed, setFailed] = useState(false);

  const refresh = useCallback(async () => {
    try {
      const next = await rivalApi.state();
      setRival(next);
      setFailed(false);
    } catch {
      setFailed(true);
    }
  }, []);

  useEffect(() => {
    void refresh();
  }, [refresh]);
  useOnLiveConnect(() => void refresh());
  useLiveStream<RivalView>('/user/queue/rival', (next) => {
    setRival(next);
    setFailed(false);
  });

  const polling = usePollingFallback();
  useEffect(() => {
    if (!polling) return;
    const id = window.setInterval(() => void refresh(), POLL_MS);
    return () => window.clearInterval(id);
  }, [polling, refresh]);

  return { rival, failed };
}
