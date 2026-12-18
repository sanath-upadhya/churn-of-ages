import Phaser from 'phaser';
import type { BuildingSpecView, BuildingType, BuildingView, CampView } from '../types';
import { fits } from '../rules';
import { formatDuration } from '../time';
import {
  boxOutline,
  campLayout,
  depthOrder,
  footprint,
  gridToScreen,
  pointInPolygon,
  tileAt,
  type CampLayout,
  type IsoGrid,
  type LayoutOptions,
  type Point,
} from './iso';

/**
 * Size of the tilted 2.5D map: each tile is a diamond tileW wide and tileH tall, with room
 * above for tall buildings at the back and below for the edge of the ground.
 */
export const LAYOUT_OPTIONS: LayoutOptions = { tileW: 56, tileH: 28, top: 104, bottom: 44, side: 28 };

export function layoutFor(camp: { mapWidth: number; mapHeight: number }): CampLayout {
  return campLayout(camp.mapWidth, camp.mapHeight, LAYOUT_OPTIONS);
}

/** How far the ground's edge drops below the camp, so the camp reads as a raised island. */
const GROUND_DEPTH = 16;

/** Wall height of each building in pixels. Placeholder numbers, picked to read at a glance. */
export const HEIGHT: Record<BuildingType, number> = {
  SABHA: 60,
  FIELDS: 6,
  TIMBER_YARD: 22,
  BARRACKS: 38,
  WALL: 18,
  ROPE_POST: 20,
  ALTAR: 14,
};
/** Height of a building whose first build hasn't finished. */
export const SCAFFOLD_HEIGHT = 8;

// Pattachitra-inspired placeholder palette: bold ink outlines, flat red, ochre, indigo and cream.
export const INK = 0x1a1410;
export const CREAM = 0xf3e7cf;
export const SAND = 0xe8d2a2;
export const SAND_LINE = 0xd8bc84;
export const MILK = 0xe4ebf0;
export const INDIGO = 0x2b3a67;
export const RED = 0xb3261e;
export const OCHRE = 0xd99a2b;
export const EARTH = 0xa8743a;
export const EARTH_DARK = 0x7f5328;

const STYLE: Record<BuildingType, { fill: number; accent: number }> = {
  SABHA: { fill: RED, accent: OCHRE },
  FIELDS: { fill: 0x5d8a3c, accent: OCHRE },
  TIMBER_YARD: { fill: 0x7a4a24, accent: CREAM },
  BARRACKS: { fill: INDIGO, accent: RED },
  WALL: { fill: 0x9c6b2f, accent: CREAM },
  ROPE_POST: { fill: OCHRE, accent: INDIGO },
  ALTAR: { fill: CREAM, accent: OCHRE },
};

export interface SceneCallbacks {
  onTileClick(x: number, y: number): void;
  onBuildingClick(id: string | null): void;
  onCancelPlacing(): void;
}

export interface SceneView {
  camp: CampView;
  specs: Map<BuildingType, BuildingSpecView>;
  nowMs: number;
  selectedId: string | null;
  placing: BuildingSpecView | null;
}

/** Multiplies a colour's red, green and blue by f, for the shaded sides of a building. */
export function shade(color: number, f: number): number {
  const r = Math.round(((color >> 16) & 0xff) * f);
  const g = Math.round(((color >> 8) & 0xff) * f);
  const b = Math.round((color & 0xff) * f);
  return (r << 16) | (g << 8) | b;
}

/** A building to paint: what it is, where it stands and its finished level (0 while first being built). */
export interface Paintable {
  type: BuildingType;
  x: number;
  y: number;
  level: number;
}

/**
 * Paints one building as a flat-coloured box with its motif and ink outline, on the given
 * graphics. Shared by the camp map and the raid map. Returns the points callers draw labels,
 * bars and highlights from.
 */
