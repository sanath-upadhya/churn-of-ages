import Phaser from 'phaser';
import { ART, type ArtKey } from './artManifest';
import { artUrl, currentArtStyle } from './artStyleStore';
import type { ArtStyleId } from './artStyles';

/**
 * Queues every approved drawing for loading, in the player's art style (web/public/art/<style>/,
 * falling back to Pattachitra for any drawing the style doesn't have). Call from a scene's
 * preload. Each SVG is drawn at its own size, so one image pixel is one map pixel and hit tests
 * can read the texture's alpha directly. Every style draws a sprite at the same size and anchor.
 */
export function loadArt(scene: Phaser.Scene, style: ArtStyleId = currentArtStyle()): void {
  for (const [key, sprite] of Object.entries(ART)) {
    if (scene.textures.exists(key)) continue;
    scene.load.svg(key, artUrl(sprite.file, style), { width: sprite.width, height: sprite.height });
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
