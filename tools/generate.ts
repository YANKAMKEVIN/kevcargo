/**
 * Génère les 60 quais : tutoriels dessinés à la main + quais générés, chacun résolu par le solveur.
 * Usage : npm run generate  (écrit src/data/quais.json)
 */
import { writeFileSync } from 'node:fs';
import { cpus } from 'node:os';
import { Worker } from 'node:worker_threads';
import type { GenSpec, Mechanic } from './gen/carve';
import type { Metrics } from './gen/evaluate';
import { evaluate } from './gen/evaluate';
import { HAND } from './gen/hand';

interface Slot { spec: GenSpec; seeds: number; minPushes: number }

const S = (w: number, h: number, wood: number, ice: number, goals: number, mechanics: Mechanic[], wallDensity: number, seeds: number, minPushes: number): Slot => ({
  spec: { w, h, wood, ice, goals, mechanics, wallDensity },
  seeds,
  minPushes,
});

const C: Mechanic[] = ['classique'];
const G: Mechanic[] = ['glace'];
const E: Mechanic[] = ['eau'];
const V: Mechanic[] = ['vanne'];

const WORLDS: Record<number, Slot[]> = {
  1: [
    S(5, 5, 2, 0, 2, C, 0.2, 3000, 5), S(5, 5, 2, 0, 2, C, 0.25, 3000, 6), S(6, 5, 2, 0, 2, C, 0.25, 3000, 8),
    S(6, 6, 3, 0, 3, C, 0.25, 3000, 10), S(6, 6, 3, 0, 3, C, 0.3, 3000, 12), S(7, 6, 3, 0, 3, C, 0.3, 3000, 14),
    S(7, 6, 3, 0, 3, C, 0.3, 4000, 16), S(7, 7, 3, 0, 3, C, 0.3, 4000, 18), S(7, 7, 4, 0, 4, C, 0.3, 3000, 18),
    S(8, 7, 4, 0, 4, C, 0.3, 3000, 20),
  ],
  2: [
    S(6, 5, 0, 1, 1, G, 0.2, 6000, 3), S(6, 5, 1, 1, 2, G, 0.2, 6000, 5), S(6, 6, 1, 1, 2, G, 0.25, 6000, 6),
    S(7, 6, 1, 1, 2, G, 0.25, 6000, 8), S(7, 6, 0, 2, 2, G, 0.25, 6000, 8), S(7, 6, 1, 2, 3, G, 0.25, 6000, 10),
    S(7, 7, 2, 1, 3, G, 0.25, 6000, 11), S(7, 7, 1, 2, 2, G, 0.25, 8000, 10), S(8, 7, 2, 2, 3, G, 0.25, 6000, 12),
    S(8, 7, 2, 2, 4, G, 0.25, 6000, 14), S(8, 7, 1, 3, 3, G, 0.3, 6000, 14),
  ],
  3: [
    S(6, 5, 2, 0, 1, E, 0.1, 8000, 4), S(6, 6, 2, 0, 1, E, 0.15, 8000, 5), S(7, 5, 3, 0, 2, E, 0.15, 8000, 7),
    S(7, 6, 3, 0, 2, E, 0.15, 8000, 8), S(7, 6, 3, 0, 2, E, 0.2, 8000, 9), S(7, 6, 4, 0, 2, E, 0.2, 8000, 10),
    S(7, 7, 3, 0, 2, E, 0.2, 8000, 10), S(8, 6, 4, 0, 3, E, 0.2, 8000, 12), S(8, 7, 4, 0, 3, E, 0.2, 8000, 13),
    S(8, 7, 4, 0, 2, E, 0.25, 8000, 13), S(8, 7, 5, 0, 3, E, 0.2, 8000, 15),
  ],
  4: [
    S(6, 5, 2, 0, 1, V, 0.1, 30000, 3), S(6, 6, 2, 0, 1, V, 0.1, 30000, 4), S(7, 5, 2, 0, 1, V, 0.12, 30000, 5),
    S(7, 6, 2, 0, 2, V, 0.12, 30000, 6), S(7, 6, 3, 0, 2, V, 0.12, 30000, 7), S(7, 6, 3, 0, 2, V, 0.15, 30000, 8),
    S(7, 7, 3, 0, 2, V, 0.15, 30000, 9), S(8, 6, 3, 0, 2, V, 0.15, 30000, 10), S(8, 7, 3, 0, 3, V, 0.15, 30000, 10),
    S(8, 7, 4, 0, 3, V, 0.15, 30000, 11), S(8, 7, 4, 0, 3, V, 0.18, 30000, 12),
  ],
  5: [
    S(7, 6, 2, 1, 2, ['glace', 'eau'], 0.15, 10000, 5), S(7, 6, 2, 1, 1, ['glace', 'vanne'], 0.12, 20000, 5),
    S(7, 6, 3, 0, 1, ['eau', 'vanne'], 0.12, 20000, 6), S(7, 6, 2, 1, 2, ['glace', 'eau'], 0.15, 10000, 7),
    S(7, 7, 2, 1, 2, ['glace', 'vanne'], 0.12, 20000, 7), S(7, 7, 3, 1, 2, ['glace', 'eau'], 0.18, 10000, 9),
    S(8, 7, 3, 0, 2, ['eau', 'vanne'], 0.12, 20000, 9), S(8, 7, 2, 2, 3, ['glace', 'vanne'], 0.12, 20000, 10),
    S(8, 7, 3, 1, 2, ['glace', 'eau', 'vanne'], 0.12, 25000, 9), S(8, 7, 3, 2, 3, ['glace', 'eau'], 0.15, 10000, 12),
    S(8, 7, 3, 1, 2, ['glace', 'eau', 'vanne'], 0.12, 25000, 11),
  ],
};

