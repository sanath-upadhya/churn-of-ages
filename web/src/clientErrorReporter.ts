/** One crash, as the server's log takes it. */
export interface ClientError {
  kind: string;
  message: string;
  stack: string;
}

/** The most reports one page load sends: an error in the game loop would otherwise repeat every frame. */
export const MOST_REPORTS = 5;

/** Browsers raise this for a layout that settles a frame late. It's harmless. */
const HARMLESS = /^ResizeObserver loop/;

/** Turns whatever was thrown into a report and hands it to {@code send}: each error once, a few in all. */
export function createReporter(send: (error: ClientError) => void) {
  const seen = new Set<string>();
  return (kind: string, thrown: unknown) => {
    const message = thrown instanceof Error ? `${thrown.name}: ${thrown.message}` : String(thrown);
    if (HARMLESS.test(message) || seen.has(message) || seen.size >= MOST_REPORTS) return;
    seen.add(message);
    const stack = thrown instanceof Error ? (thrown.stack ?? '') : '';
    send({ kind, message: message.slice(0, 500), stack: stack.slice(0, 4_000) });
  };
}
