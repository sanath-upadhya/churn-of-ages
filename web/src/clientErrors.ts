import { authHeader } from './auth/session';
import { createReporter, type ClientError } from './clientErrorReporter';

/**
 * Sends crashes in this browser to the server's log (POST /api/client-errors), where alerts can see
 * them. Only while signed in; a report that can't be sent is dropped.
 */
const report = createReporter((error: ClientError) => {
  const signedIn = authHeader();
  if (!signedIn.Authorization) return;
  void fetch('/api/client-errors', {
    method: 'POST',
    keepalive: true,
    headers: { 'Content-Type': 'application/json', ...signedIn },
    body: JSON.stringify({ ...error, page: window.location.pathname }),
  }).catch(() => {
    // Offline, most likely. Reporting that would only fail again.
  });
});

export const reportClientError = report;

/** Reports every error and promise rejection nothing else caught, the game loop's included. */
export function watchForClientErrors() {
  window.addEventListener('error', (event) => report('error', event.error ?? event.message));
  window.addEventListener('unhandledrejection', (event) => report('unhandled_rejection', event.reason));
}