export function paintBuilding(
  g: Phaser.GameObjects.Graphics,
  grid: IsoGrid,
  b: Paintable,
  width: number,
  depth: number,
  height: number,
): { base: ReturnType<typeof footprint>; top: Point[]; onRoof: (u: number, v: number) => Point } {
  const style = STYLE[b.type];
  const unfinished = b.level === 0;
  // Leave a little ground showing between neighbours.
  const inset = b.type === 'WALL' ? 0.06 : 0.1;
  const x = b.x + inset;
  const y = b.y + inset;
  const w = width - inset * 2;
  const h = depth - inset * 2;
  const base = footprint(grid, x, y, w, h);
  const roof = footprint(grid, x, y, w, h, height);
  // A point on the roof, from (0, 0) at its back corner to (1, 1) at its front corner.
  const onRoof = (u: number, v: number): Point => {
    const p = gridToScreen(grid, x + u * w, y + v * h);
    return { x: p.x, y: p.y - height };
  };

  // A soft shadow cast down and to the right.
  g.fillStyle(INK, 0.2).fillPoints(
    [base.top, base.right, base.bottom, base.left].map((p) => ({ x: p.x + 7, y: p.y + 2 })),
    true,
  );

  const roofColor = unfinished ? CREAM : style.fill;
  const leftFace = [roof.left, roof.bottom, base.bottom, base.left];
  const rightFace = [roof.bottom, roof.right, base.right, base.bottom];
  const top = [roof.top, roof.right, roof.bottom, roof.left];
  g.fillStyle(shade(roofColor, 0.8)).fillPoints(leftFace, true);
  g.fillStyle(shade(roofColor, 0.62)).fillPoints(rightFace, true);
  g.fillStyle(roofColor).fillPoints(top, true);

  if (unfinished) {
    paintScaffold(g, onRoof, style.fill);
  } else {
    paintMotif(g, { type: b.type, height }, onRoof, base, roof, style.accent);
  }

  g.lineStyle(3, INK);
  g.strokePoints(leftFace, true);
  g.strokePoints(rightFace, true);
  g.strokePoints(top, true);
  if (b.type !== 'WALL') {
    // The cream inner border of a painted panel.
    const inner = [onRoof(0.12, 0.12), onRoof(0.88, 0.12), onRoof(0.88, 0.88), onRoof(0.12, 0.88)];
    g.lineStyle(2, CREAM, unfinished ? 0.4 : 0.9).strokePoints(inner, true);
  }
  return { base, top, onRoof };
}

/** Paints the ocean of milk and the raised camp ground, with its tile grid and the sea's name. */
export function paintBackdrop(
  scene: Phaser.Scene,
  layout: CampLayout,
  map: { mapWidth: number; mapHeight: number },
  label = 'Kshira Sagara',
): void {
  const { width, height } = layout;
  const grid = layout.grid;
  const g = scene.add.graphics();

  // Kshira Sagara, the ocean of milk, all around the camp.
  g.fillStyle(MILK).fillRect(0, 0, width, height);
  g.lineStyle(2, INDIGO, 0.4);
  for (let row = 0; row * 18 < height + 18; row++) {
    const y = 14 + row * 18;
    const offset = row % 2 === 0 ? 0 : 14;
    for (let x = -28 + offset; x < width + 28; x += 28) {
      g.beginPath();
      g.arc(x, y, 12, Math.PI, 0, false);
      g.strokePath();
    }
  }

  // The camp ground: a raised diamond with its two front edges showing as earth.
  const mapW = map.mapWidth;
  const mapH = map.mapHeight;
  const edge = footprint(grid, 0, 0, mapW, mapH);
  const drop = (p: Point): Point => ({ x: p.x, y: p.y + GROUND_DEPTH });
  g.fillStyle(EARTH).fillPoints([edge.left, edge.bottom, drop(edge.bottom), drop(edge.left)], true);
  g.fillStyle(EARTH_DARK).fillPoints([edge.bottom, edge.right, drop(edge.right), drop(edge.bottom)], true);
  g.fillStyle(SAND).fillPoints([edge.top, edge.right, edge.bottom, edge.left], true);

  // A faint tile grid.
  g.lineStyle(1, SAND_LINE, 0.8);
  for (let x = 1; x < mapW; x++) {
    const a = gridToScreen(grid, x, 0);
    const b = gridToScreen(grid, x, mapH);
    g.lineBetween(a.x, a.y, b.x, b.y);
  }
  for (let y = 1; y < mapH; y++) {
    const a = gridToScreen(grid, 0, y);
    const b = gridToScreen(grid, mapW, y);
    g.lineBetween(a.x, a.y, b.x, b.y);
  }

  // Bold ink outline round the island, as in the painted style.
  g.lineStyle(3, INK);
  g.strokePoints([edge.top, edge.right, drop(edge.right), drop(edge.bottom), drop(edge.left), edge.left], true);
  g.lineStyle(2, INK).strokePoints([edge.left, edge.bottom, edge.right], false);

  scene.add
    .text(16, 10, label, {
      fontFamily: '"Yatra One", serif',
      fontSize: '22px',
      color: '#2b3a67',
      backgroundColor: '#e4ebf0',
      padding: { x: 6, y: 0 },
    })
    .setDepth(1);
}

