import type { Dir } from '../core/types';
import type { LevelDef } from '../data/levels';
import { step } from '../sim/rules';
import type { MoveResult } from '../sim/rules';
import { initialState, isSolved } from '../sim/state';
import type { GameState } from '../sim/state';
import { findPath } from './path';

interface HistoryEntry {
  state: GameState;
  moves: number;
  pushes: number;
  trail: string;
}

/** Partie en cours sur un quai : état, historique (annulation illimitée), compteurs. */
export class Session {
  readonly def: LevelDef;
  state: GameState;
  moves = 0;
  pushes = 0;
  undos = 0;
  hints = 0;
  sunk = 0;
  /** Suite des pas joués depuis le départ (après annulations), pour la relecture. */
  trail = '';
  private history: HistoryEntry[] = [];

  constructor(def: LevelDef) {
    this.def = def;
    this.state = initialState(def.level);
  }

  get solved(): boolean {
    return isSolved(this.def.level, this.state);
  }

  get canUndo(): boolean {
    return this.history.length > 0;
  }

  /** Joue un pas ; retourne le résultat ou null si bloqué (ou quai déjà résolu). */
  move(dir: Dir): MoveResult | null {
    if (this.solved) return null;
    const r = step(this.def.level, this.state, dir);
    if (!r) return null;
    this.history.push({ state: this.state, moves: this.moves, pushes: this.pushes, trail: this.trail });
    this.state = r.state;
    this.moves++;
    this.trail += dir;
    if (r.push) {
      this.pushes++;
      if (r.push.sank) this.sunk++;
    }
    return r;
  }

  undo(): GameState | null {
    const h = this.history.pop();
    if (!h) return null;
    this.state = h.state;
    this.moves = h.moves;
    this.pushes = h.pushes;
    this.trail = h.trail;
    this.undos++;
    return this.state;
  }

  restart(): void {
    if (this.history.length === 0) return;
    this.history.push({ state: this.state, moves: this.moves, pushes: this.pushes, trail: this.trail });
    this.state = initialState(this.def.level);
    this.moves = 0;
    this.pushes = 0;
    this.trail = '';
  }

  pathTo(cell: number): Dir[] | null {
    return findPath(this.def.level, this.state, cell);
  }
}
