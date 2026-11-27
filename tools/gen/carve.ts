import { rng } from '../../src/core/math';

export type Mechanic = 'classique' | 'glace' | 'eau' | 'vanne';

export interface GenSpec {
  readonly w: number; // largeur intérieure
  readonly h: number;
  readonly wood: number;
  readonly ice: number;
  readonly goals: number;
  readonly mechanics: readonly Mechanic[];
  readonly wallDensity: number;
}

type Grid = string[][];

const inside = (g: Grid, x: number, y: number) => y >= 0 && y < g.length && x >= 0 && x < (g[0]?.length ?? 0);

function floodCount(g: Grid, sx: number, sy: number, passable: (c: string) => boolean): number {
  const seen = new Set<string>();
  const st: [number, number][] = [[sx, sy]];
  while (st.length) {
    const [x, y] = st.pop() as [number, number];
    const k = `${x},${y}`;
    if (seen.has(k) || !inside(g, x, y) || !passable(g[y]?.[x] ?? '#')) continue;
    seen.add(k);
    st.push([x + 1, y], [x - 1, y], [x, y + 1], [x, y - 1]);
  }
  return seen.size;
}

/** Fabrique une grille candidate (texte) selon la spécification, ou null si la graine ne donne rien d'exploitable. */
export function carve(spec: GenSpec, seed: number): string[] | null {
  const r = rng(seed);
  const W = spec.w + 2;
  const H = spec.h + 2;
  const g: Grid = Array.from({ length: H }, (_, y) => Array.from({ length: W }, (_, x) => (x === 0 || y === 0 || x === W - 1 || y === H - 1 ? '#' : ' ')));
  // Coins rognés : silhouette de quai moins carrée.
  const notch = (cx: number, cy: number) => {
    const nw = 1 + Math.floor(r() * 2);
    const nh = 1 + Math.floor(r() * 2);
    for (let y = 0; y < nh; y++) for (let x = 0; x < nw; x++) {
      const gx = cx === 0 ? 1 + x : W - 2 - x;
      const gy = cy === 0 ? 1 + y : H - 2 - y;
      (g[gy] as string[])[gx] = '#';
    }
  };
  for (const [cx, cy] of [[0, 0], [1, 0], [0, 1], [1, 1]] as const) if (r() < 0.45) notch(cx, cy);
  // Murs intérieurs : petits blocs.
  const nBlocks = Math.round(spec.w * spec.h * spec.wallDensity);
  for (let b = 0; b < nBlocks; b++) {
    const x = 1 + Math.floor(r() * spec.w);
    const y = 1 + Math.floor(r() * spec.h);
    (g[y] as string[])[x] = '#';
    if (r() < 0.35) {
      const horiz = r() < 0.5;
      const x2 = horiz ? x + 1 : x;
      const y2 = horiz ? y : y + 1;
      if (x2 < W - 1 && y2 < H - 1) (g[y2] as string[])[x2] = '#';
    }
  }
  const mech = new Set(spec.mechanics);
  // Eau : un chenal qui coupe le quai.
  if (mech.has('eau')) {
    const vertical = r() < 0.5;
    const len = vertical ? spec.h : spec.w;
    let pos = 2 + Math.floor(r() * ((vertical ? spec.w : spec.h) - 2));
    for (let t = 1; t <= len; t++) {
      const x = vertical ? pos : t;
      const y = vertical ? t : pos;
      if (inside(g, x, y)) (g[y] as string[])[x] = '~';
      if (r() < 0.2) {
        const np = pos + (r() < 0.5 ? -1 : 1);
        if (np >= 2 && np <= (vertical ? spec.w : spec.h) - 1) {
          const x2 = vertical ? np : t;
          const y2 = vertical ? t : np;
          (g[y2] as string[])[x2] = '~';
          pos = np;
        }
      }
    }
  }
  // Vanne : une cloison percée d'une vanne, une ou deux plaques.
  if (mech.has('vanne')) {
    const vertical = r() < 0.5;
    const len = vertical ? spec.h : spec.w;
    const pos = 2 + Math.floor(r() * ((vertical ? spec.w : spec.h) - 2));
    const gatePos = 1 + Math.floor(r() * len);
    for (let t = 1; t <= len; t++) {
      const x = vertical ? pos : t;
      const y = vertical ? t : pos;
      const row = g[y] as string[];
      if (row[x] === '~') continue;
      row[x] = t === gatePos ? '|' : '#';
    }
    const plates = r() < 0.35 ? 2 : 1;
    for (let p = 0; p < plates; p++) if (!place(g, r, '_')) return null;
  }
  const floor = (c: string) => c !== '#';
  // Connexité du sol (eau et vannes comptées praticables).
  let fx = -1;
  let fy = -1;
  let total = 0;
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) if (floor(g[y]?.[x] ?? '#')) { total++; if (fx < 0) { fx = x; fy = y; } }
  if (fx < 0 || floodCount(g, fx, fy, floor) !== total) return null;
  const n = spec.goals;
  for (let i = 0; i < n; i++) if (!place(g, r, '.')) return null;
  for (let i = 0; i < spec.wood; i++) if (!place(g, r, '$', true)) return null;
  for (let i = 0; i < spec.ice; i++) if (!place(g, r, 'i', true)) return null;
  if (!place(g, r, '@')) return null;
  return g.map((row) => row.join(''));
}

function place(g: Grid, r: () => number, c: string, avoidEdge = false): boolean {
  const H = g.length;
  const W = g[0]?.length ?? 0;
  for (let tries = 0; tries < 200; tries++) {
    const x = 1 + Math.floor(r() * (W - 2));
    const y = 1 + Math.floor(r() * (H - 2));
    const row = g[y] as string[];
    if (row[x] !== ' ') continue;
    if (avoidEdge) {
      const wallsAround = [g[y - 1]?.[x], g[y + 1]?.[x], row[x - 1], row[x + 1]].filter((v) => v === '#').length;
      if (wallsAround >= 2) continue;
    }
    row[x] = c;
    return true;
  }
  return false;
}
