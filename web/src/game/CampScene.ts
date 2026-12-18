import Phaser from 'phaser';
import type { BuildingSpecView, BuildingType, BuildingView, CampView } from '../types';
import { fits } from '../rules';
import { formatDuration } from '../time';

export const TILE = 40;
/** Height of the band of ocean drawn above the camp. */
export const SEA_BAND = 76;

// Pattachitra-inspired placeholder palette: bold ink outlines, flat red, ochre, indigo and cream.
const INK = 0x1a1410;
const CREAM = 0xf3e7cf;
const SAND = 0xe8d2a2;
const SAND_LINE = 0xd8bc84;
const MILK = 0xe4ebf0;
const INDIGO = 0x2b3a67;
const RED = 0xb3261e;
const OCHRE = 0xd99a2b;

const STYLE: Record<BuildingType, { fill: number; accent: number }> = {
  SABHA: { fill: RED, accent: OCHRE },
  FIELDS: { fill: 0x5d8a3c, accent: OCHRE },
  TIMBER_YARD: { fill: 0x7a4a24, accent: CREAM },
  BARRACKS: { fill: INDIGO, accent: RED },
  WALL: { fill: 0x9c6b2f, accent: CREAM },
  ROPE_POST: { fill: OCHRE, accent: INDIGO },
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

/**
 * Draws the camp map. It only shows state and reports clicks; React sends the commands
 * and the server decides what happens.
 */
export class CampScene extends Phaser.Scene {
  private view: SceneView | null = null;
  private layer?: Phaser.GameObjects.Container;
  private ghost?: Phaser.GameObjects.Graphics;
  private hover: { x: number; y: number } | null = null;

  constructor(private readonly callbacks: SceneCallbacks) {
    super('camp');
  }

  create(): void {
    this.drawBackdrop();
    this.layer = this.add.container(0, 0);
    this.ghost = this.add.graphics();

    this.input.on('pointermove', (pointer: Phaser.Input.Pointer) => {
      this.hover = this.tileAt(pointer.worldX, pointer.worldY);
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
      const tile = this.tileAt(pointer.worldX, pointer.worldY);
      if (!tile || !this.view) return;
      if (this.view.placing) {
        this.callbacks.onTileClick(tile.x, tile.y);
      } else {
        this.callbacks.onBuildingClick(this.buildingAt(tile.x, tile.y)?.id ?? null);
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
    if (!this.layer || !this.view) return;
    this.layer.removeAll(true);
    for (const building of this.view.camp.buildings) {
      this.drawBuilding(building);
    }
    this.drawGhost();
  }

  private drawBackdrop(): void {
    const width = this.scale.width;
    const g = this.add.graphics();

    // Kshira Sagara, the ocean of milk, along the top of the camp.
    g.fillStyle(MILK).fillRect(0, 0, width, SEA_BAND);
    g.lineStyle(2, INDIGO, 0.55);
    for (let row = 0; row < 3; row++) {
      const y = 22 + row * 18;
      const offset = row % 2 === 0 ? 0 : 14;
      for (let x = -28 + offset; x < width + 28; x += 28) {
        g.beginPath();
        g.arc(x, y, 12, Math.PI, 0, false);
        g.strokePath();
      }
    }
    this.add
      .text(16, 8, 'Kshira Sagara', {
        fontFamily: '"Yatra One", serif',
        fontSize: '20px',
        color: '#2b3a67',
        backgroundColor: '#e4ebf0',
        padding: { x: 6, y: 0 },
      })
      .setDepth(1);

    // The shore line.
    g.fillStyle(INK).fillRect(0, SEA_BAND - 4, width, 4);

    // The camp ground with a faint tile grid.
    const top = SEA_BAND;
    g.fillStyle(SAND).fillRect(0, top, width, this.scale.height - top);
    g.lineStyle(1, SAND_LINE, 0.8);
    for (let x = TILE; x < width; x += TILE) g.lineBetween(x, top, x, this.scale.height);
    for (let y = top + TILE; y < this.scale.height; y += TILE) g.lineBetween(0, y, width, y);
  }

  private drawBuilding(b: BuildingView): void {
    const view = this.view!;
    const spec = view.specs.get(b.type)!;
    const style = STYLE[b.type];
    const x = b.x * TILE;
    const y = SEA_BAND + b.y * TILE;
    const w = spec.width * TILE;
    const h = spec.height * TILE;
    const inset = b.type === 'WALL' ? 2 : 4;
    const g = this.add.graphics();
    this.layer!.add(g);

    const building = b.upgradeFinishesAt !== null;
    const unfinished = b.level === 0;

    // Shadow, body and bold outline.
    g.fillStyle(INK, 0.25).fillRect(x + inset + 3, y + inset + 3, w - inset * 2, h - inset * 2);
    if (unfinished) {
      this.drawScaffold(g, x + inset, y + inset, w - inset * 2, h - inset * 2, style.fill);
    } else {
      g.fillStyle(style.fill).fillRect(x + inset, y + inset, w - inset * 2, h - inset * 2);
      this.drawMotif(g, b.type, x + inset, y + inset, w - inset * 2, h - inset * 2, style.accent);
    }
    g.lineStyle(3, INK).strokeRect(x + inset, y + inset, w - inset * 2, h - inset * 2);
    if (b.type !== 'WALL') {
      g.lineStyle(2, CREAM, unfinished ? 0.4 : 0.9).strokeRect(x + inset + 5, y + inset + 5, w - inset * 2 - 10, h - inset * 2 - 10);
    }

    if (b.id === view.selectedId) {
      g.lineStyle(4, RED).strokeRect(x + 1, y + 1, w - 2, h - 2);
    }

    // Name and level. Wall segments are too small for a label.
    if (b.type !== 'WALL') {
      const label = unfinished ? spec.name : `${spec.name} ${b.level}`;
      const text = this.add
        .text(x + w / 2, y + (building ? h / 2 - 10 : h / 2), label, {
          fontFamily: '"Source Sans 3", sans-serif',
          fontSize: spec.width >= 3 ? '15px' : '13px',
          fontStyle: 'bold',
          color: '#f3e7cf',
          stroke: '#1a1410',
          strokeThickness: 4,
          align: 'center',
          wordWrap: { width: w - 12 },
        })
        .setOrigin(0.5);
      this.layer!.add(text);
    } else if (!unfinished) {
      for (let i = 0; i < b.level; i++) {
        g.fillStyle(CREAM).fillCircle(x + 10 + i * 10, y + h - 10, 3);
      }
    }

    if (building) {
      this.drawTimer(b, spec, x, y, w, h);
    }
  }

  /** Countdown and progress bar for a building under construction. */
  private drawTimer(b: BuildingView, spec: BuildingSpecView, x: number, y: number, w: number, h: number): void {
    const view = this.view!;
    const finishesAt = Date.parse(b.upgradeFinishesAt!);
    const total = spec.levels[b.level]?.buildSeconds ?? 1;
    const left = Math.max(0, (finishesAt - view.nowMs) / 1000);
    const done = total <= 0 ? 1 : Math.min(1, 1 - left / total);

    const g = this.add.graphics();
    this.layer!.add(g);
    const barW = Math.max(w - 16, 28);
    const barX = x + (w - barW) / 2;
    const barY = b.type === 'WALL' ? y + h - 9 : y + h / 2 + 8;
    g.fillStyle(INK).fillRect(barX - 1, barY - 1, barW + 2, 8);
    g.fillStyle(CREAM).fillRect(barX, barY, barW, 6);
    g.fillStyle(OCHRE).fillRect(barX, barY, barW * done, 6);

    if (b.type !== 'WALL') {
      const text = this.add
        .text(x + w / 2, barY + 16, left > 0 ? formatDuration(left) : 'Finishing', {
          fontFamily: '"Source Sans 3", sans-serif',
          fontSize: '12px',
          fontStyle: 'bold',
          color: '#1a1410',
          backgroundColor: '#f3e7cf',
          padding: { x: 4, y: 1 },
        })
        .setOrigin(0.5, 0);
      this.layer!.add(text);
    }
  }

  /** A building whose first build hasn't finished: cream ground with hatching. */
  private drawScaffold(g: Phaser.GameObjects.Graphics, x: number, y: number, w: number, h: number, color: number): void {
    g.fillStyle(CREAM).fillRect(x, y, w, h);
    g.lineStyle(2, color, 0.55);
    for (let d = -h; d < w; d += 10) {
      const x1 = Math.max(x, x + d);
      const y1 = y + Math.max(0, -d);
      const x2 = Math.min(x + w, x + d + h);
      const y2 = y + Math.min(h, w - d);
      g.lineBetween(x1, y1, x2, y2);
    }
  }

  /** Simple flat motifs so each building reads at a glance until real art arrives. */
  private drawMotif(g: Phaser.GameObjects.Graphics, type: BuildingType, x: number, y: number, w: number, h: number, accent: number): void {
    g.fillStyle(accent);
    g.lineStyle(2, INK);
    switch (type) {
      case 'SABHA': {
        // A temple spire over a plinth.
        g.fillTriangle(x + w / 2, y + 12, x + w * 0.22, y + h * 0.42, x + w * 0.78, y + h * 0.42);
        g.strokeTriangle(x + w / 2, y + 12, x + w * 0.22, y + h * 0.42, x + w * 0.78, y + h * 0.42);
        g.fillRect(x + w * 0.18, y + h * 0.72, w * 0.64, 8).strokeRect(x + w * 0.18, y + h * 0.72, w * 0.64, 8);
        break;
      }
      case 'FIELDS': {
        g.lineStyle(3, accent, 0.9);
        for (let row = y + 12; row < y + h - 8; row += 9) g.lineBetween(x + 10, row, x + w - 10, row);
        break;
      }
      case 'TIMBER_YARD': {
        for (let i = 0; i < 3; i++) {
          const cx = x + w / 2 + (i - 1) * 16;
          g.fillCircle(cx, y + h * 0.3, 6).strokeCircle(cx, y + h * 0.3, 6);
        }
        break;
      }
      case 'BARRACKS': {
        // A pennant.
        g.lineStyle(3, INK).lineBetween(x + w * 0.25, y + 14, x + w * 0.25, y + h * 0.42);
        g.fillTriangle(x + w * 0.25, y + 14, x + w * 0.25 + 26, y + 21, x + w * 0.25, y + 28);
        g.lineStyle(2, INK).strokeTriangle(x + w * 0.25, y + 14, x + w * 0.25 + 26, y + 21, x + w * 0.25, y + 28);
        break;
      }
      case 'WALL': {
        g.lineStyle(1, accent, 0.7);
        g.lineBetween(x, y + h / 2, x + w, y + h / 2);
        g.lineBetween(x + w / 2, y, x + w / 2, y + h / 2);
        g.lineBetween(x + w / 4, y + h / 2, x + w / 4, y + h);
        g.lineBetween(x + (3 * w) / 4, y + h / 2, x + (3 * w) / 4, y + h);
        break;
      }
      case 'ROPE_POST': {
        // Coils of Vasuki's rope.
        g.lineStyle(3, accent);
        for (let i = 0; i < 3; i++) g.strokeEllipse(x + w * 0.3, y + h * 0.32, 26 - i * 7, 12 - i * 3);
        break;
      }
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
    const x = this.hover.x * TILE;
    const y = SEA_BAND + this.hover.y * TILE;
    this.ghost.fillStyle(color, 0.3).fillRect(x, y, spec.width * TILE, spec.height * TILE);
    this.ghost.lineStyle(3, color).strokeRect(x, y, spec.width * TILE, spec.height * TILE);
  }

  private tileAt(px: number, py: number): { x: number; y: number } | null {
    if (!this.view || py < SEA_BAND) return null;
    const x = Math.floor(px / TILE);
    const y = Math.floor((py - SEA_BAND) / TILE);
    if (x < 0 || y < 0 || x >= this.view.camp.mapWidth || y >= this.view.camp.mapHeight) return null;
    return { x, y };
  }

  private buildingAt(tx: number, ty: number): BuildingView | undefined {
    const view = this.view!;
    return view.camp.buildings.find((b) => {
      const s = view.specs.get(b.type)!;
      return tx >= b.x && tx < b.x + s.width && ty >= b.y && ty < b.y + s.height;
    });
  }
}
