// Pure helpers for laying runs of walls and raising them together, shared by the map and the panels.

export interface Tile {
  x: number;
  y: number;
}

/**
 * The tiles of a straight run of walls dragged from one tile towards another: along whichever
 * of the row or the column the pointer moved further, both ends included.
 */
export function runTiles(from: Tile, to: Tile): Tile[] {
  const dx = to.x - from.x;
  const dy = to.y - from.y;
  const alongX = Math.abs(dx) >= Math.abs(dy);
  const length = (alongX ? Math.abs(dx) : Math.abs(dy)) + 1;
  const step = Math.sign(alongX ? dx : dy);
  return Array.from({ length }, (_, i) => (alongX ? { x: from.x + step * i, y: from.y } : { x: from.x, y: from.y + step * i }));
}

/** How long raising this many walls together takes: a quarter of their separate times, at least one wall's. */
export function raiseAllSeconds(oneSeconds: number, count: number): number {
  return Math.max(oneSeconds, Math.floor((oneSeconds * count) / 4));
}

