import Phaser from 'phaser';
import type { BuildingSpecView, BuildingType, BuildingView, CampView } from '../types';
import { fits, fitsMoved, runFits, runTiles, type Tile } from '../rules';
import { treasureSpot } from '../walls';
import { formatDuration } from '../time';
import { artTop, hitsArt, loadArt, placeArt } from './art';
import { currentArtStyle } from './artStyleStore';
import { mapPalette, type MapPalette } from './mapPalette';
import { buildingArt, onPoison, poisonArt, poisonTiles, wallTiles, type Faction } from './artKeys';
import { ROPE_PLAQUE, type ArtKey } from './artManifest';
import { builderAnimation, builderSpot, buildingAnimation, frameAt, secondBuilderSites, type Animation } from './animation';
import {
  campLayout,
  depthOrder,
  footprint,
  gridToScreen,
  tileAt,
  type CampLayout,
  type IsoGrid,
  type LayoutOptions,
  type Point,
} from './iso';

/**
 * Size of the tilted 2.5D map: each tile is a diamond tileW wide and tileH tall, with room
 * above for tall buildings at the back (the Sabha's tower and its name) and below for the edge
 * of the ground.
 */
export const LAYOUT_OPTIONS: LayoutOptions = { tileW: 56, tileH: 28, top: 150, bottom: 44, side: 28 };

export function layoutFor(camp: { mapWidth: number; mapHeight: number }): CampLayout {
  return campLayout(camp.mapWidth, camp.mapHeight, LAYOUT_OPTIONS);
}

/** How far the ground's edge drops below the camp, so the camp reads as a raised island. */
const GROUND_DEPTH = 16;


// Pattachitra-inspired placeholder palette: bold ink outlines, flat red, ochre, indigo and cream.
export const INK = 0x1a1410;
export const CREAM = 0xf3e7cf;
export const INDIGO = 0x2b3a67;
export const RED = 0xb3261e;
export const OCHRE = 0xd99a2b;


export interface SceneCallbacks {
  onTileClick(x: number, y: number): void;
  /** A run of walls dragged from one tile to another while placing walls. */
  onWallRun(from: Tile, to: Tile): void;
  onBuildingClick(id: string | null): void;
  onCancelPlacing(): void;
}

/** How many workers are on the player's rope shift now, out of the rope post's slots. */
export interface RopeShiftView {
  workers: number;
  slots: number;
}

