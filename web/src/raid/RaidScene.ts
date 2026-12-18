import Phaser from 'phaser';
import {
  CREAM,
  HEIGHT,
  INDIGO,
  INK,
  OCHRE,
  RED,
  SCAFFOLD_HEIGHT,
  layoutFor,
  paintBackdrop,
  paintBuilding,
  shade,
} from '../game/CampScene';
import { depthOrder, footprint, gridToScreen, screenToGrid, type CampLayout, type IsoGrid, type Point } from '../game/iso';
import { inDropZone } from './dropZone';
import type { FighterView, RaidTool, RaidView, StructureView } from './types';

export interface RaidSceneCallbacks {
  /** A click on the ground, in tiles (fractions included). */
  onGroundClick(x: number, y: number): void;
  /** Right click or Escape: put down whatever was picked in the tray. */
  onCancel(): void;
}

export interface RaidSceneView {
  raid: RaidView;
  tool: RaidTool | null;
}

/** How long a fighter takes to glide to its next polled position. Matches the poll interval. */
const GLIDE_MS = 250;
const RUBBLE = 0xb89a6a;
const GREEN = 0x2f7d32;

/**
 * Draws a live raid on the rival's camp in the same tilted 2.5D view as the player's own camp:
 * the rival's buildings (rubble once destroyed), the fighters gliding between polled positions,
 * the drop zone along the edges, and the astra's blast. It only shows the server's battle and
 * reports clicks; the server decides every hit.
 */
export class RaidScene extends Phaser.Scene {
  private view: RaidSceneView | null = null;
  private readonly layout: CampLayout;
  private readonly grid: IsoGrid;
  private zone?: Phaser.GameObjects.Graphics;
  private buildings?: Phaser.GameObjects.Container;
  private fighterLayer?: Phaser.GameObjects.Container;
  private overlay?: Phaser.GameObjects.Graphics;
  private readonly fighters = new Map<string, Phaser.GameObjects.Container>();
  private hover: Point | null = null;
  private blastShownFor: string | null = null;
  private lastStructures = '';

  constructor(
    private readonly callbacks: RaidSceneCallbacks,
    private readonly map: { mapWidth: number; mapHeight: number },
  ) {
    super('raid');
    this.layout = layoutFor(map);
    this.grid = this.layout.grid;
  }

  create(): void {
    paintBackdrop(this, this.layout, this.map, 'Asura camp');
    this.zone = this.add.graphics();
    this.buildings = this.add.container(0, 0);
    this.fighterLayer = this.add.container(0, 0);
    this.overlay = this.add.graphics();

    this.input.on('pointermove', (pointer: Phaser.Input.Pointer) => {
      this.hover = screenToGrid(this.grid, pointer.worldX, pointer.worldY);
      this.drawOverlay();
    });
    this.input.on('pointerout', () => {
      this.hover = null;
      this.drawOverlay();
    });
    this.input.on('pointerdown', (pointer: Phaser.Input.Pointer) => {
      if (pointer.rightButtonDown()) {
        this.callbacks.onCancel();
        return;
      }
      const g = screenToGrid(this.grid, pointer.worldX, pointer.worldY);
      this.callbacks.onGroundClick(Math.round(g.x * 100) / 100, Math.round(g.y * 100) / 100);
    });
    this.input.keyboard?.on('keydown-ESC', () => this.callbacks.onCancel());
    this.game.canvas.addEventListener('contextmenu', (e) => e.preventDefault());

    this.redraw();
  }

  setView(view: RaidSceneView): void {
    this.view = view;
    this.redraw();
  }

  private redraw(): void {
    if (!this.view || !this.buildings) return;
    this.drawZone();
    this.drawStructures();
    this.drawFighters();
    this.drawBlast();
    this.drawOverlay();
  }

