import type { Palette } from '../data/worlds';

/** Fonctions de dessin « peint » : dégradés doux, grain, ombres portées. Toutes en coordonnées pixel. */

export function hash(n: number): number {
  let x = (n ^ 0x9e3779b9) >>> 0;
  x = Math.imul(x ^ (x >>> 16), 0x85ebca6b);
  x = Math.imul(x ^ (x >>> 13), 0xc2b2ae35);
  return ((x ^ (x >>> 16)) >>> 0) / 4294967296;
}

export function shade(hex: string, amt: number): string {
  const n = parseInt(hex.slice(1), 16);
  const f = (c: number) => Math.max(0, Math.min(255, Math.round(amt >= 0 ? c + (255 - c) * amt : c * (1 + amt))));
  const r = f((n >> 16) & 255);
  const g = f((n >> 8) & 255);
  const b = f(n & 255);
  return `rgb(${r},${g},${b})`;
}

export function rgba(hex: string, a: number): string {
  const n = parseInt(hex.slice(1), 16);
  return `rgba(${(n >> 16) & 255},${(n >> 8) & 255},${n & 255},${a})`;
}

export function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number): void {
  const rr = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + rr, y);
  ctx.arcTo(x + w, y, x + w, y + h, rr);
  ctx.arcTo(x + w, y + h, x, y + h, rr);
  ctx.arcTo(x, y + h, x, y, rr);
  ctx.arcTo(x, y, x + w, y, rr);
  ctx.closePath();
}

/** Planches de quai : trois lattes par case, teinte et veinage variables. */
export function drawPlanks(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, pal: Palette, seed: number): void {
  const lath = s / 3;
  for (let k = 0; k < 3; k++) {
    const t = hash(seed * 7 + k);
    ctx.fillStyle = shade(pal.plank, (t - 0.5) * 0.18);
    ctx.fillRect(x, y + k * lath, s, lath);
    ctx.strokeStyle = rgba(pal.plankDark, 0.35);
    ctx.lineWidth = Math.max(1, s * 0.012);
    ctx.beginPath();
    for (let g = 0; g < 2; g++) {
      const gy = y + k * lath + lath * (0.3 + 0.4 * hash(seed * 13 + k * 3 + g));
      ctx.moveTo(x + s * 0.05, gy);
      ctx.bezierCurveTo(x + s * 0.35, gy - s * 0.02, x + s * 0.65, gy + s * 0.02, x + s * 0.95, gy);
    }
    ctx.stroke();
    // joint de latte
    ctx.fillStyle = rgba(pal.plankDark, 0.7);
    ctx.fillRect(x, y + (k + 1) * lath - Math.max(1, s * 0.02), s, Math.max(1, s * 0.02));
    const cut = x + s * (0.2 + 0.6 * hash(seed * 31 + k));
    ctx.fillRect(cut, y + k * lath, Math.max(1, s * 0.018), lath);
    // clous
    ctx.fillStyle = rgba('#2a1d14', 0.5);
    ctx.beginPath();
    ctx.arc(cut - s * 0.05, y + k * lath + lath / 2, s * 0.018, 0, Math.PI * 2);
    ctx.arc(cut + s * 0.07, y + k * lath + lath / 2, s * 0.018, 0, Math.PI * 2);
    ctx.fill();
  }
}

/** Bloc de quai en pierre vu de trois quarts : face avant + dessus. */
export function drawWallBlock(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, depth: number, pal: Palette, seed: number, frontVisible: boolean): void {
  if (frontVisible) {
    const g = ctx.createLinearGradient(0, y + s - depth, 0, y + s);
    g.addColorStop(0, shade(pal.wall, -0.1));
    g.addColorStop(1, shade(pal.wall, -0.45));
    ctx.fillStyle = g;
    ctx.fillRect(x, y + s - depth, s, depth);
    ctx.strokeStyle = rgba('#000000', 0.25);
    ctx.lineWidth = Math.max(1, s * 0.015);
    ctx.beginPath();
    const off = hash(seed) * s * 0.5;
    ctx.moveTo(x + off + s * 0.25, y + s - depth);
    ctx.lineTo(x + off + s * 0.25, y + s);
    ctx.stroke();
  }
  const top = y - depth;
  const g2 = ctx.createLinearGradient(x, top, x + s, top + s);
  g2.addColorStop(0, shade(pal.wallTop, 0.12 + hash(seed * 3) * 0.06));
  g2.addColorStop(1, shade(pal.wallTop, -0.12));
  ctx.fillStyle = g2;
  ctx.fillRect(x, top, s, s);
  // pierres
  ctx.strokeStyle = rgba('#000000', 0.18);
  ctx.lineWidth = Math.max(1, s * 0.014);
  ctx.beginPath();
  const mid = top + s * (0.45 + hash(seed * 5) * 0.1);
  ctx.moveTo(x, mid);
  ctx.lineTo(x + s, mid);
  const v1 = x + s * (0.3 + hash(seed * 7) * 0.4);
  ctx.moveTo(v1, top);
  ctx.lineTo(v1, mid);
  const v2 = x + s * (0.2 + hash(seed * 11) * 0.6);
  ctx.moveTo(v2, mid);
  ctx.lineTo(v2, top + s);
  ctx.stroke();
  // mousse / reflet
  ctx.fillStyle = rgba('#ffffff', 0.06);
  ctx.fillRect(x, top, s, s * 0.08);
  if (hash(seed * 17) < 0.3) {
    ctx.fillStyle = rgba('#7aa35a', 0.35);
    ctx.beginPath();
    ctx.ellipse(x + s * hash(seed * 19), top + s * 0.9, s * 0.18, s * 0.07, 0, 0, Math.PI * 2);
    ctx.fill();
  }
}

