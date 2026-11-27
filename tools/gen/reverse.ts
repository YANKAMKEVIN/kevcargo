import { DIRS } from '../../src/core/types';
import { parseLevel } from '../../src/sim/level';
import { neighbor } from '../../src/sim/rules';

/**
 * Génération inverse (quais classiques) : on part de l'état résolu et on « tire » les caisses
 * en largeur ; l'état le plus éloigné en nombre de tirages devient le départ du quai.
 */
export function reverseDeepest(rows: string[], maxNodes = 120_000): string[] | null {
  const lv = parseLevel(rows);
  const n = lv.w * lv.h;
  const floor = (p: number) => p >= 0 && !lv.wall[p] && !lv.gate[p] && (lv.waterBit[p] ?? -1) < 0;
  const goals = lv.goals;
  const region = (player: number, crates: Set<number>): number[] => {
    const seen = new Uint8Array(n);
    const out: number[] = [];
    const st = [player];
    seen[player] = 1;
    while (st.length) {
      const p = st.pop() as number;
      out.push(p);
      for (const d of DIRS) {
        const q = neighbor(lv, p, d);
        if (floor(q) && !crates.has(q) && !seen[q]) { seen[q] = 1; st.push(q); }
      }
    }
    return out;
  };
  type Node = { crates: number[]; player: number; depth: number };
  const keyOf = (crates: number[], reg: number[]) => crates.join(',') + ':' + Math.min(...reg);
  const seen = new Set<string>();
  let frontier: Node[] = [];
  const goalSet = new Set(goals);
  // Toutes les positions de départ possibles du docker dans l'état résolu.
  for (let p = 0; p < n; p++) {
    if (!floor(p) || goalSet.has(p)) continue;
    const reg = region(p, goalSet);
    const k = keyOf([...goals].sort((a, b) => a - b), reg);
    if (seen.has(k)) continue;
    seen.add(k);
    frontier.push({ crates: [...goals].sort((a, b) => a - b), player: p, depth: 0 });
  }
  let deepest: Node[] = frontier;
  while (frontier.length && seen.size < maxNodes) {
    const next: Node[] = [];
    for (const node of frontier) {
      const cs = new Set(node.crates);
      for (const p of region(node.player, cs)) {
        for (const d of DIRS) {
          const q = neighbor(lv, p, d);
          const behind = DIRS.indexOf(d) % 2 === 0 ? neighbor(lv, p, DIRS[DIRS.indexOf(d) + 1] as typeof d) : neighbor(lv, p, DIRS[DIRS.indexOf(d) - 1] as typeof d);
          if (!floor(q) || cs.has(q) || !cs.has(behind)) continue;
          const crates = node.crates.map((c) => (c === behind ? p : c)).sort((a, b) => a - b);
          const reg = region(q, new Set(crates));
          const k = keyOf(crates, reg);
          if (seen.has(k)) continue;
          seen.add(k);
          next.push({ crates, player: q, depth: node.depth + 1 });
        }
      }
    }
    if (next.length) deepest = next;
    frontier = next;
  }
  // Préférer un départ où aucune caisse n'est déjà sur une marque.
  const pick = deepest.find((nd) => nd.crates.every((c) => !goalSet.has(c))) ?? deepest[0];
  if (!pick || pick.depth === 0) return null;
  const out = rows.map((r) => r.replace(/[$*@+]/g, (ch) => (ch === '*' || ch === '+' ? '.' : ' ')).split(''));
  const set = (p: number, ch: string) => {
    const y = Math.floor(p / lv.w);
    const x = p % lv.w;
    const row = out[y] as string[];
    const cur = row[x];
    row[x] = cur === '.' ? (ch === '$' ? '*' : '+') : ch;
  };
  for (const c of pick.crates) set(c, '$');
  set(pick.player, '@');
  return out.map((r) => r.join(''));
}
