import { browserTokenStorage, createAuthApi, createAuthStore, type JsonFetch } from '@sanath-upadhya/auth';

/** The signed-in player, as the server's sign-in answers name them. */
export interface Player {
  id: string;
  username: string;
}

/**
 * The session: the sign-in token in local storage, restored on reload and dropped when it
 * expires. Sign-in itself comes from the poker app's published auth module
 * (@sanath-upadhya/auth here, com.sanathupadhya:auth-starter on the server).
 */
export const session = createAuthStore<Player>(browserTokenStorage('churnofages.session'));

/** An error answer from the server: its status and its body (a problem detail, or ours). */
export class HttpError extends Error {
  constructor(
    readonly status: number,
    readonly body: unknown,
    message: string,
  ) {
    super(message);
  }
}

/** `Authorization: Bearer ...` while signed in. */
export function authHeader(): Record<string, string> {
  const token = session.getState().token;
  return token ? { Authorization: `Bearer ${token}` } : {};
}

/**
 * A rejected token (expired, or the account was locked or deleted) signs the player out, which
 * sends them back to the sign-in page.
 */
export function signOutIfRejected(status: number) {
  if (status === 401 && session.getState().token) session.getState().signOut();
}

/** The JSON request function the sign-in screens call. */
const jsonFetch: JsonFetch = async <T,>(path: string, init?: { method?: string; json?: unknown }) => {
  const response = await fetch(path, {
    method: init?.method ?? 'GET',
    headers: { 'Content-Type': 'application/json', ...authHeader() },
    body: init?.json === undefined ? undefined : JSON.stringify(init.json),
  });
  const text = await response.text();
  let body: unknown = null;
  try {
    body = text ? JSON.parse(text) : null;
  } catch {
    // Not JSON: keep null.
  }
  if (!response.ok) {
    // Login answers 401 for a wrong password; that's not a session to drop.
    if (!path.startsWith('/api/auth/')) signOutIfRejected(response.status);
    const detail =
      body && typeof body === 'object' && typeof (body as { detail?: unknown }).detail === 'string'
        ? (body as { detail: string }).detail
        : '';
    throw new HttpError(response.status, body, detail);
  }
  return body as T;
};

export const authApi = createAuthApi<Player>(jsonFetch);

/** The username in the token's claims, so a reload still knows who is signed in. */
export function usernameOf(token: string | null): string | null {
  if (!token) return null;
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const claims = JSON.parse(atob(payload)) as { username?: unknown };
    return typeof claims.username === 'string' ? claims.username : null;
  } catch {
    return null;
  }
}
