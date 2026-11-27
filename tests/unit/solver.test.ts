import { describe, expect, it } from 'vitest';
import { parseLevel } from '../../src/sim/level';
import { replay } from '../../src/sim/rules';
import { initialState, isSolved } from '../../src/sim/state';
import { deadSquares, solve } from '../../src/solver/solver';

describe('solveur', () => {
  it('trouve la solution optimale d’un quai simple', () => {
    const l = parseLevel(['#######', '#@ $ .#', '#######']);
    const r = solve(l, initialState(l));
    expect(r.moves).toBe('RRR');
    expect(r.pushes).toBe(2);
  });
  it('rend une solution vide si déjà résolu', () => {
    const l = parseLevel(['#####', '#@*.#', '# $ #', '#####']);
    const s = { ...initialState(l), crates: [{ id: 0, pos: 7, kind: 'bois' as const }, { id: 1, pos: 8, kind: 'bois' as const }] };
    expect(solve(l, s).moves).toBe('');
  });
  it('détecte un quai insoluble', () => {
    const l = parseLevel(['######', '#$   #', '#@  .#', '######']);
    const r = solve(l, initialState(l));
    expect(r.moves).toBeNull();
    expect(r.truncated).toBe(false);
  });
  it('respecte la limite d’états', () => {
    const l = parseLevel(['#########', '#@      #', '# $ $ $ #', '#       #', '# . . . #', '#########']);
    const r = solve(l, initialState(l), { maxStates: 50 });
    expect(r.truncated).toBe(true);
  });
  it('résout avec glace, eau et vannes', () => {
    const l = parseLevel(['###########', '#    #    #', '#@ i~|  $.#', '# $ _#    #', '###########']);
    const r = solve(l, initialState(l));
    expect(r.moves).not.toBeNull();
    const end = replay(l, initialState(l), r.moves ?? '');
    expect(end && isSolved(l, end)).toBe(true);
  });
  it('les coins sans marque sont des cases mortes', () => {
    const l = parseLevel(['#####', '#@$ #', '#  .#', '#####']);
    const dead = deadSquares(l);
    expect(dead[6]).toBe(true); // coin haut-gauche
    expect(dead[13]).toBe(false); // la marque
  });
});
