import type { CrateKind, Level } from './level';

export interface Crate {
  /** Identifiant stable (ordre d'origine), utile pour animer. */
  readonly id: number;
  readonly pos: number;
  readonly kind: CrateKind;
}

/** État immuable d'une partie sur un quai. */
export interface GameState {
  readonly player: number;
  readonly crates: readonly Crate[];
  /** Masque des cases d'eau comblées par une caisse coulée (ponton). */
  readonly filled: number;
}

export function initialState(level: Level): GameState {
  return {
    player: level.start.player,
    crates: level.start.crates.map((c, id) => ({ id, pos: c.pos, kind: c.kind })),
    filled: 0,
  };
}

export function crateAt(state: GameState, pos: number): Crate | undefined {
  return state.crates.find((c) => c.pos === pos);
}

/** Les vannes sont ouvertes tant que chaque plaque porte une caisse ou le docker. */
export function gatesOpen(level: Level, state: GameState): boolean {
  if (level.plates.length === 0) return true;
  for (const p of level.plates) {
    if (state.player !== p && !state.crates.some((c) => c.pos === p)) return false;
  }
  return true;
}

export function isWaterOpen(level: Level, state: GameState, pos: number): boolean {
  const b = level.waterBit[pos] ?? -1;
  return b >= 0 && (state.filled & (1 << b)) === 0;
}

export function isSolved(level: Level, state: GameState): boolean {
  for (const g of level.goals) if (!state.crates.some((c) => c.pos === g)) return false;
  return true;
}

export function goalsCovered(level: Level, state: GameState): number {
  let n = 0;
  for (const g of level.goals) if (state.crates.some((c) => c.pos === g)) n++;
  return n;
}

/** Clé canonique d'un état (les caisses d'un même type sont interchangeables). */
export function stateKey(state: GameState): string {
  const wood: number[] = [];
  const ice: number[] = [];
  for (const c of state.crates) (c.kind === 'bois' ? wood : ice).push(c.pos);
  wood.sort((a, b) => a - b);
  ice.sort((a, b) => a - b);
  return String.fromCharCode(state.player, ...wood, 0xffff, ...ice) + '|' + state.filled.toString(36);
}
