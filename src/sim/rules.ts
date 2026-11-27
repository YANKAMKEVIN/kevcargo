import { DELTA } from '../core/types';
import type { Dir } from '../core/types';
import type { Level } from './level';
import { crateAt, gatesOpen, isWaterOpen } from './state';
import type { Crate, GameState } from './state';

export interface PushEvent {
  readonly id: number;
  readonly kind: Crate['kind'];
  readonly from: number;
  readonly to: number;
  /** Nombre de cases parcourues (1 pour le bois, ≥ 1 pour la glace). */
  readonly distance: number;
  /** La caisse a coulé dans l'eau et forme maintenant un ponton en `to`. */
  readonly sank: boolean;
}

export interface MoveResult {
  readonly state: GameState;
  readonly dir: Dir;
  readonly from: number;
  readonly to: number;
  readonly push: PushEvent | null;
}

/** Case voisine dans une direction, ou -1 hors du quai. */
export function neighbor(level: Level, pos: number, dir: Dir): number {
  const x = (pos % level.w) + DELTA[dir].dx;
  const y = Math.floor(pos / level.w) + DELTA[dir].dy;
  if (x < 0 || y < 0 || x >= level.w || y >= level.h) return -1;
  return y * level.w + x;
}

/** Une case est-elle libre pour une caisse (sans caisse, sans mur, vanne ouverte) ? L'eau ouverte compte comme libre : la caisse y coule. */
function freeForCrate(level: Level, state: GameState, pos: number, open: boolean): boolean {
  if (pos < 0 || level.wall[pos]) return false;
  if (level.gate[pos] && !open) return false;
  return !crateAt(state, pos);
}

/**
 * Applique un pas du docker. Règles :
 * - le docker avance d'une case ; il ne peut pas entrer dans l'eau ouverte ni dans une vanne fermée ;
 * - s'il pousse une caisse de bois, elle avance d'une case ;
 * - une caisse de glace glisse jusqu'au prochain obstacle (mur, caisse, vanne fermée) ;
 * - une caisse qui entre dans l'eau ouverte coule et la comble (ponton praticable) ;
 * - l'ouverture des vannes est évaluée sur l'état avant le pas.
 * Retourne null si le pas est impossible.
 */
export function step(level: Level, state: GameState, dir: Dir): MoveResult | null {
  const from = state.player;
  const to = neighbor(level, from, dir);
  if (to < 0 || level.wall[to]) return null;
  const open = gatesOpen(level, state);
  if (level.gate[to] && !open) return null;
  if (isWaterOpen(level, state, to)) return null;
  const crate = crateAt(state, to);
  if (!crate) {
    return { state: { ...state, player: to }, dir, from, to, push: null };
  }
  let dest = neighbor(level, to, dir);
  if (!freeForCrate(level, state, dest, open)) return null;
  let distance = 1;
  let sank = isWaterOpen(level, state, dest);
  if (crate.kind === 'glace') {
    while (!sank) {
      const next = neighbor(level, dest, dir);
      if (!freeForCrate(level, state, next, open)) break;
      dest = next;
      distance++;
      sank = isWaterOpen(level, state, dest);
    }
  }
  let filled = state.filled;
  let crates: Crate[];
  if (sank) {
    filled |= 1 << (level.waterBit[dest] ?? 0);
    crates = state.crates.filter((c) => c.id !== crate.id);
  } else {
    crates = state.crates.map((c) => (c.id === crate.id ? { ...c, pos: dest } : c));
  }
  return {
    state: { player: to, crates, filled },
    dir,
    from,
    to,
    push: { id: crate.id, kind: crate.kind, from: to, to: dest, distance, sank },
  };
}

/** Rejoue une suite de directions ; retourne l'état final ou null si un pas est impossible. */
export function replay(level: Level, state: GameState, moves: string): GameState | null {
  let s = state;
  for (const c of moves) {
    const r = step(level, s, c as Dir);
    if (!r) return null;
    s = r.state;
  }
  return s;
}

/** Peut-on marcher sur cette case sans rien pousser ? */
export function walkable(level: Level, state: GameState, pos: number, open: boolean): boolean {
  if (pos < 0 || level.wall[pos]) return false;
  if (level.gate[pos] && !open) return false;
  if (isWaterOpen(level, state, pos)) return false;
  return !crateAt(state, pos);
}
