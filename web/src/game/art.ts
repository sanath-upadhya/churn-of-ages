import Phaser from 'phaser';
import { ART, type ArtKey } from './artManifest';

/**
 * Queues every approved drawing (web/public/art, made by tools/art/export.py) for loading.
 * Call from a scene's preload. Each SVG is drawn at its own size, so one image pixel is one
 * map pixel and hit tests can read the texture's alpha directly.
 */
export function loadArt(scene: Phaser.Scene): void {
  const base = import.meta.env.BASE_URL;
  for (const [key, sprite] of Object.entries(ART)) {
    if (scene.textures.exists(key)) continue;
    scene.load.svg(key, `${base}art/${sprite.file}`, { width: sprite.width, height: sprite.height });
  }
}

/** Adds a drawing with its anchor at (x, y): a building's back corner, or a fighter's feet. */
export function placeArt(scene: Phaser.Scene, key: ArtKey, x: number, y: number): Phaser.GameObjects.Image {
  const s = ART[key];
  return scene.add.image(x, y, key).setOrigin(s.anchorX / s.width, s.anchorY / s.height);
}

/** Screen y of the top edge of a drawing placed with its anchor at y. */
export function artTop(key: ArtKey, y: number): number {
  return y - ART[key].anchorY;
}

/** True when the point lands on a painted (not transparent) pixel of the placed drawing. */
export function hitsArt(scene: Phaser.Scene, key: ArtKey, image: Phaser.GameObjects.Image, px: number, py: number): boolean {
  const s = ART[key];
  const lx = Math.floor(px - (image.x - s.anchorX));
  const ly = Math.floor(py - (image.y - s.anchorY));
  if (lx < 0 || ly < 0 || lx >= s.width || ly >= s.height) return false;
  const alpha = scene.textures.getPixelAlpha(lx, ly, key);
  return alpha !== null && alpha > 0;
}
