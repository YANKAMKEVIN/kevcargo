/**
 * Les lanternes du quai (version 1.3) : chaque cible est une vraie lanterne de fer posée au sol, éteinte
 * (verre sombre, braise qui rougeoie). Quand une caisse s'y pose, la lanterne monte sur la caisse et
 * s'embrase : flamme vive, verre doré, halo. La cible se lit par sa forme, pas seulement par sa couleur.
 * Les courbes sont des fonctions pures, testées dans tests/unit/lantern.test.ts.
 */
import { rgba, softShadow } from './painter';

/** Durée de la montée de la lanterne sur la caisse (ms). */
export const RISE_MS = 360;

/** Hauteur de la lanterne au-dessus du dessus de la caisse (0 → 1) : jaillit, dépasse un peu, se pose. */
export function lanternRise(ageMs: number, reduced = false): number {
  if (reduced) return 1;
  if (ageMs <= 0) return 0;
  if (ageMs >= RISE_MS) return 1;
  const k = ageMs / RISE_MS;
  // dépassement doux (easeOutBack)
  const c = 1.7;
  return 1 + (c + 1) * (k - 1) ** 3 + c * (k - 1) ** 2;
}

/** Vigueur de la flamme (0 → 1) : braise vacillante éteinte, flamme pleine et vivante allumée. */
export function flameLevel(lit: boolean, t: number, seed: number): number {
  const flick = Math.sin(t * 11 + seed * 1.7) * 0.5 + Math.sin(t * 17.3 + seed) * 0.3;
  return lit ? 0.9 + flick * 0.1 : 0.16 + flick * 0.06;
}

/** Pas de Kev pendant un déplacement (k de 0 à 1) : les bottes alternent, deux foulées par case. */
export function stride(k: number): number {
  if (k <= 0 || k >= 1) return 0;
  return Math.sin(k * Math.PI * 2);
}

/**
 * Lanterne de fer : socle, cage, verre, chapeau et anse. (cx, baseY) est le pied ; h la hauteur totale.
 * flame de 0 (braise) à 1 (pleine flamme).
 */
export function drawLantern(ctx: CanvasRenderingContext2D, cx: number, baseY: number, h: number, flame: number, glow: string): void {
  const w = h * 0.56;
  const body = h * 0.56;
  const bodyTop = baseY - h * 0.1 - body;
  const iron = '#2a2633';
  softShadow(ctx, cx, baseY, w * 0.75, w * 0.24, 0.45);
  // halo derrière la lanterne
  if (flame > 0.3) {
    const g = ctx.createRadialGradient(cx, bodyTop + body / 2, 0, cx, bodyTop + body / 2, h * 1.1);
    g.addColorStop(0, rgba(glow, 0.55 * flame));
    g.addColorStop(1, rgba(glow, 0));
    ctx.fillStyle = g;
    ctx.fillRect(cx - h * 1.1, bodyTop + body / 2 - h * 1.1, h * 2.2, h * 2.2);
  }
  // socle
  ctx.fillStyle = iron;
  ctx.beginPath();
  ctx.moveTo(cx - w * 0.6, baseY);
  ctx.lineTo(cx + w * 0.6, baseY);
  ctx.lineTo(cx + w * 0.48, baseY - h * 0.1);
  ctx.lineTo(cx - w * 0.48, baseY - h * 0.1);
  ctx.closePath();
  ctx.fill();
  // verre
  const gl = ctx.createLinearGradient(cx - w / 2, 0, cx + w / 2, 0);
  if (flame > 0.3) {
    gl.addColorStop(0, '#ffcf6a');
    gl.addColorStop(0.5, '#fff4c8');
    gl.addColorStop(1, '#f0a83a');
  } else {
    gl.addColorStop(0, '#2c3346');
    gl.addColorStop(0.5, '#46506a');
    gl.addColorStop(1, '#262c3c');
  }
  ctx.fillStyle = gl;
  ctx.fillRect(cx - w * 0.42, bodyTop, w * 0.84, body);
  // flamme (ou braise)
  const fh = body * (0.25 + 0.5 * flame);
  const fy = bodyTop + body * 0.92;
  ctx.fillStyle = flame > 0.3 ? 'rgba(255,255,240,0.95)' : rgba('#ff7a3a', 0.5 + flame * 2);
  ctx.beginPath();
  ctx.moveTo(cx, fy - fh);
  ctx.quadraticCurveTo(cx + w * 0.18, fy - fh * 0.35, cx, fy);
  ctx.quadraticCurveTo(cx - w * 0.18, fy - fh * 0.35, cx, fy - fh);
  ctx.fill();
  // cage : montants et traverse
  ctx.strokeStyle = iron;
  ctx.lineWidth = Math.max(1, h * 0.06);
  ctx.strokeRect(cx - w * 0.42, bodyTop, w * 0.84, body);
  ctx.beginPath();
  ctx.moveTo(cx, bodyTop);
  ctx.lineTo(cx, bodyTop + body);
  ctx.stroke();
  // reflet sur le verre
  ctx.fillStyle = 'rgba(255,255,255,0.22)';
  ctx.fillRect(cx - w * 0.34, bodyTop + body * 0.1, w * 0.08, body * 0.6);
  // chapeau
  ctx.fillStyle = iron;
  ctx.beginPath();
  ctx.moveTo(cx - w * 0.55, bodyTop + h * 0.02);
  ctx.lineTo(cx + w * 0.55, bodyTop + h * 0.02);
  ctx.lineTo(cx + w * 0.2, bodyTop - h * 0.16);
  ctx.lineTo(cx - w * 0.2, bodyTop - h * 0.16);
  ctx.closePath();
  ctx.fill();
  // anse
  ctx.lineWidth = Math.max(1, h * 0.05);
  ctx.beginPath();
  ctx.arc(cx, bodyTop - h * 0.18, w * 0.2, Math.PI, 0);
  ctx.stroke();
}

/** Marque au sol d'une lanterne à allumer : dalle de laiton et quatre chevrons qui invitent à pousser. */
export function drawLanternSlot(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, accent: string, t: number, phase: number, reduced: boolean): void {
  const cx = x + s / 2;
  const cy = y + s / 2;
  ctx.fillStyle = 'rgba(20,14,30,0.35)';
  ctx.beginPath();
  ctx.ellipse(cx, cy + s * 0.05, s * 0.36, s * 0.3, 0, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = rgba(accent, 0.9);
  ctx.lineWidth = Math.max(1.5, s * 0.04);
  ctx.beginPath();
  ctx.ellipse(cx, cy + s * 0.05, s * 0.34, s * 0.28, 0, 0, Math.PI * 2);
  ctx.stroke();
  // chevrons qui respirent vers le centre
  const pull = reduced ? 0 : ((Math.sin(t * 3 + phase) + 1) / 2) * s * 0.05;
  ctx.fillStyle = rgba(accent, 0.95);
  for (let k = 0; k < 4; k++) {
    const a = (k * Math.PI) / 2;
    const d = s * 0.47 - pull;
    ctx.save();
    ctx.translate(cx + Math.cos(a) * d, cy + s * 0.05 + Math.sin(a) * d * 0.82);
    ctx.rotate(a + Math.PI);
    ctx.beginPath();
    ctx.moveTo(s * 0.07, 0);
    ctx.lineTo(-s * 0.04, -s * 0.07);
    ctx.lineTo(-s * 0.04, s * 0.07);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
  }
}
