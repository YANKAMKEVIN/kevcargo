import { DIRS, OPPOSITE } from '../core/types';
import type { Dir } from '../core/types';
import type { Level } from '../sim/level';
import { neighbor, step } from '../sim/rules';
import { isSolved, stateKey } from '../sim/state';
import type { GameState } from '../sim/state';

export interface SolveResult {
  /** Solution optimale en nombre de pas (lettres U/D/L/R), ou null. */
  readonly moves: string | null;
  readonly pushes: number;
  /** Nombre d'états explorés. */
  readonly explored: number;
  /** La recherche a été coupée par la limite. */
  readonly truncated: boolean;
}

export interface SolveOptions {
  readonly maxStates?: number;
}

/**
 * Cases d'où une caisse de bois ne peut plus jamais rejoindre une marque.
 * Calcul par « tirage » inverse depuis les marques, vannes et eau comptées comme du sol (sur-approximation sûre).
 */
export function deadSquares(level: Level): boolean[] {
  const n = level.w * level.h;
  const alive = new Array<boolean>(n).fill(false);
  const open = (p: number) => p >= 0 && !level.wall[p];
  const stack = [...level.goals];
  for (const g of stack) alive[g] = true;
  while (stack.length) {
    const c = stack.pop() as number;
    for (const d of DIRS) {
      const prev = neighbor(level, c, d);
      const stand = prev >= 0 ? neighbor(level, prev, d) : -1;
      if (open(prev) && open(stand) && !alive[prev]) {
        alive[prev] = true;
        stack.push(prev);
      }
    }
  }
  return alive.map((a, i) => !a && !level.wall[i]);
}

/** L'élagage par cases mortes n'est valable que si chaque caisse de bois doit finir sur une marque. */
function pruneEnabled(level: Level): boolean {
  return level.waterCells.length === 0 && level.start.crates.length === level.goals.length;
}

export function solve(level: Level, start: GameState, opts: SolveOptions = {}): SolveResult {
  const maxStates = opts.maxStates ?? 400_000;
  if (isSolved(level, start)) return { moves: '', pushes: 0, explored: 1, truncated: false };
  const dead = pruneEnabled(level) ? deadSquares(level) : null;
  const states: GameState[] = [start];
  const parent: number[] = [-1];
  const via: Dir[] = ['U'];
  const pushed: boolean[] = [false];
  const seen = new Set<string>([stateKey(start)]);
  for (let head = 0; head < states.length; head++) {
    const s = states[head] as GameState;
    for (const d of DIRS) {
      // Revenir sur ses pas sans avoir poussé ne mène jamais à un nouvel état utile.
      if (!pushed[head] && head > 0 && via[head] === OPPOSITE[d]) continue;
      const r = step(level, s, d);
      if (!r) continue;
      if (dead && r.push && !r.push.sank && r.push.kind === 'bois' && dead[r.push.to]) continue;
      const key = stateKey(r.state);
      if (seen.has(key)) continue;
      seen.add(key);
      states.push(r.state);
      parent.push(head);
      via.push(d);
      pushed.push(r.push !== null);
      const idx = states.length - 1;
      if (isSolved(level, r.state)) {
        let moves = '';
        let pushes = 0;
        for (let i = idx; i > 0; i = parent[i] as number) {
          moves = via[i] + moves;
          if (pushed[i]) pushes++;
        }
        return { moves, pushes, explored: states.length, truncated: false };
      }
      if (states.length >= maxStates) return { moves: null, pushes: 0, explored: states.length, truncated: true };
    }
  }
  return { moves: null, pushes: 0, explored: states.length, truncated: false };
}