/** A building whose first build hasn't finished: a low cream platform with hatching. */
function paintScaffold(g: Phaser.GameObjects.Graphics, onRoof: (u: number, v: number) => Point, color: number): void {
  g.lineStyle(2, color, 0.55);
  for (let t = 0.1; t < 1; t += 0.15) {
    const a = onRoof(t, 0.04);
    const b = onRoof(t, 0.96);
    g.lineBetween(a.x, a.y, b.x, b.y);
  }
}

/** Simple flat motifs so each building reads at a glance until real art arrives. */
function paintMotif(
  g: Phaser.GameObjects.Graphics,
  box: { type: BuildingType; height: number },
  onRoof: (u: number, v: number) => Point,
  base: ReturnType<typeof footprint>,
  roof: ReturnType<typeof footprint>,
  accent: number,
): void {
  const width = roof.right.x - roof.left.x;
  const c = onRoof(0.5, 0.5);
  g.fillStyle(accent);
  g.lineStyle(2, INK);
  switch (box.type) {
    case 'SABHA': {
      // A temple spire rising from the roof.
      const half = width * 0.16;
      g.fillTriangle(c.x, c.y - 44, c.x - half, c.y + 2, c.x + half, c.y + 2);
      g.strokeTriangle(c.x, c.y - 44, c.x - half, c.y + 2, c.x + half, c.y + 2);
      g.fillStyle(RED).fillCircle(c.x, c.y - 46, 4).strokeCircle(c.x, c.y - 46, 4);
      // A painted band round the plinth.
      const band = box.height * 0.3;
      g.lineStyle(3, accent);
      g.lineBetween(base.left.x, base.left.y - band, base.bottom.x, base.bottom.y - band);
      g.lineBetween(base.bottom.x, base.bottom.y - band, base.right.x, base.right.y - band);
      break;
    }
    case 'FIELDS': {
      // Furrows of grain across the field.
      g.lineStyle(3, accent, 0.9);
      for (let v = 0.22; v < 0.85; v += 0.14) {
        const a = onRoof(0.12, v);
        const b = onRoof(0.88, v);
        g.lineBetween(a.x, a.y, b.x, b.y);
      }
      break;
    }
    case 'TIMBER_YARD': {
      // A stack of log ends.
      for (let i = 0; i < 3; i++) {
        const p = onRoof(0.5 + (i - 1) * 0.2, 0.5 - (i - 1) * 0.2);
        g.fillCircle(p.x, p.y - 7, 6).strokeCircle(p.x, p.y - 7, 6);
      }
      break;
    }
    case 'BARRACKS': {
      // A pennant on a pole.
      const p = onRoof(0.3, 0.3);
      g.lineStyle(3, INK).lineBetween(p.x, p.y, p.x, p.y - 30);
      g.fillTriangle(p.x, p.y - 30, p.x + 24, p.y - 24, p.x, p.y - 17);
      g.lineStyle(2, INK).strokeTriangle(p.x, p.y - 30, p.x + 24, p.y - 24, p.x, p.y - 17);
      break;
    }
    case 'WALL': {
      // A line of mortar along both sides.
      const mid = box.height / 2;
      g.lineStyle(1, accent, 0.7);
      g.lineBetween(base.left.x, base.left.y - mid, base.bottom.x, base.bottom.y - mid);
      g.lineBetween(base.bottom.x, base.bottom.y - mid, base.right.x, base.right.y - mid);
      break;
    }
    case 'ROPE_POST': {
      // A post with coils of Vasuki's rope beside it.
      const coil = onRoof(0.32, 0.62);
      g.lineStyle(3, accent);
      for (let i = 0; i < 3; i++) g.strokeEllipse(coil.x, coil.y, 26 - i * 7, 13 - i * 3.5);
      const post = onRoof(0.62, 0.34);
      g.lineStyle(7, INK).lineBetween(post.x, post.y, post.x, post.y - 26);
      g.lineStyle(4, accent).lineBetween(post.x, post.y - 1, post.x, post.y - 25);
      break;
    }
    case 'ALTAR': {
      // A stone plinth with the ward glowing over it: a ring of ochre round a milk-white light.
      g.lineStyle(3, accent);
      g.strokeEllipse(c.x, c.y - 4, width * 0.62, width * 0.31);
      g.fillStyle(MILK).fillCircle(c.x, c.y - 22, 11).lineStyle(2, INK).strokeCircle(c.x, c.y - 22, 11);
      g.lineStyle(2, accent, 0.8).strokeCircle(c.x, c.y - 22, 17);
      break;
    }
  }
}


