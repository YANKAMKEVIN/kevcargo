import { clamp, easeOutCubic } from '../core/math';
import type { Dir } from '../core/types';
import type { LevelDef } from '../data/levels';
import type { Palette } from '../data/worlds';
import type { MoveResult } from '../sim/rules';
import { gatesOpen } from '../sim/state';
import type { GameState } from '../sim/state';
import { drawContainer, drawIceCrate, drawPlanks, drawWallBlock, drawWoodCrate, rgba } from './painter';
import { CASCADE_PAS, ordreCascade } from './tampon';
import { bloom, dawnLift, drawRing, NightLayer, nightDepth, type Light } from './lighting';
import { Particles } from './particles';
import { drawDocker, drawGate, drawPlate, drawPontoon, drawWater } from './props';
import { drawLantern, drawLanternSlot, flameLevel, lanternRise, stride } from './lantern';

interface Tween {
  fx: number;
  fy: number;
  tx: number;
  ty: number;
  t0: number;
  dur: number;
}

interface CrateVis extends Tween {
  id: number;
  kind: 'bois' | 'glace';
  sinkAt: number | null;
}

const STEP_MS = 115;
const SLIDE_MS_PER_CELL = 55;

/** Rendu du plateau sur canvas : couches statiques en cache, entités animées par interpolation. */
export class BoardRenderer {
  private readonly ctx: CanvasRenderingContext2D;
  private def: LevelDef | null = null;
  private pal: Palette | null = null;
  private state: GameState | null = null;
  private floor: HTMLCanvasElement = document.createElement('canvas');
  private rows: HTMLCanvasElement[] = [];
  private s = 40;
  private ox = 0;
  private oy = 0;
  private depth = 12;
  private dpr = 1;
  private player: Tween & { face: Dir; pushUntil: number } = { fx: 0, fy: 0, tx: 0, ty: 0, t0: 0, dur: 1, face: 'D', pushUntil: 0 };
  private crates = new Map<number, CrateVis>();
  private pontoons = new Map<number, number>();
  private gateVis = 0;
  private cheerAt = 0;
  private shakeUntil = 0;
  readonly particles = new Particles();
  private readonly night = new NightLayer();
  /** Lanternes allumées (case → instant où la caisse s'y est posée). */
  private litSince = new Map<number, number>();
  private rings: { cell: number; at: number }[] = [];
  reducedMotion = false;
  private hint: { dirs: Dir[]; at: number } | null = null;

  constructor(private readonly canvas: HTMLCanvasElement) {
    const ctx = canvas.getContext('2d');
    if (!ctx) throw new Error('Canvas 2D indisponible');
    this.ctx = ctx;
  }

  setLevel(def: LevelDef, state: GameState, pal: Palette): void {
    this.def = def;
    this.pal = pal;
    this.cheerAt = 0;
    this.particles.list.length = 0;
    this.resize();
    this.snap(state);
  }

  /** Recalcule la taille des cases selon la place disponible, puis reconstruit les couches statiques. */
  resize(): void {
    const def = this.def;
    if (!def) return;
    const rect = this.canvas.getBoundingClientRect();
    this.dpr = Math.min(2, window.devicePixelRatio || 1);
    const W = Math.max(1, rect.width);
    const H = Math.max(1, rect.height);
    this.canvas.width = Math.round(W * this.dpr);
    this.canvas.height = Math.round(H * this.dpr);
    const { w, h } = def.level;
    this.s = Math.floor(clamp(Math.min(W / w, (H - 8) / (h + 0.35)), 18, 104));
    this.depth = Math.round(this.s * 0.3);
    this.ox = Math.round((W - w * this.s) / 2);
    this.oy = Math.round((H - h * this.s + this.depth) / 2);
    this.buildStatic();
  }

