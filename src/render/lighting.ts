/**
 * La nuit sur le quai : un voile bleu nuit couvre le plateau, percé par la lanterne de Kev et par les
 * lanternes du quai. Quand une caisse se pose sur sa lanterne, celle-ci s'embrase (éclat, onde,
 * halo chaud). Quand le quai est rangé, le voile se lève comme une aube.
 * Les courbes et le voile sont des fonctions pures testées ; le dessin n'utilise que des opérations simples.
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

/** Atténuation d'une lumière à la distance relative d (0 au centre, 1 au bord) : 1 → 0,6 à mi-chemin → 0. */
export function falloff(d: number): number {
  if (d >= 1) return 0;
  if (d <= 0.55) return 1 - 0.4 * (d / 0.55);
  return 0.6 * (1 - (d - 0.55) / 0.45);
}

/** Bord du voile : plein sur le plateau, fondu en ellipse vers les bords de la zone de jeu (aucune arête). */
export function edgeFade(x: number, y: number, W: number, H: number): number {
  const ex = (x - W / 2) / (W / 2);
  const ey = (y - H / 2) / (H / 2);
  const e = Math.sqrt(ex * ex + ey * ey);
  if (e <= 0.62) return 1;
  if (e <= 0.9) return 1 - 0.65 * ((e - 0.62) / 0.28);
  if (e >= 1) return 0;
  return Math.max(0, 0.35 * (1 - (e - 0.9) / 0.1));
}

/** Opacité du voile au point (x, y) : la nuit, moins ce que les lumières percent. */
export function veilAt(x: number, y: number, W: number, H: number, depth: number, lights: readonly Light[]): number {
  let a = depth * edgeFade(x, y, W, H);
  for (const l of lights) {
    if (a <= 0.001) break;
    if (l.r <= 0 || l.power <= 0) continue;
    a *= 1 - clamp(l.power, 0, 1) * falloff(Math.hypot(x - l.x, y - l.y) / l.r);
  }
  return a;
}

/**
 * Le voile est calculé sur une grille grossière (une valeur tous les ~14 px), posé dans une petite image
 * puis agrandi avec lissage : un simple drawImage, sans mode de composition exotique (léger et sûr
 * sur les WebView Android à rendu logiciel).
 */
const CELL = 14;

export class NightLayer {
  private readonly c = document.createElement('canvas');
  private readonly x: CanvasRenderingContext2D | null = this.c.getContext('2d');
  private img: ImageData | null = null;

  draw(ctx: CanvasRenderingContext2D, W: number, H: number, depth: number, lights: readonly Light[], warm: string): void {
    const x = this.x;
    if (!x || depth <= 0.005) return;
    const gw = Math.max(2, Math.ceil(W / CELL) + 1);
    const gh = Math.max(2, Math.ceil(H / CELL) + 1);
    if (this.c.width !== gw || this.c.height !== gh || !this.img) {
      this.c.width = gw;
      this.c.height = gh;
      this.img = x.createImageData(gw, gh);
    }
    const d = this.img.data;
    const sx = W / (gw - 1);
    const sy = H / (gh - 1);
    for (let j = 0; j < gh; j++) {
      for (let i = 0; i < gw; i++) {
        const k = (j * gw + i) * 4;
        d[k] = 8;
        d[k + 1] = 12;
        d[k + 2] = 38;
        d[k + 3] = Math.round(255 * veilAt(i * sx, j * sy, W, H, depth, lights));
      }
    }
    x.putImageData(this.img, 0, 0);
    ctx.save();
    ctx.imageSmoothingEnabled = true;
    // Chaque valeur est au centre d'un « pixel » : on décale d'un demi-pixel pour qu'elle tombe sur son point.
    ctx.drawImage(this.c, -sx / 2, -sy / 2, W + sx, H + sy);
    // Halos chauds par-dessus.
    for (const l of lights) {
      if (l.warmth <= 0.01) continue;
      const g = ctx.createRadialGradient(l.x, l.y, 0, l.x, l.y, l.r * 0.8);
      g.addColorStop(0, hexA(warm, 0.26 * l.warmth));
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
