import { DIRS } from '../core/types';
import type { Dir } from '../core/types';
import type { Level } from '../sim/level';
import { step } from '../sim/rules';
import type { GameState } from '../sim/state';

/**
 * Chemin le plus court pour marcher jusqu'à une case sans rien pousser.
 * Les vannes dépendent de la position du docker (plaques), d'où une recherche pas à pas avec les vraies règles.
 */
export function findPath(level: Level, state: GameState, target: number): Dir[] | null {
  if (target === state.player) return [];
  const prev = new Map<number, { from: number; dir: Dir }>();
  const queue: GameState[] = [state];
  const seen = new Set<number>([state.player]);
  for (let head = 0; head < queue.length; head++) {
    const s = queue[head] as GameState;
    for (const d of DIRS) {
      const r = step(level, s, d);
      if (!r || r.push || seen.has(r.to)) continue;
      seen.add(r.to);
      prev.set(r.to, { from: s.player, dir: d });
      if (r.to === target) {
        const path: Dir[] = [];
        for (let p = target; p !== state.player; ) {
          const e = prev.get(p) as { from: number; dir: Dir };
          path.unshift(e.dir);
          p = e.from;
        }
        return path;
      }
      queue.push(r.state);
    }
  }
  return null;
}
