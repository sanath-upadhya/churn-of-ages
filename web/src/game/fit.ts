// Sizing the camp map to the space it is given. No Phaser or React imports, so it can be
// unit tested with plain Node.

export interface Size {
  width: number;
  height: number;
}

/** Never draw the map smaller than this share of its full size, however small the window. */
export const MIN_SCALE = 0.35;

/**
 * The largest size, keeping the map's shape, that fits inside the available space. The map is
 * never stretched past its full size (it would turn blurry), and never shrunk below MIN_SCALE.
 */
export function fitMap(available: Size, map: Size): Size {
  if (map.width <= 0 || map.height <= 0) return { width: 0, height: 0 };
  const room = Math.min(available.width / map.width, available.height / map.height);
  const scale = Math.min(1, Math.max(MIN_SCALE, Number.isFinite(room) ? room : 1));
  return { width: Math.floor(map.width * scale), height: Math.floor(map.height * scale) };
}
