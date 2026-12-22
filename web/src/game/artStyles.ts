/**
 * The art styles a player can pick from the user menu. Every style draws the same sprites, at the
 * same sizes and anchors, so only the pictures change: never the map, the rules or a tap target.
 *
 * A style shows in the picker once it is ready, meaning it has a drawing for every sprite on the
 * camp map and in raids. Until then it is hidden, and anything a style hasn't drawn falls back to
 * Pattachitra, the game's own style.
 */
export const ART_STYLES = [
  { id: 'pattachitra', name: 'Pattachitra', ready: true },
  { id: 'warli', name: 'Warli', ready: false },
  { id: 'gond', name: 'Gond', ready: false },
  { id: 'mysore', name: 'Mysore painting', ready: false },
] as const;

export type ArtStyleId = (typeof ART_STYLES)[number]['id'];

/** The style every drawing exists in, and the one new players start with. */
export const BASE_ART_STYLE: ArtStyleId = 'pattachitra';

export function isArtStyle(value: unknown): value is ArtStyleId {
  return ART_STYLES.some((s) => s.id === value);
}

/** The styles a player can pick now. */
export function readyArtStyles(): (typeof ART_STYLES)[number][] {
  return ART_STYLES.filter((s) => s.ready);
}

/** Each extra style's drawings by file name, as artStyleFiles.ts lists them. */
export type StyleFiles = Readonly<Record<string, readonly string[]>>;

/** True when a style has its own drawing of this file. Pattachitra has them all. */
export function styleHas(style: ArtStyleId, file: string, files: StyleFiles): boolean {
  return style === BASE_ART_STYLE || (files[style]?.includes(file) ?? false);
}

/**
 * Where a drawing lives under the site's base address, in the given style: that style's folder
 * when it has the drawing, otherwise Pattachitra's.
 */
export function artPath(style: ArtStyleId, file: string, files: StyleFiles): string {
  return `art/${styleHas(style, file, files) ? style : BASE_ART_STYLE}/${file}`;
}
