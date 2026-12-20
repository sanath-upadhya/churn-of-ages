/**
 * Where the live socket stands.
 * - idle: not started (signed out).
 * - connecting: opening, or reopening after a drop.
 * - live: connected and following updates.
 * - down: dropped; trying again on its own, waiting longer each time (up to 30 s).
 * - off: given up for this tab, because the player has too many tabs open. The old polling carries on.
 */
export type LiveState = 'idle' | 'connecting' | 'live' | 'down' | 'off';

/** How long the socket may be away before the old polling switches back on, and the note shows. */
export const GRACE_MS = 5_000;

/** Close codes the server uses (live/LiveSessions.java). */
export const CLOSE_SIGN_IN_EXPIRED = 4401;
export const CLOSE_TOO_MANY_TABS = 4409;

/**
 * True when the screens should poll the server as they did before the socket: the socket has
 * been away for longer than the grace period, or has been given up for this tab.
 */
export function pollingNeeded(state: LiveState, notLiveSinceMs: number, nowMs: number): boolean {
  if (state === 'live') return false;
  if (state === 'off' || state === 'idle') return true;
  return nowMs - notLiveSinceMs >= GRACE_MS;
}

/** True when the "Reconnecting…" note should show: the socket is trying to come back and has taken a while. */
export function showReconnecting(state: LiveState, notLiveSinceMs: number, nowMs: number): boolean {
  return (state === 'connecting' || state === 'down') && nowMs - notLiveSinceMs >= GRACE_MS;
}

/**
 * The next state after the socket closed with {@code code}: signed out for an expired sign-in,
 * off for too many tabs, otherwise down (and it tries again).
 */
export function afterClose(code: number): 'signed-out' | 'off' | 'down' {
  if (code === CLOSE_SIGN_IN_EXPIRED) return 'signed-out';
  if (code === CLOSE_TOO_MANY_TABS) return 'off';
  return 'down';
}
