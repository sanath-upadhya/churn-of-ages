import { useEffect, useRef } from 'react';
import Phaser from 'phaser';
import { CampScene, layoutFor, type SceneCallbacks, type SceneView } from './CampScene';

interface Props extends SceneCallbacks {
  view: SceneView;
}

/** Hosts the Phaser game inside React. Phaser draws; React owns the state. */
export function CampMap({ view, onTileClick, onBuildingClick, onCancelPlacing }: Props) {
  const parentRef = useRef<HTMLDivElement>(null);
  const sceneRef = useRef<CampScene | null>(null);
  // Keep the latest callbacks without recreating the game.
  const callbacksRef = useRef<SceneCallbacks>({ onTileClick, onBuildingClick, onCancelPlacing });
  callbacksRef.current = { onTileClick, onBuildingClick, onCancelPlacing };

  const { mapWidth, mapHeight } = view.camp;
  const { width, height } = layoutFor(view.camp);

  useEffect(() => {
    const scene = new CampScene(
      {
        onTileClick: (x, y) => callbacksRef.current.onTileClick(x, y),
        onBuildingClick: (id) => callbacksRef.current.onBuildingClick(id),
        onCancelPlacing: () => callbacksRef.current.onCancelPlacing(),
      },
      { mapWidth, mapHeight },
    );
    sceneRef.current = scene;
    const game = new Phaser.Game({
      type: Phaser.AUTO,
      parent: parentRef.current!,
      width,
      height,
      backgroundColor: '#e4ebf0',
      scene,
      scale: { mode: Phaser.Scale.FIT, autoCenter: Phaser.Scale.CENTER_HORIZONTALLY },
      banner: false,
    });
    return () => {
      sceneRef.current = null;
      game.destroy(true);
    };
  }, [mapWidth, mapHeight, width, height]);

  useEffect(() => {
    sceneRef.current?.setView(view);
  }, [view]);

  // Give the parent a height from its width, so Phaser's FIT scaling has a box to fill,
  // and keep the whole map on screen on shorter displays.
  return (
    <div
      className="camp-map"
      ref={parentRef}
      style={{
        aspectRatio: `${width} / ${height}`,
        maxWidth: `min(${width}px, calc((100vh - 170px) * ${width / height}))`,
      }}
    />
  );
}
