import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import Phaser from 'phaser';
import { CampScene, layoutFor, type SceneCallbacks, type SceneView } from './CampScene';
import { fitMap, type Size } from './fit';
import { currentArtStyle } from './artStyleStore';
import { mapPalette } from './mapPalette';

/** Width of the map frame's ink border on each side (see .camp-map in styles.css). */
const BORDER = 3;

interface Props extends SceneCallbacks {
  view: SceneView;
}

/**
 * Hosts the Phaser game inside React. Phaser draws; React owns the state.
 *
 * The map fills the space it is given (beside the Build panel, under the churn meter) and
 * keeps its shape, so the whole island shows at normal browser zoom. It is sized again
 * whenever that space changes, for example when the window is resized.
 */
export function CampMap({ view, onTileClick, onWallRun, onBuildingClick, onCancelPlacing }: Props) {
  const spaceRef = useRef<HTMLDivElement>(null);
  const canvasParentRef = useRef<HTMLDivElement>(null);
  const gameRef = useRef<Phaser.Game | null>(null);
  const sceneRef = useRef<CampScene | null>(null);
  // Keep the latest callbacks without recreating the game.
  const callbacksRef = useRef<SceneCallbacks>({ onTileClick, onWallRun, onBuildingClick, onCancelPlacing });
  callbacksRef.current = { onTileClick, onWallRun, onBuildingClick, onCancelPlacing };

  const { mapWidth, mapHeight } = view.camp;
  const { width, height } = layoutFor(view.camp);
  const [size, setSize] = useState<Size | null>(null);
  const zoom = size ? size.width / width : 1;
  const zoomRef = useRef(zoom);
  zoomRef.current = zoom;

  // Measure the space before the first paint, then follow it as it changes.
  useLayoutEffect(() => {
    const space = spaceRef.current;
    if (!space) return;
    const measure = (available: Size) => {
      const room = { width: available.width - 2 * BORDER, height: available.height - 2 * BORDER };
      const next = fitMap(room, { width, height });
      setSize((old) => (old && old.width === next.width && old.height === next.height ? old : next));
    };
    measure({ width: space.clientWidth, height: space.clientHeight });
    let frame = 0;
    const observer = new ResizeObserver(([entry]) => {
      measure({ width: entry.contentRect.width, height: entry.contentRect.height });
      // The canvas may have moved on the page (say the churn meter appeared above it) even
      // when its size didn't change. Phaser maps clicks from where it last saw the canvas,
      // so have it look again once the layout has settled.
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(() => gameRef.current?.scale.refresh());
    });
    observer.observe(space);
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
    };
  }, [width, height]);

  useEffect(() => {
    const scene = new CampScene(
      {
        onTileClick: (x, y) => callbacksRef.current.onTileClick(x, y),
        onWallRun: (from, to) => callbacksRef.current.onWallRun(from, to),
        onBuildingClick: (id) => callbacksRef.current.onBuildingClick(id),
        onCancelPlacing: () => callbacksRef.current.onCancelPlacing(),
      },
      { mapWidth, mapHeight },
    );
    sceneRef.current = scene;
    // Phaser draws at the map's full size and its zoom shrinks the canvas on screen to the
    // fitted size. Phaser scales pointer positions back, so clicks still land on the right tile.
    const game = new Phaser.Game({
      type: Phaser.AUTO,
      parent: canvasParentRef.current!,
      width,
      height,
      backgroundColor: mapPalette(currentArtStyle()).seaCss,
      scene,
      scale: { mode: Phaser.Scale.NONE, zoom: zoomRef.current },
      banner: false,
    });
    gameRef.current = game;
    return () => {
      sceneRef.current = null;
      gameRef.current = null;
      game.destroy(true);
    };
  }, [mapWidth, mapHeight, width, height]);

  // Resize the canvas whenever the fitted size changes (setZoom also re-measures its position).
  useEffect(() => {
    gameRef.current?.scale.setZoom(zoom);
  }, [zoom]);

  useEffect(() => {
    sceneRef.current?.setView(view);
  }, [view]);

  return (
    <div className="camp-map-space" ref={spaceRef}>
      <div className="camp-map" style={size ? undefined : { visibility: 'hidden' }}>
        <div
          className="camp-map-canvas"
          ref={canvasParentRef}
          style={{ width: size?.width ?? width, height: size?.height ?? height }}
        />
      </div>
    </div>
  );
}
