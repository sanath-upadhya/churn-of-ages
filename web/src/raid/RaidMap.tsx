import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import Phaser from 'phaser';
import { layoutFor } from '../game/CampScene';
import { fitMap, type Size } from '../game/fit';
import { currentArtStyle } from '../game/artStyleStore';
import { mapPalette } from '../game/mapPalette';
import { RaidScene, type RaidSceneCallbacks, type RaidSceneView } from './RaidScene';

/** Width of the map frame's ink border on each side (see .camp-map in styles.css). */
const BORDER = 3;

interface Props extends RaidSceneCallbacks {
  view: RaidSceneView;
}

/**
 * Hosts the raid's Phaser scene inside React, fitted to the space it is given like the camp map.
 */
export function RaidMap({ view, onGroundClick, onCancel }: Props) {
  const spaceRef = useRef<HTMLDivElement>(null);
  const canvasParentRef = useRef<HTMLDivElement>(null);
  const gameRef = useRef<Phaser.Game | null>(null);
  const sceneRef = useRef<RaidScene | null>(null);
  const callbacksRef = useRef<RaidSceneCallbacks>({ onGroundClick, onCancel });
  callbacksRef.current = { onGroundClick, onCancel };

  const { mapWidth, mapHeight } = view.raid;
  const { width, height } = layoutFor({ mapWidth, mapHeight });
  const [size, setSize] = useState<Size | null>(null);
  const zoom = size ? size.width / width : 1;
  const zoomRef = useRef(zoom);
  zoomRef.current = zoom;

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
    const scene = new RaidScene(
      {
        onGroundClick: (x, y) => callbacksRef.current.onGroundClick(x, y),
        onCancel: () => callbacksRef.current.onCancel(),
      },
      { mapWidth, mapHeight },
    );
    sceneRef.current = scene;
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

  useEffect(() => {
    gameRef.current?.scale.setZoom(zoom);
  }, [zoom]);

  useEffect(() => {
    sceneRef.current?.setView(view);
  }, [view]);

  return (
    <div className="camp-map-space" ref={spaceRef}>
      <div className="camp-map raid-map" style={size ? undefined : { visibility: 'hidden' }}>
        <div
          className="camp-map-canvas"
          ref={canvasParentRef}
          style={{ width: size?.width ?? width, height: size?.height ?? height }}
        />
      </div>
    </div>
  );
}
