import { useCallback, useEffect, useState } from 'react';
import { rivalApi } from './rivalApi';
import type { RivalView } from './types';

/** How often to ask the server what the rival has done. The rival only moves every few minutes. */
const POLL_MS = 20_000;

/**
 * Reads the computer-run rival from the server now and then. Read only: the rival plays on the
 * server's clock, and reading it lets the server run any turns it was due.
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
    const id = window.setInterval(() => void refresh(), POLL_MS);
    return () => window.clearInterval(id);
  }, [refresh]);

  return { rival, failed };
}
