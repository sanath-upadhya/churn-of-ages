// Coordinate helpers for the tilted 2.5D (isometric) camp map.
//
// Grid space: x runs along the map's width, y along its height, in tiles. A point (x, y)
// is a tile corner, so tile (2, 3) covers grid space from (2, 3) to (3, 4).
// Screen space: canvas pixels. Grid x goes down and to the right on screen, grid y goes
// down and to the left, so each square tile becomes a diamond twice as wide as it is tall.
//
// This file has no Phaser or React imports so it can be unit tested with plain Node.

export interface Point {
  x: number;
  y: number;
}

export interface IsoGrid {
  /** Width of one tile's diamond in pixels. */
  tileW: number;
  /** Height of one tile's diamond in pixels. */
  tileH: number;
  /** Screen position of grid corner (0, 0), the top point of the map's diamond. */
  originX: number;
  originY: number;
}

export interface CampLayout {
  grid: IsoGrid;
  /** Canvas size that holds the whole map with its margins. */
  width: number;
  height: number;
}

export interface LayoutOptions {
  tileW: number;
  tileH: number;
  /** Room above the map's top point, for buildings at the back and the sea label. */
  top: number;
  /** Room below the map's bottom point, for the ground's edge. */
  bottom: number;
  /** Room left and right of the map's side points. */
  side: number;
}

/** Sizes the canvas so a mapWidth by mapHeight camp fits with the given margins. */
export function campLayout(mapWidth: number, mapHeight: number, options: LayoutOptions): CampLayout {
  const { tileW, tileH, top, bottom, side } = options;
  const grid: IsoGrid = {
    tileW,
    tileH,
    // The left point of the map is grid corner (0, mapHeight).
    originX: side + (mapHeight * tileW) / 2,
    originY: top,
  };
  return {
    grid,
    width: side * 2 + ((mapWidth + mapHeight) * tileW) / 2,
    height: top + bottom + ((mapWidth + mapHeight) * tileH) / 2,
  };
}

/** Screen position of a grid point. Fractions are fine: (x + 0.5, y + 0.5) is a tile's centre. */
export function gridToScreen(grid: IsoGrid, x: number, y: number): Point {
  return {
    x: grid.originX + ((x - y) * grid.tileW) / 2,
    y: grid.originY + ((x + y) * grid.tileH) / 2,
  };
}

/** Grid position of a screen point on the ground, as fractions. The exact inverse of gridToScreen. */
export function screenToGrid(grid: IsoGrid, sx: number, sy: number): Point {
  const a = (sx - grid.originX) / (grid.tileW / 2); // x - y
  const b = (sy - grid.originY) / (grid.tileH / 2); // x + y
  return { x: (a + b) / 2, y: (b - a) / 2 };
}

/** The tile under a screen point on the ground, or null when the point is off the map. */
export function tileAt(grid: IsoGrid, sx: number, sy: number, mapWidth: number, mapHeight: number): Point | null {
  const g = screenToGrid(grid, sx, sy);
  const x = Math.floor(g.x);
  const y = Math.floor(g.y);
  if (x < 0 || y < 0 || x >= mapWidth || y >= mapHeight) return null;
  return { x, y };
}

/** The four screen corners of a w by h footprint at (x, y), lifted by `lift` pixels. */
export function footprint(
  grid: IsoGrid,
  x: number,
  y: number,
  w: number,
  h: number,
  lift = 0,
): { top: Point; right: Point; bottom: Point; left: Point } {
  const up = (p: Point): Point => ({ x: p.x, y: p.y - lift });
  return {
    top: up(gridToScreen(grid, x, y)),
    right: up(gridToScreen(grid, x + w, y)),
    bottom: up(gridToScreen(grid, x + w, y + h)),
    left: up(gridToScreen(grid, x, y + h)),
  };
}

/**
 * The screen outline of a box standing on a footprint: its top face plus the two sides that
 * face the viewer, as a six-point polygon going clockwise from the top.
 */
export function boxOutline(grid: IsoGrid, x: number, y: number, w: number, h: number, height: number): Point[] {
  const base = footprint(grid, x, y, w, h);
  const roof = footprint(grid, x, y, w, h, height);
  return [roof.top, roof.right, base.right, base.bottom, base.left, roof.left];
}

/** Even-odd test of whether a point lies inside a polygon. */
export function pointInPolygon(p: Point, polygon: Point[]): boolean {
  let inside = false;
  for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
    const a = polygon[i];
    const b = polygon[j];
    if (a.y > p.y !== b.y > p.y && p.x < ((b.x - a.x) * (p.y - a.y)) / (b.y - a.y) + a.x) {
      inside = !inside;
    }
  }
  return inside;
}

export interface Footprint {
  x: number;
  y: number;
  w: number;
  h: number;
}

/** True when a must be drawn before b because it stands behind b and their pictures can overlap. */
export function isBehind(a: Footprint, b: Footprint): boolean {
  // Footprints whose screen x ranges don't overlap can't cover each other, whatever their height.
  const aLeft = a.x - (a.y + a.h);
  const aRight = a.x + a.w - a.y;
  const bLeft = b.x - (b.y + b.h);
  const bRight = b.x + b.w - b.y;
  if (aRight <= bLeft || bRight <= aLeft) return false;
  return a.x + a.w <= b.x || a.y + a.h <= b.y;
}

/**
 * Indexes of the footprints in drawing order, back to front, so nearer buildings are drawn
 * over farther ones. Footprints must not overlap each other, which the rules already ensure.
 */
export function depthOrder(items: Footprint[]): number[] {
  const left = items.map((_, i) => i);
  const order: number[] = [];
  while (left.length > 0) {
    // Draw next whichever remaining footprint has nothing remaining behind it.
    let pick = left.findIndex((i) => !left.some((j) => j !== i && isBehind(items[j], items[i])));
    if (pick < 0) {
      // Not expected for footprints on a flat grid. Fall back to the farthest centre.
      pick = 0;
      const centre = (f: Footprint) => f.x + f.w / 2 + f.y + f.h / 2;
      left.forEach((i, k) => {
        if (centre(items[i]) < centre(items[left[pick]])) pick = k;
      });
    }
    order.push(left[pick]);
    left.splice(pick, 1);
  }
  return order;
}