/** A building's drawn box: where it stands and how tall it is. */
interface Box {
  building: BuildingView;
  spec: BuildingSpecView;
  height: number;
}

/**
 * Draws the camp map as a tilted 2.5D view: square tiles become diamonds and each building is
 * a flat-coloured box showing its roof and the two sides that face the viewer. It only shows
 * state and reports clicks; React sends the commands and the server decides what happens.
 */
export class CampScene extends Phaser.Scene {
  private view: SceneView | null = null;
  private readonly layout: CampLayout;
  private readonly grid: IsoGrid;
  private layer?: Phaser.GameObjects.Container;
  private labels?: Phaser.GameObjects.Container;
  private ghost?: Phaser.GameObjects.Graphics;
  private hover: { x: number; y: number } | null = null;
  /** Buildings in drawing order, back to front, as last drawn. */
  private drawn: Box[] = [];

  constructor(
    private readonly callbacks: SceneCallbacks,
    private readonly map: { mapWidth: number; mapHeight: number },
  ) {
    super('camp');
    this.layout = layoutFor(map);
    this.grid = this.layout.grid;
  }

  create(): void {
    paintBackdrop(this, this.layout, this.map);
    this.layer = this.add.container(0, 0);
    this.ghost = this.add.graphics();
    this.labels = this.add.container(0, 0);

    this.input.on('pointermove', (pointer: Phaser.Input.Pointer) => {
      this.hover = this.groundTile(pointer.worldX, pointer.worldY);
      this.drawGhost();
    });
    this.input.on('pointerout', () => {
      this.hover = null;
      this.drawGhost();
    });
    this.input.on('pointerdown', (pointer: Phaser.Input.Pointer) => {
      if (pointer.rightButtonDown()) {
        this.callbacks.onCancelPlacing();
        return;
      }
      if (!this.view) return;
      if (this.view.placing) {
        const tile = this.groundTile(pointer.worldX, pointer.worldY);
        if (tile) this.callbacks.onTileClick(tile.x, tile.y);
      } else {
        this.callbacks.onBuildingClick(this.buildingAtPoint(pointer.worldX, pointer.worldY)?.id ?? null);
      }
    });
    this.input.keyboard?.on('keydown-ESC', () => this.callbacks.onCancelPlacing());
    this.game.canvas.addEventListener('contextmenu', (e) => e.preventDefault());

    this.redraw();
  }

  setView(view: SceneView): void {
    this.view = view;
    this.redraw();
  }

  private redraw(): void {
    if (!this.layer || !this.labels || !this.view) return;
    const view = this.view;
    this.layer.removeAll(true);
    this.labels.removeAll(true);

    const boxes: Box[] = view.camp.buildings.map((building) => ({
      building,
      spec: view.specs.get(building.type)!,
      height: building.level === 0 ? SCAFFOLD_HEIGHT : HEIGHT[building.type],
    }));
    const order = depthOrder(
      boxes.map((b) => ({ x: b.building.x, y: b.building.y, w: b.spec.width, h: b.spec.height })),
    );
    this.drawn = order.map((i) => boxes[i]);
    for (const box of this.drawn) this.drawBuilding(box);
    this.drawGhost();
  }

