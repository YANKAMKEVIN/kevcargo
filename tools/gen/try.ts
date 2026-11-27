import { carve } from './carve';
import { evaluate } from './evaluate';
import { reverseDeepest } from './reverse';
const spec = JSON.parse(process.argv[2] ?? '{}');
const N = Number(process.argv[3] ?? 200);
const t0 = Date.now();
let ok = 0; let best: ReturnType<typeof evaluate> = null;
for (let s = 1; s <= N; s++) {
  let rows = carve(spec, s * 7919);
  if (rows && spec.mechanics[0] === 'classique') rows = reverseDeepest(rows);
  if (!rows) continue;
  const m = evaluate(rows, spec.mechanics, 150000);
  if (m) { ok++; if (!best || m.score > best.score) best = m; }
}
console.log('ms', Date.now() - t0, 'ok', ok);
if (best) { console.log(best.rows.join('\n')); console.log(best.moves.length, best.pushes, best.switches, best.explored, best.score.toFixed(1)); }
