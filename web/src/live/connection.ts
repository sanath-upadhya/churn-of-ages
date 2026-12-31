import { Client, ReconnectionTimeMode, type IMessage, type StompSubscription } from '@stomp/stompjs';
import { useEffect, useRef, useState } from 'react';
import { create } from 'zustand';
import { session } from '../auth/session';
import { reportClientError } from '../clientErrors';
import { afterClose, pollingNeeded, showReconnecting, type LiveState } from './liveState';

/**
 * The live socket: one STOMP connection per tab to /api/ws, shared by every screen. The server
 * pushes what it has decided to the player's own queues; commands still go over REST.
 *
 * Sign-in rides on the CONNECT frame (a fresh token each attempt). A dropped socket tries again
 * after 1 s, 2 s, 4 s and so on up to 30 s. Each time it connects, screens read their state once
 * over REST (useOnLiveConnect) and then follow the pushes; while it's away for more than a few
 * seconds they poll as before (usePollingFallback).
 */
interface LiveStore {
  state: LiveState;
  /** When the socket last stopped being live (or started trying), in browser ms. */
  notLiveSince: number;
  /** How many times it has connected, so screens can resync after each one. */
  connections: number;
}

export const useLive = create<LiveStore>(() => ({ state: 'idle', notLiveSince: Date.now(), connections: 0 }));

type Handler = (body: unknown) => void;

const handlers = new Map<string, Set<Handler>>();
const subscriptions = new Map<string, StompSubscription>();
let client: Client | null = null;

function socketUrl(): string {
  const scheme = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${scheme}//${window.location.host}/api/ws`;
}

function notLive(state: LiveState) {
  useLive.setState((s) => ({ state, notLiveSince: s.state === 'live' ? Date.now() : s.notLiveSince }));
}

function follow(destination: string) {
  if (!client?.connected || subscriptions.has(destination)) return;
  const subscription = client.subscribe(destination, (message: IMessage) => {
    let body: unknown;
    try {
      body = JSON.parse(message.body);
    } catch (e) {
      reportClientError('live_message', e);
      return;
    }
    handlers.get(destination)?.forEach((handler) => handler(body));
  });
  subscriptions.set(destination, subscription);
}

/** Opens the socket for the signed-in player. Safe to call again while it's open. */
export function startLive() {
  if (client) return;
  useLive.setState({ state: 'connecting', notLiveSince: Date.now() });
  const next = new Client({
    brokerURL: socketUrl(),
    reconnectDelay: 1_000,
    maxReconnectDelay: 30_000,
    reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
    heartbeatIncoming: 10_000,
    heartbeatOutgoing: 10_000,
    beforeConnect: (c) => {
      const token = session.getState().token;
      c.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {};
    },
    onConnect: () => {
      subscriptions.clear();
      for (const destination of handlers.keys()) follow(destination);
      useLive.setState((s) => ({ state: 'live', connections: s.connections + 1 }));
    },
    onWebSocketClose: (event: CloseEvent) => {
      if (client !== next) return;
      subscriptions.clear();
      switch (afterClose(event.code)) {
        case 'signed-out':
          // The sign-in token ran out, as a 401 on REST would say: sign out, back to the login page.
          stopLive();
          session.getState().signOut();
          break;
        case 'off':
          // Too many tabs: trying again would only close another one, so this tab keeps polling.
          client = null;
          void next.deactivate();
          notLive('off');
          break;
        default:
          notLive('down');
      }
    },
  });
  client = next;
  next.activate();
}

/** Closes the socket (signing out, or leaving the camp). */
export function stopLive() {
  const old = client;
  client = null;
  subscriptions.clear();
  useLive.setState({ state: 'idle', notLiveSince: Date.now() });
  void old?.deactivate();
}

/** Calls {@code handler} with each update pushed to {@code destination}, while the component is on screen. */
export function useLiveStream<T>(destination: string, handler: (body: T) => void) {
  const latest = useRef(handler);
  latest.current = handler;
  useEffect(() => {
    const own: Handler = (body) => latest.current(body as T);
    let set = handlers.get(destination);
    if (!set) {
      set = new Set();
      handlers.set(destination, set);
    }
    set.add(own);
    follow(destination);
    return () => {
      set.delete(own);
      if (set.size === 0) {
        handlers.delete(destination);
        subscriptions.get(destination)?.unsubscribe();
        subscriptions.delete(destination);
      }
    };
  }, [destination]);
}

/** Calls {@code onConnect} each time the socket (re)connects, so a screen can read its state once over REST. */
export function useOnLiveConnect(onConnect: () => void) {
  const connections = useLive((s) => s.connections);
  const latest = useRef(onConnect);
  latest.current = onConnect;
  useEffect(() => {
    if (connections > 0) latest.current();
  }, [connections]);
}

/** Ticks once a second while the socket isn't live, for the checks below. */
function useNotLiveClock(): [LiveState, number, number] {
  const state = useLive((s) => s.state);
  const since = useLive((s) => s.notLiveSince);
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    if (state === 'live') return;
    setNow(Date.now());
    const id = window.setInterval(() => setNow(Date.now()), 1_000);
    return () => window.clearInterval(id);
  }, [state]);
  return [state, since, now];
}

/** True while screens should poll as they did before the socket (it has been away a few seconds). */
export function usePollingFallback(): boolean {
  const [state, since, now] = useNotLiveClock();
  return pollingNeeded(state, since, now);
}

/** True while the "Reconnecting…" note should show. */
export function useReconnectingNote(): boolean {
  const [state, since, now] = useNotLiveClock();
  return showReconnecting(state, since, now);
}
