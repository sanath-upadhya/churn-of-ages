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


/** A building's footprint on the camp grid. */
export interface Footprint {
  x: number;
  y: number;
  width: number;
  height: number;
}

/**
 * Where a treasure that stands in the camp, such as Airavata, is drawn: the free square of
 * `size` tiles nearest the middle of the Sabha (the first footprint given), clear of every
 * building. Null when none is free.
 */
export function treasureSpot(footprints: Footprint[], mapWidth: number, mapHeight: number, size = 2): Tile | null {
  if (footprints.length === 0) return null;
  const sabha = footprints[0];
  const cx = sabha.x + sabha.width / 2;
  const cy = sabha.y + sabha.height / 2;
  let best: Tile | null = null;
  let bestDistance = Infinity;
  for (let y = 0; y + size <= mapHeight; y++) {
    for (let x = 0; x + size <= mapWidth; x++) {
      const clear = footprints.every((b) => x + size <= b.x || b.x + b.width <= x || y + size <= b.y || b.y + b.height <= y);
      if (!clear) continue;
      const d = Math.hypot(x + size / 2 - cx, y + size / 2 - cy);
      if (d < bestDistance - 1e-9) {
        bestDistance = d;
        best = { x, y };
      }
    }
  }
  return best;
}