  /** The band along the edges where troops may land, stronger while a troop or the champion is picked. */
  private drawZone(): void {
    const g = this.zone!;
    const { raid, tool } = this.view!;
    const d = raid.dropZoneDepth;
    const w = raid.mapWidth;
    const h = raid.mapHeight;
    const dropping = tool !== null && tool.kind !== 'astra' && raid.status === 'ACTIVE';
    g.clear();
    const strips = [
      footprint(this.grid, 0, 0, w, d),
      footprint(this.grid, 0, h - d, w, d),
      footprint(this.grid, 0, d, d, h - 2 * d),
      footprint(this.grid, w - d, d, d, h - 2 * d),
    ];
    g.fillStyle(RED, dropping ? 0.22 : 0.08);
    for (const f of strips) g.fillPoints([f.top, f.right, f.bottom, f.left], true);
    const inner = footprint(this.grid, d, d, w - 2 * d, h - 2 * d);
    g.lineStyle(2, RED, dropping ? 0.8 : 0.3);
    g.strokePoints([inner.top, inner.right, inner.bottom, inner.left], true);
  }

  private drawStructures(): void {
    const structures = this.view!.raid.structures;
    // Hitpoints change most polls while troops attack; skip the redraw when nothing did.
    const key = structures.map((s) => `${s.id}:${s.hp}`).join('|');
    if (key === this.lastStructures) return;
    this.lastStructures = key;
    const layer = this.buildings!;
    layer.removeAll(true);
    const order = depthOrder(structures.map((s) => ({ x: s.x, y: s.y, w: s.width, h: s.height })));
    for (const i of order) this.drawStructure(layer, structures[i]);
  }

  private drawStructure(layer: Phaser.GameObjects.Container, s: StructureView): void {
    const g = this.add.graphics();
    layer.add(g);
    if (s.destroyed) {
      // Rubble: a scorched patch with broken blocks.
      const f = footprint(this.grid, s.x + 0.1, s.y + 0.1, s.width - 0.2, s.height - 0.2);
      g.fillStyle(RUBBLE, 0.9).fillPoints([f.top, f.right, f.bottom, f.left], true);
      g.lineStyle(2, INK, 0.6).strokePoints([f.top, f.right, f.bottom, f.left], true);
      const blocks = Math.max(2, s.width * s.height);
      for (let i = 0; i < blocks; i++) {
        const u = ((i * 37) % 10) / 10 * 0.7 + 0.15;
        const v = ((i * 53) % 10) / 10 * 0.7 + 0.15;
        const p = gridToScreen(this.grid, s.x + u * s.width, s.y + v * s.height);
        g.fillStyle(shade(RUBBLE, 0.6)).fillRect(p.x - 4, p.y - 4, 8, 5);
        g.lineStyle(1, INK, 0.7).strokeRect(p.x - 4, p.y - 4, 8, 5);
      }
      return;
    }
    const height = s.level === 0 ? SCAFFOLD_HEIGHT : HEIGHT[s.type];
    const { onRoof } = paintBuilding(g, this.grid, s, s.width, s.height, height);
    if (s.hp < s.maxHp) {
      const c = onRoof(0.5, 0.5);
      const barW = Math.max(28, s.width * 16);
      const y = c.y - (s.type === 'SABHA' ? 58 : 14);
      this.bar(g, c.x - barW / 2, y, barW, s.hp / s.maxHp, RED);
    }
  }

  private drawFighters(): void {
    const { raid } = this.view!;
    const seen = new Set<string>();
    for (const f of raid.fighters) {
      seen.add(f.id);
      const target = gridToScreen(this.grid, f.x, f.y);
      let sprite = this.fighters.get(f.id);
      if (!sprite) {
        sprite = this.add.container(target.x, target.y);
        this.fighterLayer!.add(sprite);
        this.fighters.set(f.id, sprite);
      } else {
        this.tweens.killTweensOf(sprite);
        this.tweens.add({ targets: sprite, x: target.x, y: target.y, duration: GLIDE_MS, ease: 'Linear' });
      }
      this.paintFighter(sprite, f);
    }
    for (const [id, sprite] of this.fighters) {
      if (seen.has(id)) continue;
      // Fallen: fade away where they stood.
      this.fighters.delete(id);
      this.tweens.killTweensOf(sprite);
      this.tweens.add({ targets: sprite, alpha: 0, duration: 400, onComplete: () => sprite.destroy() });
    }
    // Nearer fighters over farther ones.
    this.fighterLayer!.sort('y');
  }

