/**
 * La nuit sur le quai : un voile bleu nuit couvre le plateau, percé par la lanterne de Kev et par les
 * lanternes du quai. Quand une caisse se pose sur sa lanterne, celle-ci s'embrase (éclat, onde,
 * halo chaud). Quand le quai est rangé, le voile se lève comme une aube.
 * Les courbes sont pures et testées ; le dessin passe par une couche à demi-résolution (léger sur mobile).
 */
import { clamp } from '../core/math';

/** Profondeur de la nuit (opacité du voile) selon le monde : crépuscule, nuit noire, puis l'aube qui approche. */
export function nightDepth(world: number): number {
  return [0.5, 0.6, 0.68, 0.72, 0.58][clamp(Math.round(world), 1, 5) - 1] as number;
}

/** Rayon d'une lanterne qui s'embrase (multiplicateur) : jaillit, dépasse, puis se pose à 1. */
export function bloom(ageMs: number, reduced = false): number {
  if (reduced) return 1;
  if (ageMs <= 0) return 0;
  if (ageMs < 220) { const k = ageMs / 220; return 1.35 * (1 - (1 - k) * (1 - k)); }
  return 1 + 0.35 * Math.exp(-(ageMs - 220) / 160);
}

/** Voile restant après la victoire (1 = nuit entière, 0.15 = petit matin) sur 1,4 s. */
export function dawnLift(ageMs: number): number {
  const k = clamp(ageMs / 1400, 0, 1);
  return 1 - 0.85 * (k * k * (3 - 2 * k));
}

export interface Light {
  x: number;
  y: number;
  /** Rayon en px CSS. */
  r: number;
  /** 0 … 1 : à quel point la lumière perce le voile. */
  power: number;
  /** 0 … 1 : halo chaud ajouté par-dessus. */
  warmth: number;
}

const SCALE = 0.5;

export class NightLayer {
  private readonly c = document.createElement('canvas');
  private readonly x: CanvasRenderingContext2D | null = this.c.getContext('2d');

  /** Dessine le voile percé de lumières sur ctx (repère en px CSS), puis les halos chauds. */
  draw(ctx: CanvasRenderingContext2D, W: number, H: number, depth: number, lights: readonly Light[], warm: string): void {
    const x = this.x;
    if (!x || depth <= 0.005) return;
    const w = Math.max(1, Math.round(W * SCALE));
    const h = Math.max(1, Math.round(H * SCALE));
    if (this.c.width !== w || this.c.height !== h) { this.c.width = w; this.c.height = h; }
    x.setTransform(SCALE, 0, 0, SCALE, 0, 0);
    x.globalCompositeOperation = 'source-over';
    x.clearRect(0, 0, W, H);
    // Voile en ellipse fondue : plein sur le plateau, nul aux bords de la zone de jeu (aucune arête visible).
    x.save();
    x.translate(W / 2, H / 2);
    x.scale(W / 2, H / 2);
    const v = x.createRadialGradient(0, 0, 0, 0, 0, 1);
    const veil = (a: number) => `rgba(8, 12, 38, ${(depth * a).toFixed(3)})`;
    v.addColorStop(0, veil(1));
    v.addColorStop(0.62, veil(1));
    v.addColorStop(0.9, veil(0.35));
    v.addColorStop(1, veil(0));
    x.fillStyle = v;
    x.fillRect(-1, -1, 2, 2);
    x.restore();
    x.globalCompositeOperation = 'destination-out';
    for (const l of lights) {
      if (l.r <= 0 || l.power <= 0) continue;
      const g = x.createRadialGradient(l.x, l.y, 0, l.x, l.y, l.r);
      g.addColorStop(0, `rgba(0,0,0,${clamp(l.power, 0, 1).toFixed(3)})`);
      g.addColorStop(0.55, `rgba(0,0,0,${(clamp(l.power, 0, 1) * 0.6).toFixed(3)})`);
      g.addColorStop(1, 'rgba(0,0,0,0)');
      x.fillStyle = g;
      x.fillRect(l.x - l.r, l.y - l.r, l.r * 2, l.r * 2);
    }
    ctx.drawImage(this.c, 0, 0, W, H);
    // Halos chauds (lumière ajoutée, pas seulement moins d'ombre).
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    for (const l of lights) {
      if (l.warmth <= 0.01) continue;
      const g = ctx.createRadialGradient(l.x, l.y, 0, l.x, l.y, l.r * 0.8);
      g.addColorStop(0, hexA(warm, 0.32 * l.warmth));
      g.addColorStop(1, hexA(warm, 0));
      ctx.fillStyle = g;
      ctx.fillRect(l.x - l.r, l.y - l.r, l.r * 2, l.r * 2);
    }
    ctx.restore();
  }
}

/** Onde lumineuse qui s'élargit autour d'une lanterne qui s'allume (0,6 s). */
export function drawRing(ctx: CanvasRenderingContext2D, x: number, y: number, s: number, ageMs: number, color: string): boolean {
  const k = ageMs / 600;
  if (k >= 1) return false;
  ctx.save();
  ctx.strokeStyle = hexA(color, 0.85 * (1 - k));
  ctx.lineWidth = s * 0.08 * (1 - k) + 1;
  ctx.beginPath();
  ctx.arc(x, y, s * (0.35 + 1.4 * (1 - (1 - k) * (1 - k))), 0, Math.PI * 2);
  ctx.stroke();
  ctx.restore();
  return true;
}

function hexA(hex: string, a: number): string {
  const n = parseInt(hex.slice(1), 16);
  return `rgba(${(n >> 16) & 255},${(n >> 8) & 255},${n & 255},${clamp(a, 0, 1).toFixed(3)})`;
}
