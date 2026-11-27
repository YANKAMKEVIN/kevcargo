import { parentPort, workerData } from 'node:worker_threads';
import { carve } from './carve';
import type { GenSpec } from './carve';
import { evaluate } from './evaluate';
import { reverseDeepest } from './reverse';
import type { Metrics } from './evaluate';

interface Job { spec: GenSpec; seeds: number[]; maxStates: number; maxMoves: number; minPushes: number }

const job = workerData as Job;
let best: Metrics | null = null;
const seenRows = new Set<string>();
for (const seed of job.seeds) {
  let rows = carve(job.spec, seed);
  if (rows && job.spec.mechanics.length === 1 && job.spec.mechanics[0] === 'classique') rows = reverseDeepest(rows);
  if (!rows) continue;
  const key = rows.join('/');
  if (seenRows.has(key)) continue;
  seenRows.add(key);
  const m = evaluate(rows, job.spec.mechanics, job.maxStates);
  if (!m || m.moves.length > job.maxMoves || m.pushes < job.minPushes) continue;
  if (!best || m.score > best.score) best = m;
}
parentPort?.postMessage(best);