  private paintFighter(sprite: Phaser.GameObjects.Container, f: FighterView): void {
    sprite.removeAll(true);
    const g = this.add.graphics();
    const r = f.champion ? 10 : 7;
    const color = f.champion ? OCHRE : f.side === 'RAIDER' ? INDIGO : RED;
    g.fillStyle(INK, 0.25).fillEllipse(0, 2, r * 2.2, r);
    g.fillStyle(color).fillCircle(0, -r, r);
    g.lineStyle(2, INK).strokeCircle(0, -r, r);
    if (f.champion) {
      g.lineStyle(2, CREAM).strokeCircle(0, -r, r - 3);
    }
    if (f.type === 'SKY_ARCHER' || f.type === 'DAITYA_SLINGER') {
      // Ranged troops wear a cream dot.
      g.fillStyle(CREAM).fillCircle(0, -r, 2.5);
    }
    if (f.hp < f.maxHp) {
      this.bar(g, -10, -2 * r - 8, 20, f.hp / f.maxHp, f.side === 'RAIDER' ? GREEN : RED);
    }
    sprite.add(g);
  }

  /** The astra's blast, played once when it lands. Not replayed for an old blast after a reload. */
  private drawBlast(): void {
    const { raid } = this.view!;
    const a = raid.astra;
    if (!a.used || a.x === null || a.y === null || a.firedAtTick === null) return;
    if (this.blastShownFor === raid.id) return;
    this.blastShownFor = raid.id;
    const ticksAgo = raid.tick - a.firedAtTick;
    if (ticksAgo * raid.tickMillis > 2_000) return;
    const c = gridToScreen(this.grid, a.x, a.y);
    const { w, h } = this.ellipse(a.radius);
    const blast = this.add.ellipse(c.x, c.y, w * 0.2, h * 0.2, OCHRE, 0.75).setStrokeStyle(4, RED);
    this.tweens.add({
      targets: blast,
      width: w,
      height: h,
      alpha: 0,
      duration: 700,
      ease: 'Cubic.easeOut',
      onComplete: () => blast.destroy(),
    });
  }

  /** What a click would do here: a landing marker for a drop, or the astra's blast circle. */
  private drawOverlay(): void {
    const g = this.overlay;
    if (!g) return;
    g.clear();
    const view = this.view;
    if (!view || !view.tool || !this.hover || view.raid.status !== 'ACTIVE') return;
    const { raid, tool } = view;
    const c = gridToScreen(this.grid, this.hover.x, this.hover.y);
    if (tool.kind === 'astra') {
      const { w, h } = this.ellipse(raid.astra.radius);
      g.fillStyle(OCHRE, 0.25).fillEllipse(c.x, c.y, w, h);
      g.lineStyle(2, RED, 0.9).strokeEllipse(c.x, c.y, w, h);
      return;
    }
    const ok = inDropZone(raid, this.hover.x, this.hover.y);
    const color = ok ? GREEN : RED;
    g.fillStyle(color, 0.35).fillEllipse(c.x, c.y, 26, 13);
    g.lineStyle(2, color).strokeEllipse(c.x, c.y, 26, 13);
  }

  /** Screen size of a circle `radius` tiles across the ground, which the tilt turns into an ellipse. */
  private ellipse(radius: number): { w: number; h: number } {
    return { w: radius * this.grid.tileW * Math.SQRT2, h: radius * this.grid.tileH * Math.SQRT2 };
  }

  private bar(g: Phaser.GameObjects.Graphics, x: number, y: number, w: number, share: number, color: number): void {
    g.fillStyle(INK).fillRect(x - 1, y - 1, w + 2, 6);
    g.fillStyle(CREAM).fillRect(x, y, w, 4);
    g.fillStyle(color).fillRect(x, y, w * Math.max(0, Math.min(1, share)), 4);
  }
}
