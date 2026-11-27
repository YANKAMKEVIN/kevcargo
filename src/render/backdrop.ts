import type { Palette } from '../data/worlds';
import { hash, rgba, shade } from './painter';

/**
 * Décor peint du port, dessiné une fois par monde et par taille d'écran (pas d'animation coûteuse) :
 * ciel en dégradé, étoiles, silhouettes de grues, cargo, phare, reflets sur l'eau.
 */
export function paintBackdrop(canvas: HTMLCanvasElement, pal: Palette, world: number): void {
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  const W = Math.max(1, canvas.clientWidth);
  const H = Math.max(1, canvas.clientHeight);
  canvas.width = Math.round(W * dpr);
  canvas.height = Math.round(H * dpr);
  const ctx = canvas.getContext('2d');
  if (!ctx) return;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  const horizon = H * (H > W ? 0.6 : 0.52);
  const sky = ctx.createLinearGradient(0, 0, 0, horizon);
  sky.addColorStop(0, shade(pal.sky[1], -0.25));
  sky.addColorStop(0.65, pal.sky[1]);
  sky.addColorStop(1, pal.sky[0]);
  ctx.fillStyle = sky;
  ctx.fillRect(0, 0, W, horizon + 1);
  // étoiles (plus nombreuses la nuit)
  const nStars = world === 1 ? 25 : world === 5 ? 60 : 110;
  for (let i = 0; i < nStars; i++) {
    const x = hash(i * 3 + world) * W;
    const y = hash(i * 7 + world) * horizon * 0.7;
    ctx.fillStyle = `rgba(255,250,230,${0.25 + hash(i * 11) * 0.6})`;
    ctx.beginPath();
    ctx.arc(x, y, 0.5 + hash(i * 13) * 1.3, 0, Math.PI * 2);
    ctx.fill();
  }
  // astre
  const sunX = W * (world === 1 ? 0.72 : world === 5 ? 0.3 : 0.8);
  const sunY = world === 1 || world === 5 ? horizon - H * 0.04 : H * 0.14;
  const halo = ctx.createRadialGradient(sunX, sunY, 0, sunX, sunY, H * 0.35);
  halo.addColorStop(0, rgba(world === 1 || world === 5 ? '#ffd38a' : '#e8f0ff', 0.55));
  halo.addColorStop(1, 'rgba(0,0,0,0)');
  ctx.fillStyle = halo;
  ctx.fillRect(0, 0, W, horizon);
  ctx.fillStyle = world === 1 || world === 5 ? '#ffe2a8' : '#eef3ff';
  ctx.beginPath();
  ctx.arc(sunX, sunY, Math.min(W, H) * 0.045, 0, Math.PI * 2);
  ctx.fill();
  // nuages peints : voiles doux
  for (let i = 0; i < 7; i++) {
    const cx = hash(i * 17 + world * 5) * W;
    const cy = horizon * (0.2 + hash(i * 19) * 0.6);
    const rw = W * (0.12 + hash(i * 23) * 0.18);
    ctx.save();
    ctx.translate(cx, cy);
    ctx.scale(1, 0.18);
    const cg = ctx.createRadialGradient(0, 0, 0, 0, 0, rw);
    cg.addColorStop(0, 'rgba(255,225,205,0.22)');
    cg.addColorStop(1, 'rgba(255,225,205,0)');
    ctx.fillStyle = cg;
    ctx.beginPath();
    ctx.arc(0, 0, rw, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();
  }
  // silhouettes du port
  const sil = shade(pal.sky[1], -0.55);
  ctx.fillStyle = sil;
  const base = horizon;
  // entrepôts
  for (let i = 0; i < 9; i++) {
    const x = (i / 9) * W + hash(i + world) * 20;
    const bw = W * (0.06 + hash(i * 5) * 0.05);
    const bh = H * (0.03 + hash(i * 7) * 0.05);
    ctx.fillRect(x, base - bh, bw, bh);
    ctx.beginPath();
    ctx.moveTo(x, base - bh);
    ctx.lineTo(x + bw / 2, base - bh - H * 0.015);
    ctx.lineTo(x + bw, base - bh);
    ctx.fill();
  }
  // grues
  const crane = (x: number, hgt: number, flip: number) => {
    ctx.strokeStyle = sil;
    ctx.lineWidth = Math.max(2, W * 0.004);
    ctx.beginPath();
    ctx.moveTo(x, base);
    ctx.lineTo(x, base - hgt);
    ctx.lineTo(x + flip * hgt * 0.9, base - hgt);
    ctx.moveTo(x, base - hgt);
    ctx.lineTo(x - flip * hgt * 0.25, base - hgt * 0.85);
    ctx.moveTo(x + flip * hgt * 0.6, base - hgt);
    ctx.lineTo(x + flip * hgt * 0.6, base - hgt * 0.6);
    ctx.stroke();
    ctx.fillRect(x - hgt * 0.06, base - hgt * 0.2, hgt * 0.12, hgt * 0.2);
  };
  crane(W * 0.12, H * 0.2, 1);
  crane(W * 0.86, H * 0.16, -1);
  if (world !== 5) crane(W * 0.55, H * 0.12, 1);
  // cargo
  ctx.fillStyle = sil;
  ctx.beginPath();
  ctx.moveTo(W * 0.3, base - H * 0.02);
  ctx.lineTo(W * 0.62, base - H * 0.02);
  ctx.lineTo(W * 0.6, base);
  ctx.lineTo(W * 0.32, base);
  ctx.fill();
  for (let i = 0; i < 7; i++) ctx.fillRect(W * (0.34 + i * 0.035), base - H * (0.035 + hash(i * 3 + world) * 0.02), W * 0.03, H * 0.02);
  // phare
  if (world >= 4) {
    const lx = W * 0.93;
    ctx.fillStyle = sil;
    ctx.beginPath();
    ctx.moveTo(lx - W * 0.018, base);
    ctx.lineTo(lx - W * 0.01, base - H * 0.16);
    ctx.lineTo(lx + W * 0.01, base - H * 0.16);
    ctx.lineTo(lx + W * 0.018, base);
    ctx.fill();
    const beam = ctx.createLinearGradient(lx, 0, lx - W * 0.6, 0);
    beam.addColorStop(0, rgba(pal.accent, 0.35));
    beam.addColorStop(1, rgba(pal.accent, 0));
    ctx.fillStyle = beam;
    ctx.beginPath();
    ctx.moveTo(lx, base - H * 0.17);
    ctx.lineTo(lx - W * 0.7, base - H * 0.3);
    ctx.lineTo(lx - W * 0.7, base - H * 0.12);
    ctx.fill();
  }
  // lumières des fenêtres
  for (let i = 0; i < 30; i++) {
    ctx.fillStyle = rgba(pal.accent, 0.5 + hash(i * 9) * 0.5);
    ctx.fillRect(hash(i * 23 + world) * W, base - hash(i * 29) * H * 0.06, 2, 2);
  }
  // mer
  const sea = ctx.createLinearGradient(0, base, 0, H);
  sea.addColorStop(0, shade(pal.sea, 0.15));
  sea.addColorStop(1, shade(pal.sea, -0.5));
  ctx.fillStyle = sea;
  ctx.fillRect(0, base, W, H - base);
  // reflets
  for (let i = 0; i < 90; i++) {
    const y = base + Math.pow(hash(i * 31 + world), 1.6) * (H - base);
    const x = sunX + (hash(i * 37) - 0.5) * W * (0.1 + (y - base) / H);
    ctx.fillStyle = rgba(world === 1 || world === 5 ? '#ffd38a' : '#cfe3ff', 0.08 + hash(i * 41) * 0.2);
    ctx.fillRect(x, y, W * (0.01 + hash(i * 43) * 0.04), 1.5);
  }
  for (let i = 0; i < 40; i++) {
    const y = base + hash(i * 53 + world) * (H - base);
    ctx.fillStyle = rgba(pal.accent, 0.05 + hash(i * 59) * 0.1);
    ctx.fillRect(hash(i * 61) * W, y, W * 0.03, 1);
  }
}