export interface SceneView {
  camp: CampView;
  specs: Map<BuildingType, BuildingSpecView>;
  nowMs: number;
  selectedId: string | null;
  placing: BuildingSpecView | null;
  /** Picking a poisoned tile to cleanse: clicks pick a tile, not a building. */
  picking?: boolean;
  /** A building picked up to move: clicks pick where it goes. */
  moving?: BuildingView | null;
  /** Null until the churn state has loaded. */
  ropeShift: RopeShiftView | null;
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

/** A building's approved drawing, placed on the map. */
export interface PlacedBuilding {
  key: ArtKey;
  image: Phaser.GameObjects.Image;
  /** The building's footprint on the ground. */
  ground: ReturnType<typeof footprint>;
  /** Screen point of the footprint's back corner, where the drawing is anchored. */
  anchor: Point;
  /** Screen y of the drawing's top edge, for names, timers and health bars above it. */
  top: number;
  /** Screen x of the footprint's centre. */
  centreX: number;
}

/**
 * Places one building's drawing (scaffolding while its first build runs) on the layer, with a
 * soft shadow under it. Shared by the camp map and the raid map. `walls` holds the tiles with
 * walls, so each wall joins its neighbours. `faction` is the side whose camp it is, which picks
 * the deva or asura drawings.
 */
export function placeBuilding(
  scene: Phaser.Scene,
  layer: Phaser.GameObjects.Container,
  grid: IsoGrid,
  b: Paintable,
  width: number,
  depth: number,
  walls: Set<string>,
  faction: Faction = 'DEVA',
  blessed = false,
): PlacedBuilding {
  const key = buildingArt(b, { width, height: depth }, walls, faction, blessed);
  const anchor = gridToScreen(grid, b.x, b.y);
  const ground = footprint(grid, b.x, b.y, width, depth);
  // A soft shadow cast down and to the right.
  const shadow = scene.add.graphics();
  shadow.fillStyle(INK, 0.18).fillPoints(
    [ground.top, ground.right, ground.bottom, ground.left].map((p) => ({ x: p.x + 6, y: p.y + 2 })),
    true,
  );
  layer.add(shadow);
  const image = placeArt(scene, key, anchor.x, anchor.y);
  layer.add(image);
  return { key, image, ground, anchor, top: artTop(key, anchor.y), centreX: (ground.left.x + ground.right.x) / 2 };
}

/** Horizontal distance between wave crests; the wave pattern repeats every WAVE_SPACING pixels. */
export const WAVE_SPACING = 28;

/** The sea's two sets of wave rows, which a scene can set drifting in opposite directions. */
export interface SeaWaves {
  even: Phaser.GameObjects.Graphics;
  odd: Phaser.GameObjects.Graphics;
}

/** What paintBackdrop drew that a scene may change later: the sea's waves and the corner label. */
export interface Backdrop extends SeaWaves {
  label: Phaser.GameObjects.Text;
}

/**
 * Paints the ocean of milk and the raised camp ground, with its tile grid and the sea's name.
 * The wave rows are drawn wider than the map on both sides, so moving them by up to one
 * WAVE_SPACING either way never shows a gap.
 */
export function paintBackdrop(
  scene: Phaser.Scene,
  layout: CampLayout,
  map: { mapWidth: number; mapHeight: number },
  label = 'Kshira Sagara',
  palette: MapPalette = mapPalette(currentArtStyle()),
): Backdrop {
  const { width, height } = layout;
  const grid = layout.grid;

  // Kshira Sagara, the ocean of milk, all around the camp.
  scene.add.graphics().fillStyle(palette.sea).fillRect(0, 0, width, height);
  const waves: SeaWaves = { even: scene.add.graphics(), odd: scene.add.graphics() };
  for (let row = 0; row * 18 < height + 18; row++) {
    const w = row % 2 === 0 ? waves.even : waves.odd;
    const y = 14 + row * 18;
    const offset = row % 2 === 0 ? 0 : 14;
    w.lineStyle(2, palette.wave, palette.waveAlpha);
    for (let x = -2 * WAVE_SPACING + offset; x < width + 2 * WAVE_SPACING; x += WAVE_SPACING) {
      w.beginPath();
      w.arc(x, y, 12, Math.PI, 0, false);
      w.strokePath();
    }
  }
  const g = scene.add.graphics();

  // The camp ground: a raised diamond with its two front edges showing as earth.
  const mapW = map.mapWidth;
  const mapH = map.mapHeight;
  const edge = footprint(grid, 0, 0, mapW, mapH);
  const drop = (p: Point): Point => ({ x: p.x, y: p.y + GROUND_DEPTH });
  g.fillStyle(palette.cliff).fillPoints([edge.left, edge.bottom, drop(edge.bottom), drop(edge.left)], true);
  g.fillStyle(palette.cliffDark).fillPoints([edge.bottom, edge.right, drop(edge.right), drop(edge.bottom)], true);
  g.fillStyle(palette.ground).fillPoints([edge.top, edge.right, edge.bottom, edge.left], true);

  // A faint tile grid.
  g.lineStyle(1, palette.gridLine, palette.gridAlpha);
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
  g.lineStyle(3, palette.outline);
  g.strokePoints([edge.top, edge.right, drop(edge.right), drop(edge.bottom), drop(edge.left), edge.left], true);
  g.lineStyle(2, palette.outline).strokePoints([edge.left, edge.bottom, edge.right], false);

  const name = scene.add
    .text(16, 10, label, {
      fontFamily: '"Yatra One", serif',
      fontSize: '22px',
      color: palette.labelCss,
      backgroundColor: palette.seaCss,
      padding: { x: 6, y: 0 },
    })
    .setDepth(1);
  return { ...waves, label: name };
}

/** A building's drawn box: where it stands and how tall it is. */
interface Box {
  building: BuildingView;
  spec: BuildingSpecView;
  placed?: PlacedBuilding;
}

/** A building drawing that changes over time, and how. */
export interface Animated {
  image: Phaser.GameObjects.Image;
  anim: Animation;
}

/** How long the sea's waves take to drift one crest along, in milliseconds. */
const WAVE_DRIFT_MS = 5000;

/** True when the player's system asks apps to keep motion to a minimum. */
export function prefersReducedMotion(): boolean {
  return typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches === true;
}

/**
 * Draws the camp map as a tilted 2.5D view: square tiles become diamonds and each building is
 * its approved Pattachitra-style drawing, standing on its footprint. It only shows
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
  /** Where a run of walls being dragged started. */
  private runFrom: Tile | null = null;
  /** Buildings in drawing order, back to front, as last drawn. */
  private drawn: Box[] = [];
  /** The drawings that animate (crops, flags, Vasuki's tail, builders), as last drawn. */
  private animated: Animated[] = [];
  private poisoned: Set<string> = new Set();
  private readonly reducedMotion = prefersReducedMotion();

