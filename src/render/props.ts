import type { Dir } from '../core/types';
import type { Palette } from '../data/worlds';
import { hash, rgba, roundRect, shade, softShadow } from './painter';

/** Eau ouverte : fond profond + rides animées. */
export function drawWater(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, pal: Palette, t: number, seed: number): void {
  const g = ctx.createLinearGradient(x, y, x, y + s);
  g.addColorStop(0, shade(pal.sea, -0.05));
  g.addColorStop(1, shade(pal.sea, 0.3));
  ctx.fillStyle = g;
  ctx.fillRect(x, y, s, s);
  // ombre du bord de quai et liseré d'écume
  ctx.fillStyle = 'rgba(0,10,20,0.35)';
  ctx.fillRect(x, y, s, s * 0.14);
  ctx.fillStyle = 'rgba(230,250,255,0.18)';
  ctx.fillRect(x, y + s * 0.14, s, Math.max(1, s * 0.03));
  ctx.strokeStyle = 'rgba(210,245,255,0.4)';
  ctx.lineWidth = Math.max(1, s * 0.025);
  ctx.beginPath();
  for (let k = 0; k < 3; k++) {
    const ph = t * (0.8 + hash(seed + k) * 0.6) + hash(seed * 3 + k) * 6;
    const wy = y + s * (0.25 + k * 0.25) + Math.sin(ph) * s * 0.03;
    const wx = x + s * (0.1 + 0.3 * hash(seed * 5 + k)) + Math.cos(ph * 0.7) * s * 0.05;
    ctx.moveTo(wx, wy);
    ctx.quadraticCurveTo(wx + s * 0.12, wy - s * 0.05, wx + s * 0.25, wy);
  }
  ctx.stroke();
}

/** Ponton : caisse coulée affleurant, bois mouillé. */
export function drawPontoon(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, pal: Palette, t: number, age: number): void {
  drawWater(ctx, x, y, s, pal, t, x * 31 + y);
  const m = s * 0.06;
  ctx.fillStyle = '#5a3d24';
  roundRect(ctx, x + m, y + m, s - 2 * m, s - 2 * m, s * 0.06);
  ctx.fill();
  ctx.strokeStyle = '#3c2817';
  ctx.lineWidth = s * 0.05;
  roundRect(ctx, x + m + s * 0.04, y + m + s * 0.04, s - 2 * m - s * 0.08, s - 2 * m - s * 0.08, s * 0.04);
  ctx.stroke();
  ctx.fillStyle = 'rgba(160,220,240,0.12)';
  ctx.fillRect(x + m, y + m, s - 2 * m, s * 0.1);
  if (age < 1.2) {
    const k = age / 1.2;
    ctx.strokeStyle = `rgba(220,250,255,${0.6 * (1 - k)})`;
    ctx.lineWidth = s * 0.04;
    ctx.beginPath();
    ctx.ellipse(x + s / 2, y + s / 2, s * (0.45 + k * 0.4), s * (0.3 + k * 0.25), 0, 0, Math.PI * 2);
    ctx.stroke();
  }
}

