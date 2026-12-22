import { create } from 'zustand';
import { STYLE_FILES } from './artStyleFiles';
import { BASE_ART_STYLE, artPath, isArtStyle, readyArtStyles, type ArtStyleId } from './artStyles';

/** Where the browser keeps the player's style, so the first screen paints in it at once. */
const STORAGE_KEY = 'churn-of-ages.art-style';

/** A style the player may use now: a known, ready style, or the base style otherwise. */
export function usableStyle(value: unknown): ArtStyleId {
  return isArtStyle(value) && readyArtStyles().some((s) => s.id === value) ? value : BASE_ART_STYLE;
}

function savedStyle(): ArtStyleId {
  try {
    return usableStyle(localStorage.getItem(STORAGE_KEY));
  } catch {
    return BASE_ART_STYLE;
  }
}

interface ArtStyleState {
  style: ArtStyleId;
  /** Switches to a style; anything unknown or not ready yet becomes Pattachitra. */
  setStyle(style: string): void;
}

/**
 * The art style the game draws in now. The camp map redraws when it changes; a raid already
 * under way keeps the style it started in.
 */
export const useArtStyle = create<ArtStyleState>((set) => ({
  style: savedStyle(),
  setStyle(style) {
    const next = usableStyle(style);
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch {
      // Private windows may refuse storage; the style still applies until the page closes.
    }
    set({ style: next });
  },
}));

export function currentArtStyle(): ArtStyleId {
  return useArtStyle.getState().style;
}

/** The address of a drawing in a style (the current one if none is given). */
export function artUrl(file: string, style: ArtStyleId = currentArtStyle()): string {
  return `${import.meta.env.BASE_URL}${artPath(style, file, STYLE_FILES)}`;
}

/** For React: a function that gives a drawing's address in the current style, kept up to date. */
export function useArtUrl(): (file: string) => string {
  const style = useArtStyle((s) => s.style);
  return (file) => artUrl(file, style);
}