  constructor(
    private readonly callbacks: SceneCallbacks,
    private readonly map: { mapWidth: number; mapHeight: number },
  ) {
    super('camp');
    this.layout = layoutFor(map);
    this.grid = this.layout.grid;
  }

  preload(): void {
    loadArt(this);
  }

  create(): void {
    const waves = paintBackdrop(this, this.layout, this.map);
    if (!this.reducedMotion) {
      // The waves drift slowly, alternate rows each way. One crest's move is seamless, so loop it.
      const drift = { duration: WAVE_DRIFT_MS, repeat: -1, ease: 'Linear' };
      this.tweens.add({ targets: waves.even, x: WAVE_SPACING, ...drift });
      this.tweens.add({ targets: waves.odd, x: -WAVE_SPACING, ...drift });
    }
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
      if (this.view.placing?.type === 'WALL') {
        // Walls go down in runs: press on the first tile and let go on the last.
        this.runFrom = this.groundTile(pointer.worldX, pointer.worldY);
        this.drawGhost();
      } else if (this.view.placing || this.view.picking || this.view.moving) {
        const tile = this.groundTile(pointer.worldX, pointer.worldY);
        if (tile) this.callbacks.onTileClick(tile.x, tile.y);
      } else {
        this.callbacks.onBuildingClick(this.buildingAtPoint(pointer.worldX, pointer.worldY)?.id ?? null);
      }
    });
    this.input.on('pointerup', () => {
      const from = this.runFrom;
      if (!from) return;
      this.runFrom = null;
      const tiles = runTiles(from, this.hover ?? from);
      const to = tiles[tiles.length - 1];
      if (tiles.length === 1) this.callbacks.onTileClick(from.x, from.y);
      else this.callbacks.onWallRun(from, to);
      this.drawGhost();
    });
    this.input.keyboard?.on('keydown-ESC', () => {
      this.runFrom = null;
      this.callbacks.onCancelPlacing();
    });
    this.game.canvas.addEventListener('contextmenu', (e) => e.preventDefault());

    this.redraw();
  }

  /** Moves each animated drawing on to its current frame. Runs every display frame. */
  update(time: number): void {
    if (this.reducedMotion) return;
    for (const a of this.animated) this.showFrame(a, frameAt(a.anim, time));
  }

  private showFrame(a: Animated, key: ArtKey): void {
    // Every frame of an animation has the same size and anchor, so the drawing stays put.
    if (a.image.texture.key !== key) a.image.setTexture(key);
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
    this.animated = [];

    const boxes: Box[] = view.camp.buildings.map((building) => ({
      building,
      spec: view.specs.get(building.type)!,
    }));
    const walls = wallTiles(view.camp.buildings);
    const order = depthOrder(
      boxes.map((b) => ({ x: b.building.x, y: b.building.y, w: b.spec.width, h: b.spec.height })),
    );
    this.drawn = order.map((i) => boxes[i]);
    // Halahala's poison lies on the ground, under everything standing on it.
    const poisoned = poisonTiles(view.camp.poisoned ?? []);
    for (const t of view.camp.poisoned ?? []) {
      const at = gridToScreen(this.grid, t.x, t.y);
      this.layer.add(placeArt(this, poisonArt(t.x, t.y, poisoned), at.x, at.y));
    }
    this.poisoned = poisoned;
    const second = secondBuilderSites(view.camp.buildings);
    for (const box of this.drawn) this.drawBuilding(box, walls, second);
    if (view.camp.treasures.includes('AIRAVATA')) this.drawAiravata();
    if (view.camp.treasures.includes('PARIJATA')) this.drawParijata();
    if (view.camp.treasures.includes('KALPAVRIKSHA')) this.drawKalpavriksha();
    if (view.camp.treasures.includes('AMRITA')) this.drawAmrita();
    this.drawGhost();
  }

  /** The buildings' footprints, the Sabha's first, for finding where a treasure stands. */
  private footprints(): { x: number; y: number; width: number; height: number }[] {
    const sabha = this.drawn.find((b) => b.building.type === 'SABHA');
    const others = this.drawn.filter((b) => b !== sabha);
    return [...(sabha ? [sabha] : []), ...others].map((b) => ({
      x: b.building.x, y: b.building.y, width: b.spec.width, height: b.spec.height,
    }));
  }

  /** Airavata stands by the Sabha of the camp that holds him, now and then raising his trunk. */
  private drawAiravata(): void {
    const view = this.view!;
    const spot = treasureSpot(this.footprints(), view.camp.mapWidth, view.camp.mapHeight);
    if (!spot) return;
    const at = gridToScreen(this.grid, spot.x + 1, spot.y + 1);
    const image = placeArt(this, 'airavata-idle', at.x, at.y);
    this.layer!.add(image);
    const anim: Animation = {
      frames: ['airavata-idle', 'airavata-trumpet'],
      durations: [7_000, 1_200],
      offsetMs: 0,
      still: 'airavata-idle',
    };
    const a = { image, anim };
    this.animated.push(a);
    this.showFrame(a, this.reducedMotion ? anim.still : frameAt(anim, this.time.now));
  }

  /**
   * The Parijata tree grows in its planter by the Sabha of the camp that holds it, on the nearest
   * free tile, clear of Airavata's square when he is there too.
   */
  private drawParijata(): void {
    const view = this.view!;
    const all = this.footprints();
    if (view.camp.treasures.includes('AIRAVATA')) {
      const elephant = treasureSpot(all, view.camp.mapWidth, view.camp.mapHeight);
      if (elephant) all.push({ x: elephant.x, y: elephant.y, width: 2, height: 2 });
    }
    const spot = treasureSpot(all, view.camp.mapWidth, view.camp.mapHeight, 1);
    if (!spot) return;
    const at = gridToScreen(this.grid, spot.x, spot.y);
    this.layer!.add(placeArt(this, 'camp-tree', at.x, at.y));
  }

  /**
   * The Kalpavriksha stands on its own 2 x 2 dais by the Sabha of the camp that holds it, clear
   * of Airavata's square and the Parijata tree's tile when they are there too.
   */
  private drawKalpavriksha(): void {
    const view = this.view!;
    const { mapWidth, mapHeight, treasures } = view.camp;
    const all = this.footprints();
    if (treasures.includes('AIRAVATA')) {
      const elephant = treasureSpot(all, mapWidth, mapHeight);
      if (elephant) all.push({ x: elephant.x, y: elephant.y, width: 2, height: 2 });
    }
    if (treasures.includes('PARIJATA')) {
      const tree = treasureSpot(all, mapWidth, mapHeight, 1);
      if (tree) all.push({ x: tree.x, y: tree.y, width: 1, height: 1 });
    }
    const spot = treasureSpot(all, mapWidth, mapHeight);
    if (!spot) return;
    const at = gridToScreen(this.grid, spot.x, spot.y);
    this.layer!.add(placeArt(this, 'camp-kalpa', at.x, at.y));
  }

  /**
   * The amrita stands in its 2 x 2 pavilion by the Sabha of the camp that holds it, clear of the
   * other treasures standing there.
   */
  private drawAmrita(): void {
    const view = this.view!;
    const { mapWidth, mapHeight, treasures } = view.camp;
    const all = this.footprints();
    for (const [key, size] of [['AIRAVATA', 2], ['PARIJATA', 1], ['KALPAVRIKSHA', 2]] as const) {
      if (!treasures.includes(key)) continue;
      const spot = treasureSpot(all, mapWidth, mapHeight, size);
      if (spot) all.push({ x: spot.x, y: spot.y, width: size, height: size });
    }
    const spot = treasureSpot(all, mapWidth, mapHeight);
    if (!spot) return;
    const at = gridToScreen(this.grid, spot.x, spot.y);
    this.layer!.add(placeArt(this, view.camp.faction === 'ASURA' ? 'asura-camp-amrita' : 'camp-amrita', at.x, at.y));
  }

  private drawBuilding(box: Box, walls: Set<string>, secondBuilder: Set<string>): void {
    const view = this.view!;
    const { building: b, spec } = box;
    const layer = this.layer!;
    const selected = b.id === view.selectedId;

    // A red outline on the ground under the selected building, drawn before its picture.
    const ground = footprint(this.grid, b.x, b.y, spec.width, spec.height);
    if (selected) {
      const g = this.add.graphics();
      g.lineStyle(4, RED).strokePoints([ground.top, ground.right, ground.bottom, ground.left], true);
      layer.add(g);
    }
    const blessed = this.view!.camp.treasures.includes('AIRAVATA');
    const placed = placeBuilding(this, layer, this.grid, b, spec.width, spec.height, walls, 'DEVA', blessed);
    box.placed = placed;
    if ((b.type === 'FIELDS' || b.type === 'TIMBER_YARD') && b.level > 0
      && onPoison(b, spec.width, spec.height, this.poisoned)) {
      // Fumes rise off a field or timber yard on the poison: it makes half as much.
      layer.add(placeArt(this, 'fume-2x2', placed.anchor.x, placed.anchor.y));
    }
    const pulling = (view.ropeShift?.workers ?? 0) > 0;
    const anim = buildingAnimation(b, pulling);
    if (anim) {
      const a = { image: placed.image, anim };
      this.animated.push(a);
      // Start on the right frame now rather than waiting for the next update.
      this.showFrame(a, this.reducedMotion ? anim.still : frameAt(anim, this.time.now));
    }
    const hammering = builderAnimation(b, secondBuilder.has(b.id));
    if (hammering) {
      // A builder at work in front of anything whose timer runs, first build or upgrade.
      const spot = builderSpot(b, { width: spec.width, height: spec.height }, this.map.mapHeight);
      const at = gridToScreen(this.grid, spot.x, spot.y);
      const image = placeArt(this, hammering.still, at.x, at.y);
      layer.add(image);
      const a = { image, anim: hammering };
      this.animated.push(a);
      this.showFrame(a, this.reducedMotion ? hammering.still : frameAt(hammering, this.time.now));
    }
    if (selected) {
      // ...and its front edges again over the picture, so the outline reads all the way round.
      const g = this.add.graphics();
      g.lineStyle(4, RED).strokePoints([ground.left, ground.bottom, ground.right], false);
      layer.add(g);
    }

    const underway = b.upgradeFinishesAt !== null;
    const unfinished = b.level === 0;
    const cx = placed.centreX;
    // Name and level just above the drawing, kept on top of every building so none is hidden.
    const labelY = placed.top + 4;
    if (b.type !== 'WALL') {
      const label = unfinished ? spec.name : `${spec.name} ${b.level}`;
      const text = this.add
        .text(cx, labelY, label, {
          fontFamily: '"Source Sans 3", sans-serif',
          fontSize: spec.width >= 3 ? '15px' : '13px',
          fontStyle: 'bold',
          color: '#f3e7cf',
          stroke: '#1a1410',
          strokeThickness: 4,
          align: 'center',
          wordWrap: { width: Math.max(ground.right.x - ground.left.x - 8, 60) },
        })
        .setOrigin(0.5, 1);
      this.labels!.add(text);
    } else if (!unfinished) {
      // Wall level as dots along its front right edge.
      for (let i = 0; i < b.level; i++) {
        const t = (i + 1) / (b.level + 1);
        const px = ground.bottom.x + (ground.right.x - ground.bottom.x) * t;
        const py = ground.bottom.y + (ground.right.y - ground.bottom.y) * t - 4;
        const g = this.add.graphics();
        g.fillStyle(CREAM).fillCircle(px, py, 2.5).lineStyle(1, INK).strokeCircle(px, py, 2.5);
        this.labels!.add(g);
      }
    }

    if (b.type === 'ROPE_POST' && !unfinished && view.ropeShift) {
      this.drawRopePlaque(placed.anchor, view.ropeShift);
    }

    if (underway) {
      const barY = b.type === 'WALL' ? placed.top + 2 : labelY + 4;
      this.drawTimer(b, spec, cx, barY, ground.right.x - ground.left.x);
    }
  }

  /** The live worker count on the rope post's lotus plaque, with one dot per worker slot. */
  private drawRopePlaque(anchor: Point, shift: RopeShiftView): void {
    const c = { x: anchor.x + ROPE_PLAQUE.x, y: anchor.y + ROPE_PLAQUE.y };
    const pulling = shift.workers > 0;
    const text = this.add
      .text(c.x, c.y + 1, String(shift.workers), {
        fontFamily: '"Source Sans 3", sans-serif',
        fontSize: '16px',
        fontStyle: 'bold',
        color: pulling ? '#2b3a67' : '#8c8270',
      })
      .setOrigin(0.5, 0.5);
    this.layer!.add(text);
    const g = this.add.graphics();
    const slots = Math.max(0, shift.slots);
    for (let i = 0; i < slots; i++) {
      const x = c.x - ((slots - 1) * 6.8) / 2 + i * 6.8;
      g.fillStyle(i < shift.workers ? INDIGO : CREAM).fillCircle(x, c.y + 21, 2.4);
      g.lineStyle(1, INK).strokeCircle(x, c.y + 21, 2.4);
    }
    this.layer!.add(g);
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
    if (!view || !this.hover) return;
    if (view.picking) {
      const { x, y } = this.hover;
      const color = view.camp.poisoned.some((t) => t.x === x && t.y === y) ? 0x2f7d32 : RED;
      const f = footprint(this.grid, x, y, 1, 1);
      const points = [f.top, f.right, f.bottom, f.left];
      this.ghost.fillStyle(color, 0.3).fillPoints(points, true);
      this.ghost.lineStyle(3, color).strokePoints(points, true);
      return;
    }
    if (view.moving) {
      const spec = view.specs.get(view.moving.type)!;
      const ok = fitsMoved(view.camp, view.specs, view.moving.id, this.hover.x, this.hover.y);
      this.ghostTile(this.hover, spec.width, spec.height, ok ? 0x2f7d32 : RED);
      return;
    }
    if (!view.placing) return;
    const spec = view.placing;
    if (spec.type === 'WALL' && this.runFrom) {
      const tiles = runTiles(this.runFrom, this.hover);
      const color = runFits(view.camp, view.specs, tiles) ? 0x2f7d32 : RED;
      for (const t of tiles) this.ghostTile(t, 1, 1, color);
      return;
    }
    const ok = fits(view.camp, view.specs, spec, this.hover.x, this.hover.y);
    const color = ok ? 0x2f7d32 : RED;
    const f = footprint(this.grid, this.hover.x, this.hover.y, spec.width, spec.height);
    const points = [f.top, f.right, f.bottom, f.left];
    this.ghost.fillStyle(color, 0.3).fillPoints(points, true);
    this.ghost.lineStyle(3, color).strokePoints(points, true);
  }

  private ghostTile(at: Tile, w: number, h: number, color: number): void {
    const f = footprint(this.grid, at.x, at.y, w, h);
    const points = [f.top, f.right, f.bottom, f.left];
    this.ghost!.fillStyle(color, 0.3).fillPoints(points, true);
    this.ghost!.lineStyle(3, color).strokePoints(points, true);
  }

  /** The ground tile under a screen point, used for placing. */
  private groundTile(px: number, py: number): { x: number; y: number } | null {
    return tileAt(this.grid, px, py, this.map.mapWidth, this.map.mapHeight);
  }

  /**
   * The building under a screen point. A tall building covers tiles behind it on screen, so
   * this tests each building's painted pixels, nearest first, before falling back to the
   * building standing on the ground tile under the point.
   */
  private buildingAtPoint(px: number, py: number): BuildingView | undefined {
    for (let i = this.drawn.length - 1; i >= 0; i--) {
      const { building: b, placed } = this.drawn[i];
      // Test the frame showing now: Vasuki's tail moves while a shift runs.
      if (placed && hitsArt(this, placed.image.texture.key as ArtKey, placed.image, px, py)) return b;
    }
    const tile = this.groundTile(px, py);
    if (!tile) return undefined;
    return this.drawn.find(({ building: b, spec }) => {
      return tile.x >= b.x && tile.x < b.x + spec.width && tile.y >= b.y && tile.y < b.y + spec.height;
    })?.building;
  }
}