/** Ombre douce au sol. */
export function softShadow(ctx: CanvasRenderingContext2D, cx: number, cy: number, rx: number, ry: number, a: number): void {
  const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, rx);
  g.addColorStop(0, `rgba(10,8,20,${a})`);
  g.addColorStop(1, 'rgba(10,8,20,0)');
  ctx.fillStyle = g;
  ctx.save();
  ctx.translate(cx, cy);
  ctx.scale(1, ry / rx);
  ctx.translate(-cx, -cy);
  ctx.beginPath();
  ctx.arc(cx, cy, rx, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

/** Caisse de bois (lit = posée sur une lanterne). */
export function drawWoodCrate(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, depth: number, lit: boolean, glow: string): void {
  const m = s * 0.08;
  const w = s - 2 * m;
  const top = y - depth + m;
  softShadow(ctx, x + s / 2, y + s * 0.82, s * 0.48, s * 0.18, 0.45);
  // face avant
  const fg = ctx.createLinearGradient(0, top + w, 0, top + w + depth);
  fg.addColorStop(0, '#8a5a30');
  fg.addColorStop(1, '#5b3a1e');
  ctx.fillStyle = fg;
  roundRect(ctx, x + m, top + w - s * 0.05, w, depth + s * 0.05, s * 0.06);
  ctx.fill();
  // dessus
  const tg = ctx.createLinearGradient(x, top, x + w, top + w);
  tg.addColorStop(0, '#e2a96a');
  tg.addColorStop(1, '#b07440');
  ctx.fillStyle = tg;
  roundRect(ctx, x + m, top, w, w, s * 0.07);
  ctx.fill();
  // cadre
  ctx.strokeStyle = '#6e4423';
  ctx.lineWidth = s * 0.06;
  roundRect(ctx, x + m + s * 0.03, top + s * 0.03, w - s * 0.06, w - s * 0.06, s * 0.05);
  ctx.stroke();
  // croix
  ctx.lineWidth = s * 0.07;
  ctx.strokeStyle = '#8c5a2e';
  ctx.beginPath();
  ctx.moveTo(x + m + s * 0.1, top + s * 0.1);
  ctx.lineTo(x + m + w - s * 0.1, top + w - s * 0.1);
  ctx.stroke();
  ctx.strokeStyle = rgba('#ffffff', 0.18);
  ctx.lineWidth = s * 0.02;
  ctx.beginPath();
  ctx.moveTo(x + m + s * 0.12, top + s * 0.08);
  ctx.lineTo(x + m + w - s * 0.08, top + w - s * 0.12);
  ctx.stroke();
  // pochoir
  ctx.fillStyle = rgba('#3d2614', 0.35);
  ctx.font = `700 ${Math.round(s * 0.16)}px Nunito, sans-serif`;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText('K', x + s * 0.72, top + s * 0.28);
  if (lit) {
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    ctx.strokeStyle = rgba(glow, 0.75);
    ctx.lineWidth = s * 0.05;
    roundRect(ctx, x + m - s * 0.02, top - s * 0.02, w + s * 0.04, w + depth + s * 0.04, s * 0.09);
    ctx.stroke();
    ctx.restore();
  }
}

/** Caisse de glace translucide. */
export function drawIceCrate(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, depth: number, lit: boolean, glow: string, t: number): void {
  const m = s * 0.08;
  const w = s - 2 * m;
  const top = y - depth + m;
  softShadow(ctx, x + s / 2, y + s * 0.82, s * 0.46, s * 0.16, 0.3);
  ctx.fillStyle = 'rgba(70,140,190,0.75)';
  roundRect(ctx, x + m, top + w - s * 0.05, w, depth + s * 0.05, s * 0.08);
  ctx.fill();
  const tg = ctx.createLinearGradient(x, top, x + w, top + w);
  tg.addColorStop(0, 'rgba(235,252,255,0.95)');
  tg.addColorStop(0.5, 'rgba(160,220,245,0.9)');
  tg.addColorStop(1, 'rgba(95,170,215,0.9)');
  ctx.fillStyle = tg;
  roundRect(ctx, x + m, top, w, w, s * 0.1);
  ctx.fill();
  ctx.strokeStyle = 'rgba(255,255,255,0.8)';
  ctx.lineWidth = s * 0.03;
  roundRect(ctx, x + m + s * 0.05, top + s * 0.05, w - s * 0.1, w - s * 0.1, s * 0.07);
  ctx.stroke();
  // fissures et reflet qui scintille
  ctx.strokeStyle = 'rgba(255,255,255,0.55)';
  ctx.lineWidth = s * 0.015;
  ctx.beginPath();
  ctx.moveTo(x + s * 0.3, top + s * 0.25);
  ctx.lineTo(x + s * 0.45, top + s * 0.42);
  ctx.lineTo(x + s * 0.4, top + s * 0.58);
  ctx.moveTo(x + s * 0.45, top + s * 0.42);
  ctx.lineTo(x + s * 0.62, top + s * 0.46);
  ctx.stroke();
  const sh = (Math.sin(t * 1.7 + x * 0.05) + 1) / 2;
  ctx.fillStyle = `rgba(255,255,255,${0.25 + sh * 0.45})`;
  ctx.beginPath();
  ctx.ellipse(x + s * 0.32, top + s * 0.2, s * 0.12, s * 0.04, -0.5, 0, Math.PI * 2);
  ctx.fill();
  if (lit) {
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    ctx.strokeStyle = rgba(glow, 0.8);
    ctx.lineWidth = s * 0.05;
    roundRect(ctx, x + m - s * 0.02, top - s * 0.02, w + s * 0.04, w + depth + s * 0.04, s * 0.11);
    ctx.stroke();
    ctx.restore();
  }
}

const CONTAINER_COLORS = ['#b8433a', '#2f7f8f', '#d08a2e', '#3f5fa8', '#5d8a4a'];

/** Obstacle intérieur : conteneur métallique nervuré ou pile de tonneaux (distinct des caisses à pousser). */
export function drawContainer(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, depth: number, seed: number, frontVisible: boolean): void {
  const kind = hash(seed * 23) < 0.7 ? 'conteneur' : 'tonneaux';
  if (kind === 'tonneaux') {
    softShadow(ctx, x + s / 2, y + s * 0.7, s * 0.55, s * 0.3, 0.5);
    const spots: [number, number][] = [[0.28, 0.3], [0.72, 0.3], [0.5, 0.68]];
    for (const [px, py] of spots) {
      const cx = x + s * px;
      const cy = y - depth * 0.6 + s * py;
      ctx.fillStyle = '#4a2e1a';
      ctx.fillRect(cx - s * 0.21, cy, s * 0.42, depth * 0.9);
      const g = ctx.createRadialGradient(cx - s * 0.06, cy - s * 0.06, s * 0.02, cx, cy, s * 0.22);
      g.addColorStop(0, '#a8744a');
      g.addColorStop(1, '#5e3b22');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.arc(cx, cy, s * 0.21, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#2d1c10';
      ctx.lineWidth = s * 0.03;
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(cx, cy, s * 0.12, 0, Math.PI * 2);
      ctx.stroke();
    }
    return;
  }
  const col = CONTAINER_COLORS[Math.floor(hash(seed * 29) * CONTAINER_COLORS.length)] ?? '#b8433a';
  const top = y - depth;
  if (frontVisible) {
    const fg = ctx.createLinearGradient(0, y + s - depth, 0, y + s);
    fg.addColorStop(0, shade(col, -0.25));
    fg.addColorStop(1, shade(col, -0.55));
    ctx.fillStyle = fg;
    ctx.fillRect(x + s * 0.02, y + s - depth, s * 0.96, depth);
    ctx.fillStyle = rgba('#000000', 0.2);
    for (let k = 1; k < 6; k++) ctx.fillRect(x + (s * k) / 6, y + s - depth, Math.max(1, s * 0.02), depth);
  }
  const tg = ctx.createLinearGradient(x, top, x + s, top + s);
  tg.addColorStop(0, shade(col, 0.15));
  tg.addColorStop(1, shade(col, -0.15));
  ctx.fillStyle = tg;
  ctx.fillRect(x + s * 0.02, top, s * 0.96, s);
  ctx.fillStyle = rgba('#000000', 0.16);
  for (let k = 1; k < 6; k++) ctx.fillRect(x + s * 0.02, top + (s * k) / 6, s * 0.96, Math.max(1, s * 0.025));
  ctx.fillStyle = rgba('#ffffff', 0.12);
  ctx.fillRect(x + s * 0.02, top, s * 0.96, s * 0.05);
  ctx.strokeStyle = shade(col, -0.45);
  ctx.lineWidth = Math.max(1, s * 0.03);
  ctx.strokeRect(x + s * 0.04, top + s * 0.02, s * 0.92, s * 0.96);
}