function runWorker(spec: GenSpec, seeds: number[], maxStates: number, minPushes: number): Promise<Metrics | null> {
  return new Promise((resolve, reject) => {
    const w = new Worker(new URL('./gen/worker.ts', import.meta.url), {
      workerData: { spec, seeds, maxStates, maxMoves: 150, minPushes },
      execArgv: ['--import', 'tsx'],
    });
    w.once('message', (m: Metrics | null) => resolve(m));
    w.once('error', reject);
  });
}

async function genSlot(slot: Slot, base: number): Promise<Metrics | null> {
  const n = Math.max(1, cpus().length);
  const parts: number[][] = Array.from({ length: n }, () => []);
  for (let i = 0; i < slot.seeds; i++) (parts[i % n] as number[]).push(base + i * 7919);
  const results = await Promise.all(parts.map((p) => runWorker(slot.spec, p, 150_000, slot.minPushes)));
  return results.reduce<Metrics | null>((best, m) => (m && (!best || m.score > best.score) ? m : best), null);
}

interface Out { world: number; rows: string[]; optimal: string; pushes: number; hand: boolean; score: number }

async function main(): Promise<void> {
  const only = process.argv[2] ? Number(process.argv[2]) : null;
  const out: Out[] = [];
  for (const [wStr, slots] of Object.entries(WORLDS)) {
    const world = Number(wStr);
    if (only && world !== only) continue;
    const hand = (HAND[world] ?? []).map((rows) => {
      const mech: Mechanic[] = world === 1 ? C : world === 2 ? G : world === 3 ? E : world === 4 ? V : [];
      const m = evaluate(rows, mech, 500_000);
      if (!m) throw new Error(`Tutoriel ${world} insoluble ou mécanique inutile : \n${rows.join('\n')}`);
      return { world, rows, optimal: m.moves, pushes: m.pushes, hand: true, score: m.score };
    });
    const gen: Out[] = [];
    for (let i = 0; i < slots.length; i++) {
      const t0 = Date.now();
      const m = await genSlot(slots[i] as Slot, world * 1_000_003 + i * 104_729);
      if (!m) { console.error(`Monde ${world} emplacement ${i + 1} : aucun candidat`); continue; }
      console.log(`Monde ${world} #${i + 1} : ${m.moves.length} pas, ${m.pushes} poussées, score ${m.score.toFixed(1)} (${Date.now() - t0} ms)`);
      gen.push({ world, rows: m.rows, optimal: m.moves, pushes: m.pushes, hand: false, score: m.score });
    }
    gen.sort((a, b) => a.score - b.score);
    out.push(...hand, ...gen);
  }
  const file = new URL('../src/data/quais.json', import.meta.url);
  if (only) {
    const { readFileSync } = await import('node:fs');
    const prev = JSON.parse(readFileSync(file, 'utf8')) as Out[];
    const merged = [...prev.filter((q) => q.world !== only), ...out].sort((a, b) => a.world - b.world);
    writeFileSync(file, JSON.stringify(merged, null, 1) + '\n');
  } else {
    writeFileSync(file, JSON.stringify(out, null, 1) + '\n');
  }
  console.log(`${out.length} quais écrits.`);
}

void main();
