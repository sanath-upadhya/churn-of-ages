/**
 * The art styles a player can pick from the user menu. Every style draws the same sprites, at the
 * same sizes and anchors, so only the pictures change: never the map, the rules or a tap target.
 *
 * A style is ready once it has a drawing for every sprite on the camp map and in raids. Until then
 * its tile in the picker says "Coming soon" and can't be picked, and anything a style hasn't drawn
 * falls back to Pattachitra, the game's own style.
 *
 * The server keeps its own list of these ids (server/.../settings/ArtStyles.java).
 */
export const ART_STYLES = [
  { id: 'pattachitra', name: 'Pattachitra', ready: true },
  { id: 'warli', name: 'Warli', ready: true },
  { id: 'gond', name: 'Gond', ready: true },
  { id: 'mysore', name: 'Mysore painting', ready: true },

  // Comic book. Its drawings go in web/public/art/comic/. The comic art task turns ready on in its
  // last PR, and touches nothing else in this file, so it can't clash with the Thangka task.
  {
    id: 'comic',
    name: 'Comic book',
    ready: false,
  },

  // Thangka-inspired. Its drawings go in web/public/art/thangka/. The Thangka art task turns ready
  // on in its last PR, and touches nothing else in this file, so it can't clash with the comic task.
  {
    id: 'thangka',
    name: 'Thangka',
    ready: false,
  },
] as const;

export type ArtStyleId = (typeof ART_STYLES)[number]['id'];

/** The style every drawing exists in, and the one new players start with. */
export const BASE_ART_STYLE: ArtStyleId = 'pattachitra';

export function isArtStyle(value: unknown): value is ArtStyleId {
  return ART_STYLES.some((s) => s.id === value);
}

export type ArtStyle = (typeof ART_STYLES)[number];

/** The styles a player can pick now. */
export function readyArtStyles(): ArtStyle[] {
  return ART_STYLES.filter((s) => s.ready);
}

/**
 * The style to draw in for a saved or chosen value: the value itself when it is a known, ready
 * style, otherwise Pattachitra. So a player who saved a style that isn't ready in this version of
 * the game (or one from a newer version) still sees a whole, working camp.
 */
export function usableArtStyle(value: unknown): ArtStyleId {
  return isArtStyle(value) && readyArtStyles().some((s) => s.id === value) ? value : BASE_ART_STYLE;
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
