import type { ArtStyleId } from './artStyles';

/** The colours the map paints itself (not the sprites): the sea, the island and its grid. */
export interface MapPalette {
  sea: number;
  /** CSS colour of the sea, for Phaser's background and the sea's name label. */
  seaCss: string;
  wave: number;
  waveAlpha: number;
  ground: number;
  gridLine: number;
  gridAlpha: number;
  /** The island's front-left and front-right edges. */
  cliff: number;
  cliffDark: number;
  outline: number;
  /** CSS colour of the sea's name. */
  labelCss: string;
}

/** Pattachitra: the ocean of milk, sand ground, bold ink outlines. */
const PATTACHITRA: MapPalette = {
  sea: 0xe4ebf0,
  seaCss: '#e4ebf0',
  wave: 0x2b3a67,
  waveAlpha: 0.4,
  ground: 0xe8d2a2,
  gridLine: 0xd8bc84,
  gridAlpha: 0.8,
  cliff: 0xa8743a,
  cliffDark: 0x7f5328,
  outline: 0x1a1410,
  labelCss: '#2b3a67',
};

/** Warli: red-brown earth for the ground, a muddy sea with rice-paste waves, white edges. */
const WARLI: MapPalette = {
  sea: 0xc08a5c,
  seaCss: '#c08a5c',
  wave: 0xf2e2c8,
  waveAlpha: 0.8,
  ground: 0x8e3b1f,
  gridLine: 0x7d3219,
  gridAlpha: 0.9,
  cliff: 0x6b2a14,
  cliffDark: 0x4f1e0e,
  outline: 0xf6eedc,
  labelCss: '#4f1e0e',
};

/** Gond: spring-green earth, a turquoise sea with dark waves, ink outlines and teal cliffs. */
const GOND: MapPalette = {
  sea: 0x86cbc4,
  seaCss: '#86cbc4',
  wave: 0x1d6f6a,
  waveAlpha: 0.7,
  ground: 0xbfd57e,
  gridLine: 0xadc46c,
  gridAlpha: 0.9,
  cliff: 0x2a7f7a,
  cliffDark: 0x1d5f5b,
  outline: 0x1d1a17,
  labelCss: '#20163d',
};

/** Mysore painting: sage ground, a deep green sea with gold waves, maroon-brown cliffs. */
const MYSORE: MapPalette = {
  sea: 0x3f6458,
  seaCss: '#3f6458',
  wave: 0xc8a44e,
  waveAlpha: 0.75,
  ground: 0xaab38c,
  gridLine: 0x98a27a,
  gridAlpha: 0.9,
  cliff: 0x7c4c3b,
  cliffDark: 0x5b3428,
  outline: 0x3a2418,
  labelCss: '#f6df8c',
};

/** Comic book: bright grass ground, a bold blue sea with white wave curls, black ink edges. */
const COMIC: MapPalette | undefined = {
  sea: 0x2aa2df,
  seaCss: '#2aa2df',
  wave: 0xffffff,
  waveAlpha: 0.85,
  ground: 0xcfe28d,
  gridLine: 0xb6cd6c,
  gridAlpha: 0.9,
  cliff: 0xc97a3d,
  cliffDark: 0x8e4b20,
  outline: 0x141414,
  labelCss: '#141414',
};

/**
 * Thangka-inspired: a meadow-green ground, a lapis sea with pale curling waves, blue-green rock
 * cliffs and fine dark-brown edges, with gold for the sea's name.
 */
const THANGKA: MapPalette | undefined = {
  sea: 0x1f4a9a,
  seaCss: '#1f4a9a',
  wave: 0xcfe0f5,
  waveAlpha: 0.7,
  ground: 0x86b47c,
  gridLine: 0x73a26b,
  gridAlpha: 0.9,
  cliff: 0x4f7ea6,
  cliffDark: 0x2e5677,
  outline: 0x2b1d14,
  labelCss: '#f6d873',
};

/** Each style's map colours. A style without its own uses Pattachitra's. */
export const MAP_PALETTES: Partial<Record<ArtStyleId, MapPalette>> = {
  pattachitra: PATTACHITRA,
  warli: WARLI,
  gond: GOND,
  mysore: MYSORE,
  comic: COMIC,
  thangka: THANGKA,
};

export function mapPalette(style: ArtStyleId): MapPalette {
  return MAP_PALETTES[style] ?? PATTACHITRA;
}