  private drawBuilding(box: Box): void {
    const view = this.view!;
    const { building: b, spec, height } = box;
    const g = this.add.graphics();
    this.layer!.add(g);

    const underway = b.upgradeFinishesAt !== null;
    const unfinished = b.level === 0;
    const { base, top, onRoof } = paintBuilding(g, this.grid, b, spec.width, spec.height, height);

    if (b.id === view.selectedId) {
      const ground = footprint(this.grid, b.x, b.y, spec.width, spec.height);
      g.lineStyle(4, RED);
      g.strokePoints([ground.top, ground.right, ground.bottom, ground.left], true);
      g.strokePoints(top, true);
    }

    // Name and level above the roof, kept on top of every building so none is hidden.
    const centre = onRoof(0.5, 0.5);
    const labelY = centre.y - (b.type === 'SABHA' && !unfinished ? 36 : 10);
    if (b.type !== 'WALL') {
      const label = unfinished ? spec.name : `${spec.name} ${b.level}`;
      const text = this.add
        .text(centre.x, labelY, label, {
          fontFamily: '"Source Sans 3", sans-serif',
          fontSize: spec.width >= 3 ? '15px' : '13px',
          fontStyle: 'bold',
          color: '#f3e7cf',
          stroke: '#1a1410',
          strokeThickness: 4,
          align: 'center',
          wordWrap: { width: Math.max(base.right.x - base.left.x - 8, 60) },
        })
        .setOrigin(0.5, 1);
      this.labels!.add(text);
    } else if (!unfinished) {
      // Wall level as dots along its right side.
      for (let i = 0; i < b.level; i++) {
        const t = (i + 1) / (b.level + 1);
        const px = base.bottom.x + (base.right.x - base.bottom.x) * t;
        const py = base.bottom.y + (base.right.y - base.bottom.y) * t - height / 2;
        g.fillStyle(CREAM).fillCircle(px, py, 2.5);
      }
    }

    if (underway) {
      this.drawTimer(b, spec, centre.x, b.type === 'WALL' ? centre.y - 6 : labelY + 4, base.right.x - base.left.x);
    }
  }

  /** Countdown and progress bar for a building under construction, drawn above everything. */
  private drawTimer(b: BuildingView, spec: BuildingSpecView, cx: number, barY: number, footprintWidth: number): void {
    const view = this.view!;
    const finishesAt = Date.parse(b.upgradeFinishesAt!);
    const total = spec.levels[b.level]?.buildSeconds ?? 1;
    const left = Math.max(0, (finishesAt - view.nowMs) / 1000);
    const done = total <= 0 ? 1 : Math.min(1, 1 - left / total);

    const g = this.add.graphics();
    this.labels!.add(g);
    const barW = Math.max(footprintWidth * 0.55, 28);
    const barX = cx - barW / 2;
    g.fillStyle(INK).fillRect(barX - 1, barY - 1, barW + 2, 8);
    g.fillStyle(CREAM).fillRect(barX, barY, barW, 6);
    g.fillStyle(OCHRE).fillRect(barX, barY, barW * done, 6);

    if (b.type !== 'WALL') {
      const text = this.add
        .text(cx, barY + 10, left > 0 ? formatDuration(left) : 'Finishing', {
          fontFamily: '"Source Sans 3", sans-serif',
          fontSize: '12px',
          fontStyle: 'bold',
          color: '#1a1410',
          backgroundColor: '#f3e7cf',
          padding: { x: 4, y: 1 },
        })
        .setOrigin(0.5, 0);
      this.labels!.add(text);
    }
  }

  private drawGhost(): void {
    if (!this.ghost) return;
    this.ghost.clear();
    const view = this.view;
    if (!view?.placing || !this.hover) return;
    const spec = view.placing;
    const ok = fits(view.camp, view.specs, spec, this.hover.x, this.hover.y);
    const color = ok ? 0x2f7d32 : RED;
    const f = footprint(this.grid, this.hover.x, this.hover.y, spec.width, spec.height);
    const points = [f.top, f.right, f.bottom, f.left];
    this.ghost.fillStyle(color, 0.3).fillPoints(points, true);
    this.ghost.lineStyle(3, color).strokePoints(points, true);
  }

  /** The ground tile under a screen point, used for placing. */
  private groundTile(px: number, py: number): { x: number; y: number } | null {
    return tileAt(this.grid, px, py, this.map.mapWidth, this.map.mapHeight);
  }

  /**
   * The building under a screen point. A tall building covers tiles behind it on screen, so
   * this tests each building's drawn outline, nearest first, before falling back to the
   * building standing on the ground tile under the point.
   */
  private buildingAtPoint(px: number, py: number): BuildingView | undefined {
    const point = { x: px, y: py };
    for (let i = this.drawn.length - 1; i >= 0; i--) {
      const { building: b, spec, height } = this.drawn[i];
      if (pointInPolygon(point, boxOutline(this.grid, b.x, b.y, spec.width, spec.height, height))) return b;
    }
    const tile = this.groundTile(px, py);
    if (!tile) return undefined;
    return this.drawn.find(({ building: b, spec }) => {
      return tile.x >= b.x && tile.x < b.x + spec.width && tile.y >= b.y && tile.y < b.y + spec.height;
    })?.building;
  }
}