/** Plaque de pression en laiton. */
export function drawPlate(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, pressed: boolean, pal: Palette): void {
  const cx = x + s / 2;
  const cy = y + s / 2;
  ctx.fillStyle = 'rgba(0,0,0,0.35)';
  ctx.beginPath();
  ctx.ellipse(cx, cy + s * 0.04, s * 0.36, s * 0.3, 0, 0, Math.PI * 2);
  ctx.fill();
  const g = ctx.createLinearGradient(x, y, x + s, y + s);
  g.addColorStop(0, pressed ? '#c99a3e' : '#f4d27a');
  g.addColorStop(1, pressed ? '#7a5a1e' : '#a87a2c');
  ctx.fillStyle = g;
  ctx.beginPath();
  ctx.ellipse(cx, cy - (pressed ? 0 : s * 0.04), s * 0.34, s * 0.28, 0, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = 'rgba(60,40,10,0.6)';
  ctx.lineWidth = s * 0.03;
  ctx.beginPath();
  ctx.ellipse(cx, cy - (pressed ? 0 : s * 0.04), s * 0.2, s * 0.16, 0, 0, Math.PI * 2);
  ctx.stroke();
  if (pressed) {
    ctx.fillStyle = rgba(pal.glow, 0.5);
    ctx.beginPath();
    ctx.arc(cx, cy, s * 0.08, 0, Math.PI * 2);
    ctx.fill();
  }
}

/** Vanne : herse de fer (fermée) ou rainure ouverte. `open` de 0 (fermée) à 1 (ouverte), animé. */
export function drawGate(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, depth: number, open: number, pal: Palette): void {
  ctx.fillStyle = 'rgba(0,0,0,0.35)';
  ctx.fillRect(x + s * 0.05, y + s * 0.42, s * 0.9, s * 0.16);
  ctx.fillStyle = shade(pal.wall, -0.2);
  ctx.fillRect(x, y - depth * 0.2, s * 0.1, s + depth * 0.2);
  ctx.fillRect(x + s * 0.9, y - depth * 0.2, s * 0.1, s + depth * 0.2);
  if (open >= 0.98) return;
  const h = (s + depth) * (1 - open);
  const top = y + s - h;
  const g = ctx.createLinearGradient(x, 0, x + s, 0);
  g.addColorStop(0, '#5d6b78');
  g.addColorStop(0.5, '#9aa9b6');
  g.addColorStop(1, '#4a5662');
  ctx.fillStyle = g;
  ctx.fillRect(x + s * 0.1, top, s * 0.8, h);
  ctx.fillStyle = rgba(pal.accent, 0.85);
  for (let k = 0; k < 3; k++) {
    const sy = top + h * (0.2 + k * 0.3);
    if (sy > top + h - s * 0.05) continue;
    ctx.fillRect(x + s * 0.1, sy, s * 0.8, s * 0.06);
  }
  ctx.strokeStyle = 'rgba(0,0,0,0.4)';
  ctx.lineWidth = s * 0.02;
  ctx.strokeRect(x + s * 0.1, top, s * 0.8, h);
}

/**
 * Le docker : ciré jaune, bonnet bleu, regard dans la direction du pas. Version 1.3 : il marche (les bottes
 * alternent, `step` de -1 à 1), tend les bras quand il pousse et porte sa lanterne à la main.
 */
export function drawDocker(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, face: Dir, t: number, pushT: number, cheer: number, step = 0): void {
  const cx = x + s / 2;
  const bob = Math.sin(t * 3) * s * 0.015;
  const jump = cheer > 0 ? Math.abs(Math.sin(cheer * Math.PI * 3)) * s * 0.18 : 0;
  const base = y + s * 0.78;
  softShadow(ctx, cx, base, s * 0.32, s * 0.12, 0.5);
  const squash = 1 + pushT * 0.08;
  const lean = face === 'L' ? -pushT * s * 0.06 : face === 'R' ? pushT * s * 0.06 : 0;
  ctx.save();
  ctx.translate(cx + lean, base - jump + bob);
  ctx.scale(squash, 1 / squash);
  // bottes
  ctx.fillStyle = '#263046';
  const lift = s * 0.05 * step;
  ctx.beginPath();
  ctx.ellipse(-s * 0.12, -s * 0.02 - Math.max(0, lift), s * 0.09, s * 0.05, 0, 0, Math.PI * 2);
  ctx.ellipse(s * 0.12, -s * 0.02 - Math.max(0, -lift), s * 0.09, s * 0.05, 0, 0, Math.PI * 2);
  ctx.fill();
  // lanterne tenue à la main, côté opposé au regard (derrière le corps quand il monte)
  const hand = face === 'L' ? 1 : -1;
  const swing = Math.sin(t * 2.2) * 0.12 + step * 0.2;
  if (face === 'U') drawHandLantern(ctx, hand * s * 0.3, -s * 0.28, s, swing, t);
  // ciré
  const body = ctx.createLinearGradient(-s * 0.3, -s * 0.6, s * 0.3, 0);
  body.addColorStop(0, '#ffd860');
  body.addColorStop(1, '#e09a22');
  ctx.fillStyle = body;
  ctx.beginPath();
  ctx.moveTo(-s * 0.26, -s * 0.04);
  ctx.quadraticCurveTo(-s * 0.3, -s * 0.5, 0, -s * 0.55);
  ctx.quadraticCurveTo(s * 0.3, -s * 0.5, s * 0.26, -s * 0.04);
  ctx.closePath();
  ctx.fill();
  ctx.strokeStyle = 'rgba(120,70,10,0.5)';
  ctx.lineWidth = s * 0.02;
  ctx.stroke();
  // boutons et col du ciré
  ctx.fillStyle = 'rgba(120,70,10,0.55)';
  for (let k = 0; k < 2; k++) {
    ctx.beginPath();
    ctx.arc(0, -s * (0.36 - k * 0.14), s * 0.022, 0, Math.PI * 2);
    ctx.fill();
  }
  // bras : le long du corps, tendus vers la caisse quand il pousse
  drawArms(ctx, s, face, pushT, step);
  if (face !== 'U') drawHandLantern(ctx, hand * s * 0.3, -s * 0.28, s, swing, t);
  // tête
  const hy = -s * 0.66;
  ctx.fillStyle = '#f1c9a0';
  ctx.beginPath();
  ctx.arc(0, hy, s * 0.19, 0, Math.PI * 2);
  ctx.fill();
  // bonnet
  ctx.fillStyle = '#3a6fb0';
  ctx.beginPath();
  ctx.arc(0, hy - s * 0.03, s * 0.2, Math.PI, 0);
  ctx.fill();
  ctx.fillStyle = '#2b5288';
  ctx.fillRect(-s * 0.21, hy - s * 0.05, s * 0.42, s * 0.07);
  ctx.fillStyle = '#e8eef8';
  ctx.beginPath();
  ctx.arc(0, hy - s * 0.24, s * 0.06, 0, Math.PI * 2);
  ctx.fill();
  // yeux
  if (face !== 'U') {
    const ex = face === 'L' ? -s * 0.06 : face === 'R' ? s * 0.06 : 0;
    ctx.fillStyle = '#2a2230';
    const blink = Math.sin(t * 0.9) > 0.985 ? 0.2 : 1;
    ctx.beginPath();
    ctx.ellipse(ex - s * 0.065, hy + s * 0.05, s * 0.025, s * 0.035 * blink, 0, 0, Math.PI * 2);
    ctx.ellipse(ex + s * 0.065, hy + s * 0.05, s * 0.025, s * 0.035 * blink, 0, 0, Math.PI * 2);
    ctx.fill();
    // bouche : sourire, ou « o » d'effort quand il pousse
    ctx.strokeStyle = '#5a2a2a';
    ctx.lineWidth = Math.max(1, s * 0.018);
    ctx.beginPath();
    if (pushT > 0.2) ctx.arc(ex, hy + s * 0.115, s * 0.025, 0, Math.PI * 2);
    else ctx.arc(ex, hy + s * 0.09, s * 0.04, 0.2 * Math.PI, 0.8 * Math.PI);
    ctx.stroke();
    ctx.fillStyle = 'rgba(230,110,110,0.45)';
    ctx.beginPath();
    ctx.arc(ex - s * 0.11, hy + s * 0.11, s * 0.03, 0, Math.PI * 2);
    ctx.arc(ex + s * 0.11, hy + s * 0.11, s * 0.03, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.restore();
}

/** Bras du ciré : manches jaunes et moufles, le long du corps ou tendus pour pousser. */
function drawArms(ctx: CanvasRenderingContext2D, s: number, face: Dir, pushT: number, step: number): void {
  const sh = -s * 0.42;
  const arm = (side: number) => {
    let hx = side * s * 0.3;
    let hy = -s * 0.18 + side * step * s * 0.03;
    if (pushT > 0) {
      if (face === 'L' || face === 'R') {
        const d = face === 'L' ? -1 : 1;
        hx = hx + (d * s * 0.32 - hx) * pushT;
        hy = hy + (-s * 0.36 - hy) * pushT;
      } else hy = hy + ((face === 'U' ? -s * 0.62 : -s * 0.3) - hy) * pushT;
    }
    ctx.strokeStyle = '#e8a52c';
    ctx.lineWidth = s * 0.09;
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.moveTo(side * s * 0.17, sh);
    ctx.lineTo(hx, hy);
    ctx.stroke();
    ctx.fillStyle = '#2b5288';
    ctx.beginPath();
    ctx.arc(hx, hy, s * 0.05, 0, Math.PI * 2);
    ctx.fill();
  };
  arm(-1);
  arm(1);
  ctx.lineCap = 'butt';
}

/** Petite lanterne à la main de Kev, qui se balance. */
function drawHandLantern(ctx: CanvasRenderingContext2D, hx: number, hy: number, s: number, swing: number, t: number): void {
  ctx.save();
  ctx.translate(hx, hy);
  ctx.rotate(swing);
  const lw = s * 0.12;
  const lh = s * 0.16;
  ctx.strokeStyle = '#2a2633';
  ctx.lineWidth = Math.max(1, s * 0.018);
  ctx.beginPath();
  ctx.moveTo(0, 0);
  ctx.lineTo(0, s * 0.05);
  ctx.stroke();
  const g = ctx.createRadialGradient(0, s * 0.05 + lh / 2, 0, 0, s * 0.05 + lh / 2, s * 0.22);
  g.addColorStop(0, 'rgba(255,214,120,0.55)');
  g.addColorStop(1, 'rgba(255,214,120,0)');
  ctx.fillStyle = g;
  ctx.fillRect(-s * 0.22, s * 0.05 + lh / 2 - s * 0.22, s * 0.44, s * 0.44);
  ctx.fillStyle = '#2a2633';
  ctx.fillRect(-lw * 0.6, s * 0.04, lw * 1.2, s * 0.03);
  ctx.fillStyle = `rgba(255,${214 + Math.round(Math.sin(t * 13) * 20)},130,1)`;
  ctx.fillRect(-lw / 2, s * 0.07, lw, lh * 0.75);
  ctx.strokeRect(-lw / 2, s * 0.07, lw, lh * 0.75);
  ctx.fillStyle = '#2a2633';
  ctx.fillRect(-lw * 0.6, s * 0.07 + lh * 0.75, lw * 1.2, s * 0.03);
  ctx.restore();
}
