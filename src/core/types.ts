/** Directions de déplacement, dans l'ordre du codage des solutions (U, D, L, R). */
export type Dir = 'U' | 'D' | 'L' | 'R';

export const DIRS: readonly Dir[] = ['U', 'D', 'L', 'R'];

export const DELTA: Readonly<Record<Dir, { dx: number; dy: number }>> = {
  U: { dx: 0, dy: -1 },
  D: { dx: 0, dy: 1 },
  L: { dx: -1, dy: 0 },
  R: { dx: 1, dy: 0 },
};

export const OPPOSITE: Readonly<Record<Dir, Dir>> = { U: 'D', D: 'U', L: 'R', R: 'L' };

export function isDir(c: string): c is Dir {
  return c === 'U' || c === 'D' || c === 'L' || c === 'R';
}
