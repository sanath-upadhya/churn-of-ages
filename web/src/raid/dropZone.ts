// Where troops may be dropped, as the server's raid rules decide it, so the map can show it
// before a click. The server checks again; this only saves a refused drop.
// No Phaser or React imports so it can be unit tested with plain Node.

export interface DropZoneMap {
  mapWidth: number;
  mapHeight: number;
  dropZoneDepth: number;
  structures: { x: number; y: number; width: number; height: number; destroyed: boolean }[];
}

/** True when (x, y), in tiles, is on the map. */
export function onMap(map: DropZoneMap, x: number, y: number): boolean {
  return x >= 0 && y >= 0 && x <= map.mapWidth && y <= map.mapHeight;
}

/** True when troops may land at (x, y): on the map, near its edge, and not on a standing building. */
export function inDropZone(map: DropZoneMap, x: number, y: number): boolean {
  if (!onMap(map, x, y)) return false;
  const d = map.dropZoneDepth;
  const nearEdge = x < d || y < d || x > map.mapWidth - d || y > map.mapHeight - d;
  if (!nearEdge) return false;
  return !map.structures.some(
    (s) => !s.destroyed && x > s.x && x < s.x + s.width && y > s.y && y < s.y + s.height,
  );
}

/** How many troops one click drops: up to the per-drop limit, and no more than are left. */
export function dropCount(remaining: number, maxDrop: number): number {
  return Math.max(0, Math.min(remaining, maxDrop));
}

/** Whole seconds left in the raid, never below zero. */
export function secondsLeft(endsAtMs: number, nowMs: number): number {
  return Math.max(0, Math.ceil((endsAtMs - nowMs) / 1000));
}

/** m:ss, for the raid timer. */
export function clock(seconds: number): string {
  const s = Math.max(0, Math.floor(seconds));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}
