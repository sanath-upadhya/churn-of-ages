import { useCallback, useEffect, useRef, useState } from 'react';
import { useLiveStream, useOnLiveConnect, usePollingFallback } from '../live/connection';
import { chapterApi } from './chapterApi';
import type { ChapterView } from './types';

/** How often to look at the chapter while the live socket is away. The server works out what fell due on each read. */
const POLL_MS = 5_000;

interface Options {
  /** Called when something changed that also changes the camp (a claim, a rival raid), so it can be read again. */
  onCampChanged(): void;
  /** Stop polling while a raid screen is up (pushed updates still arrive). */
  paused: boolean;
}

/** A fingerprint of what in the chapter also changes the camp. */
function campSide(c: ChapterView): string {
  return `${c.chapter}|${c.status}|${c.defenses.length}|${c.defenses[0]?.id ?? ''}`;
}

/**
 * Where the current chapter's treasure stands. Read once and on each live-socket connect, then
 * pushed by the server when something falls due; polled every few seconds while the socket is away.
 */
export function useChapter({ onCampChanged, paused }: Options) {
  const [chapter, setChapter] = useState<ChapterView | null>(null);
  const lastSide = useRef<string | null>(null);
  const inFlight = useRef(false);

  const accept = useCallback(
    (next: ChapterView) => {
      const side = campSide(next);
      if (lastSide.current !== null && lastSide.current !== side) onCampChanged();
      lastSide.current = side;
      setChapter(next);
    },
    [onCampChanged],
  );

  const refresh = useCallback(async () => {
    if (inFlight.current) return;
    inFlight.current = true;
    try {
      accept(await chapterApi.state());
    } catch {
      // A missed read is fine; the next one catches up.
    } finally {
      inFlight.current = false;
    }
  }, [accept]);

  useEffect(() => {
    if (paused) return;
    void refresh();
  }, [paused, refresh]);
  useOnLiveConnect(() => void refresh());
  useLiveStream<ChapterView>('/user/queue/chapter', accept);

  const polling = usePollingFallback();
  useEffect(() => {
    if (paused || !polling) return;
    const id = window.setInterval(() => void refresh(), POLL_MS);
    return () => window.clearInterval(id);
  }, [paused, polling, refresh]);

  const markSeen = useCallback(
    async (defenseId: string) => {
      try {
        accept(await chapterApi.seen(defenseId));
      } catch {
        // Not worth a message: the card just shows again next time.
      }
    },
    [accept],
  );

  return { chapter, refresh, markSeen };
}
