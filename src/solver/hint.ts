import type { Dir } from '../core/types';
import type { LevelDef } from '../data/levels';
import { replay } from '../sim/rules';
import { initialState, stateKey } from '../sim/state';
import type { GameState } from '../sim/state';

export type HintResult = { kind: 'ok'; dirs: Dir[] } | { kind: 'impasse' } | { kind: 'inconnu' };

/**
 * Indice : si l'état actuel est sur la solution enregistrée, on en donne la suite immédiatement ;
 * sinon on lance le solveur dans un Web Worker (le jeu ne gèle pas).
 */
export class HintService {
  private worker: Worker | null = null;
  private seq = 0;
  private pending = new Map<number, (r: HintResult) => void>();

  fromSolution(def: LevelDef, state: GameState): Dir[] | null {
    const key = stateKey(state);
    let s = initialState(def.level);
    for (let i = 0; i <= def.optimal.length; i++) {
      if (stateKey(s) === key) return def.optimal.slice(i).split('') as Dir[];
      const next = replay(def.level, s, def.optimal[i] ?? '');
      if (!next) break;
      s = next;
    }
    return null;
  }

  ask(def: LevelDef, state: GameState): Promise<HintResult> {
    const quick = this.fromSolution(def, state);
    if (quick) return Promise.resolve({ kind: 'ok', dirs: quick });
    if (typeof Worker === 'undefined') return Promise.resolve({ kind: 'inconnu' });
    if (!this.worker) {
      this.worker = new Worker(new URL('./hint.worker.ts', import.meta.url), { type: 'module' });
      this.worker.onmessage = (e: MessageEvent<{ id: number; moves: string | null; truncated: boolean }>) => {
        const cb = this.pending.get(e.data.id);
        this.pending.delete(e.data.id);
        if (!cb) return;
        if (e.data.moves) cb({ kind: 'ok', dirs: e.data.moves.split('') as Dir[] });
        else cb(e.data.truncated ? { kind: 'inconnu' } : { kind: 'impasse' });
      };
    }
    const id = ++this.seq;
    return new Promise((resolve) => {
      this.pending.set(id, resolve);
      this.worker?.postMessage({ id, levelId: def.id, state });
    });
  }
}