  private buildStatic(): void {
    const def = this.def;
    const pal = this.pal;
    if (!def || !pal) return;
    const { w, h } = def.level;
    const s = this.s;
    const lv = def.level;
    const make = (cw: number, ch: number) => {
      const c = document.createElement('canvas');
      c.width = Math.round(cw * this.dpr);
      c.height = Math.round(ch * this.dpr);
      const x = c.getContext('2d') as CanvasRenderingContext2D;
      x.scale(this.dpr, this.dpr);
      return { c, x };
    };
    const f = make(w * s, h * s + this.depth);
    // Un mur n'est dessiné que s'il touche le quai (8 voisins) : la silhouette suit les quais, le reste est la mer.
    const shown = (i: number): boolean => {
      if (lv.outside[i]) return false;
      if (!lv.wall[i]) return true;
      const x0 = i % w;
      const y0 = Math.floor(i / w);
      for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
        const x1 = x0 + dx;
        const y1 = y0 + dy;
        if (x1 < 0 || y1 < 0 || x1 >= w || y1 >= h) continue;
        if (!lv.wall[y1 * w + x1]) return true;
      }
      return false;
    };
    // ombre portée du quai sur la mer
    for (let i = 0; i < w * h; i++) {
      if (!shown(i)) continue;
      const x = (i % w) * s;
      const y = Math.floor(i / w) * s + this.depth;
      f.x.fillStyle = 'rgba(5,10,25,0.35)';
      f.x.fillRect(x + s * 0.12, y + s * 0.18, s, s);
    }
    for (let i = 0; i < w * h; i++) {
      if ((lv.wall[i] && !shown(i)) || (lv.waterBit[i] ?? -1) >= 0) continue;
      drawPlanks(f.x, (i % w) * s, Math.floor(i / w) * s + this.depth, s, pal, i + def.world * 1000);
    }
    this.floor = f.c;
    this.rows = [];
    for (let y = 0; y < h; y++) {
      const r = make(w * s, s + this.depth);
      for (let x = 0; x < w; x++) {
        const i = y * w + x;
        if (!lv.wall[i] || !shown(i)) continue;
        const below = y + 1 < h ? y * w + w + x : -1;
        const front = below < 0 || !lv.wall[below] || !shown(below);
        const border = x === 0 || y === 0 || x === w - 1 || y === h - 1 || [i - 1, i + 1, i - w, i + w].some((j) => !shown(j));
        if (border) drawWallBlock(r.x, x * s, this.depth, s, this.depth, pal, i * 7 + def.world, front);
        else drawContainer(r.x, x * s, this.depth, s, this.depth, i * 13 + def.world, front);
      }
      this.rows.push(r.c);
    }
  }

  private cx(cell: number): number {
    return cell % (this.def?.level.w ?? 1);
  }

  private cy(cell: number): number {
    return Math.floor(cell / (this.def?.level.w ?? 1));
  }

  /** Place toutes les entités sans animation (départ, annulation, recommencer). */
  snap(state: GameState): void {
    this.state = state;
    const now = performance.now();
    const p = state.player;
    Object.assign(this.player, { fx: this.cx(p), fy: this.cy(p), tx: this.cx(p), ty: this.cy(p), t0: now, dur: 1 });
    this.crates.clear();
    for (const c of state.crates) {
      this.crates.set(c.id, { id: c.id, kind: c.kind, fx: this.cx(c.pos), fy: this.cy(c.pos), tx: this.cx(c.pos), ty: this.cy(c.pos), t0: now, dur: 1, sinkAt: null });
    }
    this.pontoons.clear();
    const lv = this.def?.level;
    if (lv) for (const wc of lv.waterCells) if (state.filled & (1 << (lv.waterBit[wc] ?? 0))) this.pontoons.set(wc, -1e9);
    this.gateVis = lv && gatesOpen(lv, state) ? 1 : 0;
    // Lanternes déjà couvertes : allumées sans éclat (départ, annulation).
    this.litSince.clear();
    this.rings = [];
    if (lv) for (const c of state.crates) if (lv.goal[c.pos]) this.litSince.set(c.pos, -1e9);
  }

  /** Anime un pas joué. */
  onMove(r: MoveResult): void {
    const now = performance.now();
    const pos = (t: Tween, now2: number) => {
      const k = easeOutCubic(clamp((now2 - t.t0) / t.dur, 0, 1));
      return { x: t.fx + (t.tx - t.fx) * k, y: t.fy + (t.ty - t.fy) * k };
    };
    const cur = pos(this.player, now);
    Object.assign(this.player, { fx: cur.x, fy: cur.y, tx: this.cx(r.to), ty: this.cy(r.to), t0: now, dur: this.reducedMotion ? 1 : STEP_MS, face: r.dir });
    if (r.push) {
      this.player.pushUntil = now + 200;
      const cv = this.crates.get(r.push.id);
      if (cv) {
        const cp = pos(cv, now);
        const dur = this.reducedMotion ? 1 : r.push.kind === 'glace' ? STEP_MS + SLIDE_MS_PER_CELL * (r.push.distance - 1) : STEP_MS;
        Object.assign(cv, { fx: cp.x, fy: cp.y, tx: this.cx(r.push.to), ty: this.cy(r.push.to), t0: now, dur });
        if (r.push.sank) {
          cv.sinkAt = now + dur;
          this.pontoons.set(r.push.to, now + dur);
        }
        this.dust(r.push.from, r.push.kind === 'glace' ? '#dff6ff' : '#e9c99a', 5);
      }
    }
    this.state = r.state;
    this.hint = null;
  }

  /** Affiche les prochains pas conseillés (flèches lumineuses) pendant quelques secondes. */
  showHint(dirs: Dir[]): void {
    this.hint = { dirs, at: performance.now() };
  }

  private drawHint(ctx: CanvasRenderingContext2D, now: number): void {
    const h = this.hint;
    const st = this.state;
    const pal = this.pal;
    if (!h || !st || !pal) return;
    const age = (now - h.at) / 1000;
    if (age > 3.2) { this.hint = null; return; }
    const s = this.s;
    let x = this.cx(st.player) + 0.5;
    let y = this.cy(st.player) + 0.5;
    const D: Record<Dir, [number, number]> = { U: [0, -1], D: [0, 1], L: [-1, 0], R: [1, 0] };
    h.dirs.forEach((d, i) => {
      const [dx, dy] = D[d];
      const a = Math.max(0, Math.min(1, (3.2 - age) * 2)) * (0.9 - i * 0.22) * (0.75 + 0.25 * Math.sin(now / 140 - i));
      ctx.save();
      ctx.translate((x + dx * 0.55) * s, (y + dy * 0.55) * s);
      ctx.rotate(Math.atan2(dy, dx));
      ctx.fillStyle = rgba(pal.accent, a);
      ctx.beginPath();
      ctx.moveTo(s * 0.22, 0);
      ctx.lineTo(-s * 0.14, -s * 0.18);
      ctx.lineTo(-s * 0.06, 0);
      ctx.lineTo(-s * 0.14, s * 0.18);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
      x += dx;
      y += dy;
    });
  }

  /**
   * Quai rangé : les lanternes se rallument une à une de gauche à droite (éclat, onde, étincelles),
   * pendant que le voile de nuit se lève. Renvoie le nombre de lanternes de la cascade.
   */
  cheer(): number {
    const now = performance.now();
    this.cheerAt = now;
    if (!this.def || !this.pal) return 0;
    const goals = this.def.level.goals;
    ordreCascade(goals.map((g) => ({ x: this.cx(g), y: this.cy(g) }))).forEach((i, k) => {
      const g = goals[i] as number;
      const at = now + (this.reducedMotion ? 0 : k * CASCADE_PAS);
      this.litSince.set(g, at);
      this.rings.push({ cell: g, at });
      window.setTimeout(() => { if (this.pal) this.dust(g, this.pal.accent, 12, 'etincelle'); }, at - now);
    });
    return goals.length;
  }

  bump(): void {
    if (!this.reducedMotion) this.shakeUntil = performance.now() + 140;
  }

  dust(cell: number, color: string, n: number, kind: 'poussiere' | 'etincelle' | 'goutte' = 'poussiere'): void {
    const x = this.ox + (this.cx(cell) + 0.5) * this.s;
    const y = this.oy + (this.cy(cell) + 0.75) * this.s;
    this.particles.burst(x, y, n, kind, color, this.s * 2.2, this.s * 0.05);
  }

  splash(cell: number): void {
    this.dust(cell, '#cdeffd', 14, 'goutte');
  }

  /** Case du plateau sous un point écran, ou -1. */
  cellAt(clientX: number, clientY: number): number {
    const def = this.def;
    if (!def) return -1;
    const rect = this.canvas.getBoundingClientRect();
    const x = Math.floor((clientX - rect.left - this.ox) / this.s);
    const y = Math.floor((clientY - rect.top - this.oy) / this.s);
    if (x < 0 || y < 0 || x >= def.level.w || y >= def.level.h) return -1;
    return y * def.level.w + x;
  }

  /** Centre d'une case en coordonnées écran (tests, aide). */
  cellCenter(cell: number): { x: number; y: number } {
    const rect = this.canvas.getBoundingClientRect();
    return { x: rect.left + this.ox + (this.cx(cell) + 0.5) * this.s, y: rect.top + this.oy + (this.cy(cell) + 0.5) * this.s };
  }

  /** Une animation est-elle en cours (pour cadencer les entrées) ? */
  busy(now = performance.now()): boolean {
    if (now < this.player.t0 + this.player.dur) return true;
    for (const c of this.crates.values()) if (now < c.t0 + c.dur) return true;
    return false;
  }

  /** Voile de nuit percé par la lanterne de Kev et celles du quai ; éclat quand une lanterne s'allume. */
  private drawNight(ctx: CanvasRenderingContext2D, now: number, px: number, py: number, litCells: Set<number>): void {
    const def = this.def;
    const pal = this.pal;
    if (!def || !pal) return;
    const s = this.s;
    const at = (cx: number, cy: number) => ({ x: this.ox + (cx + 0.5) * s, y: this.oy + (cy + 0.5) * s });
    for (const g of def.level.goals) {
      if (litCells.has(g)) {
        if (!this.litSince.has(g)) {
          this.litSince.set(g, now);
          this.rings.push({ cell: g, at: now });
          this.dust(g, pal.accent, 12, 'etincelle');
        }
      } else this.litSince.delete(g);
    }
    const lights: Light[] = [];
    const kev = at(px, py);
    lights.push({ x: kev.x, y: kev.y - s * 0.2, r: s * 1.9, power: 0.85, warmth: 0.3 });
    for (const g of def.level.goals) {
      const p = at(this.cx(g), this.cy(g));
      const since = this.litSince.get(g);
      if (since === undefined) {
        const pulse = (Math.sin(now / 420 + g) + 1) / 2;
        lights.push({ ...p, r: s * 0.95, power: 0.5 + pulse * 0.15, warmth: 0.2 });
      } else {
        const b = bloom(now - since, this.reducedMotion);
        lights.push({ ...p, r: s * (1.2 + 1.5 * b), power: 1, warmth: Math.min(1, 0.8 * b) });
      }
    }
    const depth = nightDepth(def.world) * (this.cheerAt ? dawnLift(now - this.cheerAt) : 1);
    const W = this.canvas.width / this.dpr;
    const H = this.canvas.height / this.dpr;
    this.night.draw(ctx, W, H, depth, lights, pal.glow);
    if (this.reducedMotion) { this.rings = []; return; }
    this.rings = this.rings.filter((r) => {
      if (now < r.at) return true;
      const p = at(this.cx(r.cell), this.cy(r.cell));
      return drawRing(ctx, p.x, p.y, s, now - r.at, pal.accent);
    });
  }

  /** Lanternes allumées en ce moment (tests). */
  litCount(): number {
    return this.litSince.size;
  }

  frame(now: number, dt: number): void {
    const def = this.def;
    const pal = this.pal;
    const st = this.state;
    if (!def || !pal || !st) return;
    const ctx = this.ctx;
    const t = now / 1000;
    const s = this.s;
    const lv = def.level;
    const { w, h } = lv;
    ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
    ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
    let sx = 0;
    if (now < this.shakeUntil) sx = Math.sin(now * 0.12) * s * 0.04;
    ctx.translate(this.ox + sx, this.oy);
    ctx.drawImage(this.floor, 0, -this.depth, w * s, h * s + this.depth);
    const open = gatesOpen(lv, st);
    this.gateVis += ((open ? 1 : 0) - this.gateVis) * Math.min(1, dt * (this.reducedMotion ? 60 : 12));
    const occupied = new Set(st.crates.map((c) => c.pos));
    // sol animé : eau, pontons, marques, plaques
    for (const wc of lv.waterCells) {
      const x = (wc % w) * s;
      const y = Math.floor(wc / w) * s;
      const at = this.pontoons.get(wc);
      if (at !== undefined && now >= at) drawPontoon(ctx, x, y, s, pal, t, (now - at) / 1000);
      else drawWater(ctx, x, y, s, pal, t, wc);
    }
    for (const g of lv.goals) drawLanternSlot(ctx, (g % w) * s, Math.floor(g / w) * s, s, pal.accent, t, g, this.reducedMotion);
    for (const p of lv.plates) drawPlate(ctx, (p % w) * s, Math.floor(p / w) * s, s, occupied.has(p) || st.player === p, pal);
    // rangées de l'arrière vers l'avant
    const ents: { y: number; draw: () => void }[] = [];
    const litCells = new Set<number>();
    // lanternes éteintes, posées au sol (dessinées avant les caisses qui glissent dessus)
    for (const g of lv.goals) {
      if (occupied.has(g)) continue;
      const gx = g % w;
      const gy = Math.floor(g / w);
      ents.push({ y: gy, draw: () => drawLantern(ctx, (gx + 0.5) * s, (gy + 0.72) * s, s * 0.5, flameLevel(false, t, g), pal.glow) });
    }
    for (const cv of this.crates.values()) {
      const k = easeOutCubic(clamp((now - cv.t0) / cv.dur, 0, 1));
      const x = cv.fx + (cv.tx - cv.fx) * k;
      const y = cv.fy + (cv.ty - cv.fy) * k;
      if (cv.sinkAt !== null && now >= cv.sinkAt) {
        const age = now - cv.sinkAt;
        if (age < 16) this.splash(Math.round(cv.ty) * w + Math.round(cv.tx));
        this.crates.delete(cv.id);
        continue;
      }
      const cell = Math.round(cv.ty) * w + Math.round(cv.tx);
      const lit = k >= 1 && !!lv.goal[cell];
      if (lit) litCells.add(cell);
      ents.push({ y, draw: () => {
        if (cv.kind === 'bois') drawWoodCrate(ctx, x * s, y * s, s, this.depth, lit, pal.glow);
        else drawIceCrate(ctx, x * s, y * s, s, this.depth, lit, pal.glow, t);
        if (!lit) return;
        // la lanterne monte sur la caisse et s'embrase
        const rise = lanternRise(now - (this.litSince.get(cell) ?? now), this.reducedMotion);
        const top = y * s - this.depth + s * 0.08;
        drawLantern(ctx, (x + 0.5) * s, top + s * 0.62, s * 0.62 * Math.max(0.05, rise), flameLevel(true, t, cell), pal.glow);
      } });
    }
    const pk = easeOutCubic(clamp((now - this.player.t0) / this.player.dur, 0, 1));
    const px = this.player.fx + (this.player.tx - this.player.fx) * pk;
    const py = this.player.fy + (this.player.ty - this.player.fy) * pk;
    const pushT = clamp((this.player.pushUntil - now) / 200, 0, 1);
    const cheer = this.cheerAt ? clamp((now - this.cheerAt) / 1200, 0, 1) : 0;
    ents.push({ y: py + 0.01, draw: () => drawDocker(ctx, px * s, py * s, s, this.player.face, t, pushT, cheer > 0 && cheer < 1 ? cheer : 0, this.reducedMotion ? 0 : stride(pk)) });
    for (let y = 0; y < h; y++) {
      const row = this.rows[y];
      if (row) ctx.drawImage(row, 0, (y - 1) * s + s - this.depth, w * s, s + this.depth);
      for (let x = 0; x < w; x++) {
        const i = y * w + x;
        if (lv.gate[i]) drawGate(ctx, x * s, y * s, s, this.depth, Math.max(this.gateVis, occupied.has(i) || st.player === i ? 1 : 0), pal);
      }
      for (const e of ents) if (Math.ceil(e.y - 0.001) === y) e.draw();
    }
    this.drawHint(ctx, now);
    ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
    this.drawNight(ctx, now, px, py, litCells);
    this.particles.update(dt);
    this.particles.draw(ctx);
  }
}
