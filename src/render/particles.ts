export interface Particle {
  x: number;
  y: number;
  vx: number;
  vy: number;
  life: number;
  max: number;
  size: number;
  color: string;
  kind: 'poussiere' | 'eclat' | 'goutte' | 'etincelle';
}

/** Petit système de particules à budget fixe (perf mobile). */
export class Particles {
  readonly list: Particle[] = [];
  constructor(private readonly budget = 140) {}

  burst(x: number, y: number, n: number, kind: Particle['kind'], color: string, speed: number, size: number): void {
    for (let i = 0; i < n && this.list.length < this.budget; i++) {
      const a = Math.random() * Math.PI * 2;
      const v = speed * (0.4 + Math.random() * 0.6);
      const max = 0.4 + Math.random() * 0.5;
      this.list.push({ x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v - (kind === 'goutte' ? speed * 0.8 : 0), life: max, max, size: size * (0.6 + Math.random() * 0.6), color, kind });
    }
  }

  update(dt: number): void {
    for (let i = this.list.length - 1; i >= 0; i--) {
      const p = this.list[i] as Particle;
      p.life -= dt;
      if (p.life <= 0) {
        this.list.splice(i, 1);
        continue;
      }
      p.x += p.vx * dt;
      p.y += p.vy * dt;
      if (p.kind === 'goutte') p.vy += 900 * dt;
      else {
        p.vx *= 0.92;
        p.vy *= 0.92;
      }
    }
  }

  draw(ctx: CanvasRenderingContext2D): void {
    for (const p of this.list) {
      const k = p.life / p.max;
      ctx.globalAlpha = Math.min(1, k * 1.5);
      ctx.fillStyle = p.color;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.size * (p.kind === 'etincelle' ? k : 1), 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.globalAlpha = 1;
  }
}
