import Phaser from 'phaser';
import {
  CREAM,
  INK,
  OCHRE,
  RED,
  layoutFor,
  paintBackdrop,
  placeBuilding,
  prefersReducedMotion,
  shade,
  type Animated,
} from '../game/CampScene';
import { buildingAnimation, frameAt } from '../game/animation';
import { artTop, loadArt, placeArt } from '../game/art';
import { astraFrames, fighterBase, fighterFrame, poisonArt, poisonTiles, wallTiles, type FighterMode } from '../game/artKeys';
import { BLAST_RING_RX, GUST_RING_RX, type ArtKey } from '../game/artManifest';
import { depthOrder, footprint, gridToScreen, screenToGrid, type CampLayout, type IsoGrid, type Point } from '../game/iso';
import { inDropZone } from './dropZone';
import { raidDefender, raidMapLabel } from './mapLabel';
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

/** How long a fighter takes to glide to its next position. Matches the server's frame beat (200 ms). */
const GLIDE_MS = 200;
/** How close an enemy is, in tiles, for a fighter to be drawn mid-fight. */
const FIGHT_REACH = 1.6;
/** How close a building is, in tiles, for a raider to be drawn striking it (archers shoot from further). */
const BUILDING_REACH = 1.3;
/** How far the asuras' stone-thrower throws, in tiles (the rules' range for the Ashma yantra). */
const THROW_REACH = 6;
/** Milliseconds between the stones one thrower is seen to throw. */
const THROW_EVERY_MS = 900;
/** How long a stone is in the air, and how high its arc rises in screen pixels. */
const STONE_FLIGHT_MS = 480;
const STONE_ARC = 46;
/** How long a champion holds the astra pose after firing: a second at the standard tick. */
const ASTRA_POSE_TICKS = 10;
const RUBBLE = 0xb89a6a;
const GREEN = 0x2f7d32;
/** The snare ropes' glowing asura cord, as on the stakes' drawings. */
const EMBER = 0xe2582a;
/** Where a rope leaves a stake: the iron ring on its top, above the tile's middle. */
const STAKE_RING_RISE = 28;
/** Where the ropes meet the horse: its chest, above the dais's middle. */
const HORSE_CHEST_RISE = 40;
/** How high over the gem altar's middle the gem floats, as in its drawing. */
const GEM_RISE = 40;
/** How high over a seal stone's tile the chain leaves its obelisk. */
const SEAL_TOP_RISE = 30;
/** The chains' iron, as on the seal stones' drawing. */
const IRON = 0x9aa3aa;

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
  private lastPoison: string | null = null;
  private ground?: Phaser.GameObjects.Container;
  private label?: Phaser.GameObjects.Text;
  /** The standing buildings that animate (crops, the Sabha's flag or banner), as last drawn. */
  private animated: Animated[] = [];
  private readonly reducedMotion = prefersReducedMotion();

  constructor(
    private readonly callbacks: RaidSceneCallbacks,
    private readonly map: { mapWidth: number; mapHeight: number },
  ) {
    super('raid');
    this.layout = layoutFor(map);
    this.grid = this.layout.grid;
  }

  preload(): void {
    loadArt(this);
  }

  create(): void {
    this.label = paintBackdrop(this, this.layout, this.map, this.view ? raidMapLabel(this.view.raid) : 'Asura camp').label;
    this.ground = this.add.container(0, 0);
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

  /** Moves each animated building and each fighter on to its current frame. Runs every display frame. */
  update(time: number): void {
    if (this.reducedMotion) return;
    for (const a of this.animated) this.showFrame(a, frameAt(a.anim, time));
    for (const sprite of this.fighters.values()) {
      const image = sprite.getData('image') as Phaser.GameObjects.Image | undefined;
      if (!image || !image.active) continue;
      const key = fighterFrame(sprite.getData('base') as string, sprite.getData('mode') as FighterMode, time);
      if (image.texture.key !== key) image.setTexture(key);
    }
  }

  private showFrame(a: Animated, key: ArtKey): void {
    // Every frame of an animation has the same size and anchor, so the drawing stays put.
    if (a.image.texture.key !== key) a.image.setTexture(key);
  }

  private redraw(): void {
    if (!this.view || !this.buildings) return;
    const label = raidMapLabel(this.view.raid);
    if (this.label && this.label.text !== label) this.label.setText(label);
    this.drawPoison();
    this.drawZone();
    this.drawStructures();
    this.drawFighters();
    this.drawBlast();
    this.drawOverlay();
  }

  /** Halahala's poison on the ground, under the drop zone, the buildings and the troops. */
  private drawPoison(): void {
    const tiles = this.view!.raid.poisoned ?? [];
    const key = tiles.map((t) => `${t.x},${t.y}`).join('|');
    if (key === this.lastPoison || !this.ground) return;
    this.lastPoison = key;
    this.ground.removeAll(true);
    const poisoned = poisonTiles(tiles);
    for (const t of tiles) {
      const at = gridToScreen(this.grid, t.x, t.y);
      this.ground.add(placeArt(this, poisonArt(t.x, t.y, poisoned), at.x, at.y));
    }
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
    this.animated = [];
    const order = depthOrder(structures.map((s) => ({ x: s.x, y: s.y, w: s.width, h: s.height })));
    const walls = wallTiles(structures.filter((s) => !s.destroyed));
    for (const i of order) this.drawStructure(layer, structures[i], walls);
    this.drawSnareRopes(layer, structures);
    this.drawSealChains(layer, structures);
  }

  /**
   * On the gem's map, an iron chain from each standing seal stone to the gem floating over its
   * altar. A broken stone's chain lies slack by its stump, in the stone's own drawing.
   */
  private drawSealChains(layer: Phaser.GameObjects.Container, structures: StructureView[]): void {
    const altar = structures.find((s) => s.type === 'GEM_ALTAR');
    if (!altar) return;
    const centre = gridToScreen(this.grid, altar.x + altar.width / 2, altar.y + altar.height / 2);
    const gem = { x: centre.x, y: centre.y - GEM_RISE };
    const g = this.add.graphics();
    layer.add(g);
    for (const s of structures) {
      if (s.type !== 'SEAL_STONE' || s.destroyed) continue;
      const base = gridToScreen(this.grid, s.x + 0.5, s.y + 0.5);
      const top = { x: base.x, y: base.y - SEAL_TOP_RISE };
      const curve = new Phaser.Curves.QuadraticBezier(new Phaser.Math.Vector2(top.x, top.y),
        new Phaser.Math.Vector2((top.x + gem.x) / 2, (top.y + gem.y) / 2 + 10), new Phaser.Math.Vector2(gem.x, gem.y));
      // Links: small rings along the curve, ink under iron.
      for (const p of curve.getSpacedPoints(14).slice(1, -1)) {
        g.lineStyle(2.6, INK, 1).strokeEllipse(p.x, p.y, 6.4, 3.6);
        g.lineStyle(1.1, IRON, 1).strokeEllipse(p.x, p.y, 6.4, 3.6);
      }
    }
  }

  /**
   * On the horse's map, a rope from each standing snare stake to the horse on the dais. A cut
   * snare's rope lies frayed by its stake, in the stake's own drawing.
   */
  private drawSnareRopes(layer: Phaser.GameObjects.Container, structures: StructureView[]): void {
    const dais = structures.find((s) => s.type === 'DAIS');
    if (!dais) return;
    const centre = gridToScreen(this.grid, dais.x + dais.width / 2, dais.y + dais.height / 2);
    const chest = { x: centre.x, y: centre.y - HORSE_CHEST_RISE };
    const g = this.add.graphics();
    layer.add(g);
    for (const s of structures) {
      if (s.type !== 'SNARE' || s.destroyed) continue;
      const base = gridToScreen(this.grid, s.x + 0.5, s.y + 0.5);
      const ring = { x: base.x, y: base.y - STAKE_RING_RISE };
      // The rope sags a little below the straight line between ring and horse.
      const sag = new Phaser.Math.Vector2((ring.x + chest.x) / 2, (ring.y + chest.y) / 2 + 14);
      const curve = new Phaser.Curves.QuadraticBezier(
        new Phaser.Math.Vector2(ring.x, ring.y), sag, new Phaser.Math.Vector2(chest.x, chest.y));
      const points = curve.getPoints(20);
      g.lineStyle(3.6, INK, 1).strokePoints(points, false);
      g.lineStyle(1.8, EMBER, 1).strokePoints(points, false);
    }
  }

  private drawStructure(layer: Phaser.GameObjects.Container, s: StructureView, walls: Set<string>): void {
    if (s.destroyed && s.type === 'FIRE_BRAZIER') {
      // A brazier put out: cold ash and a tipped bowl, its smoke thinning.
      const anchor = gridToScreen(this.grid, s.x, s.y);
      layer.add(placeArt(this, 'fire-brazier-out', anchor.x, anchor.y));
      return;
    }
    if (s.destroyed && s.type === 'SEAL_STONE') {
      // A broken seal: the snapped stump, its sigil dark, the chain slack on the ground.
      const anchor = gridToScreen(this.grid, s.x, s.y);
      layer.add(placeArt(this, 'seal-stone-broken', anchor.x, anchor.y));
      return;
    }
    if (s.destroyed && s.type === 'SNARE') {
      // A cut snare: the splintered stake with its rope lying frayed beside it.
      const anchor = gridToScreen(this.grid, s.x, s.y);
      layer.add(placeArt(this, 'snare-cut', anchor.x, anchor.y));
      return;
    }
    if (s.destroyed && (s.type === 'THORN_HEDGE' || s.type === 'THORN_GATE')) {
      // A broken hedge tile: trampled bramble on its bank, which troops walk over.
      const anchor = gridToScreen(this.grid, s.x, s.y);
      layer.add(placeArt(this, 'hedge-rubble', anchor.x, anchor.y));
      return;
    }
    if (s.destroyed && (s.type === 'WALL' || s.type === 'STOCKADE' || s.type === 'STOCKADE_GATE')) {
      // A broken wall: a low heap of its own blocks, which troops walk over; a broken stake,
      // splinters on its sill.
      const anchor = gridToScreen(this.grid, s.x, s.y);
      const rubble = s.type !== 'WALL' ? 'stockade-rubble'
        : raidDefender(this.view!.raid) === 'ASURA' ? 'asura-wall-rubble' : 'wall-rubble';
      layer.add(placeArt(this, rubble, anchor.x, anchor.y));
      return;
    }
    if (s.destroyed) {
      const g = this.add.graphics();
      layer.add(g);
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
    const faction = raidDefender(this.view!.raid);
    const placed = placeBuilding(this, layer, this.grid, s, s.width, s.height, walls, faction);
    // Standing buildings keep their camp-map motion: crops grow and the Sabha's flag waves. No
    // rope shift shows in a raid, so Vasuki stays at rest.
    const anim = buildingAnimation(s, false, faction);
    if (anim) {
      const a = { image: placed.image, anim };
      this.animated.push(a);
      // Start on the right frame now rather than waiting for the next update.
      this.showFrame(a, this.reducedMotion ? anim.still : frameAt(anim, this.time.now));
    }
    if (s.hp < s.maxHp) {
      // The health bar sits just above the drawing, over everything drawn before it.
      const bar = this.add.graphics();
      layer.add(bar);
      const barW = Math.max(28, s.width * 16);
      this.bar(bar, placed.centreX - barW / 2, placed.top + 2, barW, s.hp / s.maxHp, RED);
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
        // Devas face into the camp at first; the asuras guarding it face out.
        sprite.setData('facingLeft', f.side === 'DEFENDER');
      } else {
        // Face the way the fighter is moving; keep the last facing while it stands still.
        if (target.x < sprite.x - 0.5) sprite.setData('facingLeft', true);
        else if (target.x > sprite.x + 0.5) sprite.setData('facingLeft', false);
        this.tweens.killTweensOf(sprite);
        this.tweens.add({ targets: sprite, x: target.x, y: target.y, duration: GLIDE_MS, ease: 'Linear' });
      }
      sprite.setData('mode', this.modeOf(f, sprite));
      sprite.setData('gx', f.x);
      sprite.setData('gy', f.y);
      this.paintFighter(sprite, f);
      if (f.type === 'ASHMA_YANTRA' && sprite.getData('mode') === 'fight') this.throwStone(sprite, f);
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

  /**
   * What a fighter is doing since the last look: walking if it moved, raising its astra just after
   * a champion fired it, fighting if an enemy (or, for a raider, a building) is within reach, and
   * otherwise standing.
   */
  private modeOf(f: FighterView, sprite: Phaser.GameObjects.Container): FighterMode {
    const { raid } = this.view!;
    const a = raid.astra;
    if (f.champion && f.side === 'RAIDER' && a.used && a.firedAtTick !== null
      && raid.tick - a.firedAtTick <= ASTRA_POSE_TICKS) {
      return 'astra';
    }
    const gx = sprite.getData('gx') as number | undefined;
    const gy = sprite.getData('gy') as number | undefined;
    if (gx !== undefined && gy !== undefined && Math.hypot(f.x - gx, f.y - gy) > 0.02) return 'walk';
    const near = raid.fighters.some((o) => o.side !== f.side && Math.hypot(o.x - f.x, o.y - f.y) <= FIGHT_REACH);
    if (near) return 'fight';
    if (f.side === 'RAIDER') {
      const reach = f.type === 'ASHMA_YANTRA' ? THROW_REACH : BUILDING_REACH;
      const atBuilding = raid.structures.some((s) => !s.destroyed && edgeDistance(f, s) <= reach);
      if (atBuilding) return 'fight';
    }
    return 'idle';
  }

  private paintFighter(sprite: Phaser.GameObjects.Container, f: FighterView): void {
    sprite.removeAll(true);
    const base = fighterBase(f);
    sprite.setData('base', base);
    const mode = this.reducedMotion ? 'idle' : (sprite.getData('mode') as FighterMode);
    const key = fighterFrame(base, mode, this.time.now);
    const image = placeArt(this, key, 0, 0).setFlipX(sprite.getData('facingLeft') === true);
    sprite.setData('image', image);
    sprite.add(image);
    if (f.hp < f.maxHp) {
      const g = this.add.graphics();
      this.bar(g, -10, artTop(key, 0) - 2, 20, f.hp / f.maxHp, f.side === 'RAIDER' ? GREEN : RED);
      sprite.add(g);
    }
  }

  /**
   * A stone from a stone-thrower that is throwing: it arcs to the nearest wall in reach (or the
   * nearest building) and bursts there. Only drawn, every so often per thrower; the rules alone
   * decide the damage.
   */
  private throwStone(sprite: Phaser.GameObjects.Container, f: FighterView): void {
    if (this.reducedMotion) return;
    const last = (sprite.getData('lastThrow') as number | undefined) ?? -Infinity;
    if (this.time.now - last < THROW_EVERY_MS) return;
    const standing = this.view!.raid.structures.filter((s) => !s.destroyed && edgeDistance(f, s) <= THROW_REACH);
    const walls = standing.filter((s) => s.type === 'WALL');
    const pool = walls.length > 0 ? walls : standing;
    if (pool.length === 0) return;
    const target = pool.reduce((a, b) => (edgeDistance(f, b) < edgeDistance(f, a) ? b : a));
    sprite.setData('lastThrow', this.time.now);
    const from = { x: sprite.x, y: sprite.y - 30 };
    const to = gridToScreen(this.grid, target.x + target.width / 2, target.y + target.height / 2);
    const stone = placeArt(this, 'flying-stone-0', from.x, from.y).setScale(0.45).setDepth(10_000);
    stone.setFlipX(to.x < from.x);
    this.tweens.addCounter({
      from: 0,
      to: 1,
      duration: STONE_FLIGHT_MS,
      onUpdate: (tw) => {
        const t = tw.getValue() ?? 0;
        stone.setPosition(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t - Math.sin(Math.PI * t) * STONE_ARC);
      },
      onComplete: () => {
        stone.destroy();
        const burst = placeArt(this, 'flying-stone-1', to.x, to.y).setScale(0.5).setDepth(10_000);
        this.tweens.add({ targets: burst, alpha: 0, duration: 320, onComplete: () => burst.destroy() });
      },
    });
  }

  /** The astra's blast, played once when it lands. Not replayed for an old blast after a reload. */
  private drawBlast(): void {
    const { raid } = this.view!;
    const a = raid.astra;
    if (!a.used || a.x === null || a.y === null || a.firedAtTick === null) return;
    // Each blast plays once: from chapter five a raid can have up to three.
    const key = `${raid.id}:${a.fired ?? 1}:${a.firedAtTick}`;
    if (this.blastShownFor === key) return;
    this.blastShownFor = key;
    const ticksAgo = raid.tick - a.firedAtTick;
    if (ticksAgo * raid.tickMillis > 2_000) return;
    const c = gridToScreen(this.grid, a.x, a.y);
    const { w } = this.ellipse(a.radius);
    // The drawn blast: a spark, a ring of flame filling the blast circle, then embers; or for the
    // Vayavyastra a knot of wind, a whirl filling the circle, then settling dust.
    const keys = astraFrames(a.name);
    const ring = keys[0] === 'gust-0' ? GUST_RING_RX : BLAST_RING_RX;
    const scale = w / 2 / ring[2];
    const frames = keys.map((key) =>
      placeArt(this, key, c.x, c.y).setScale(scale).setVisible(false),
    );
    [0, 160, 420].forEach((at, i) => {
      this.time.delayedCall(at, () => {
        frames.forEach((frame, k) => frame.setVisible(k === i));
      });
    });
    this.tweens.add({
      targets: frames[2],
      alpha: 0,
      delay: 600,
      duration: 500,
      onComplete: () => frames.forEach((frame) => frame.destroy()),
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

/** Tiles from a fighter to the nearest edge of a building. */
function edgeDistance(f: { x: number; y: number }, s: StructureView): number {
  const cx = Math.min(Math.max(f.x, s.x), s.x + s.width);
  const cy = Math.min(Math.max(f.y, s.y), s.y + s.height);
  return Math.hypot(f.x - cx, f.y - cy);
}
