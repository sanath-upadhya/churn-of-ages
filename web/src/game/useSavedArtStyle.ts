import { useEffect } from 'react';
import { api } from '../api';
import { useArtStyle } from './artStyleStore';

/**
 * Once the player is signed in, takes the art style saved on their account, so a choice made on
 * one computer follows them to another. Until it arrives the game uses the style this browser
 * last used. A style this version of the game can't show yet falls back to Pattachitra.
 */
export function useSavedArtStyle(): void {
  useEffect(() => {
    let live = true;
    api
      .settings()
      .then((s) => {
        if (live) useArtStyle.getState().setStyle(s.artStyle);
      })
      .catch(() => {
        // Offline or the server is restarting: keep the style this browser remembers.
      });
    return () => {
      live = false;
    };
  }, []);
}
