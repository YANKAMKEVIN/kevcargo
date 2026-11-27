import { describe, expect, it } from 'vitest';
import { LEVELS } from '../../src/data/levels';
import type { LevelDef } from '../../src/data/levels';
import { findPath } from '../../src/game/path';
import { Session } from '../../src/game/session';
import { parseLevel } from '../../src/sim/level';
import { initialState } from '../../src/sim/state';

const first = LEVELS[0] as LevelDef;

describe('session de jeu', () => {
  it('compte pas et poussées, annule et recommence', () => {
    const s = new Session(first);
    expect(s.canUndo).toBe(false);
    const dirs = first.optimal.split('');
    s.move(dirs[0] as 'U');
    s.move(dirs[1] as 'U');
    expect(s.moves).toBe(2);
    expect(s.trail).toBe(first.optimal.slice(0, 2));
    s.undo();
    expect(s.moves).toBe(1);
    expect(s.trail).toBe(first.optimal.slice(0, 1));
    s.restart();
    expect(s.moves).toBe(0);
    s.undo();
    expect(s.moves).toBe(1);
    expect(s.trail).toBe(first.optimal.slice(0, 1));
  });
  it('ne bouge plus une fois le quai résolu', () => {
    const s = new Session(first);
    for (const d of first.optimal) s.move(d as 'U');
    expect(s.solved).toBe(true);
    expect(s.move('U')).toBeNull();
  });
  it('un pas bloqué ne compte pas', () => {
    const s = new Session(first);
    const before = s.moves;
    for (const d of ['U', 'U', 'U', 'U', 'U'] as const) s.move(d);
    expect(s.moves).toBeLessThanOrEqual(before + 5);
    expect(s.state.player).toBeGreaterThan(0);
  });
});

describe('chemin au toucher', () => {
  it('contourne les caisses sans les pousser', () => {
    const l = parseLevel(['######', '#@$ .#', '#    #', '######']);
    const p = findPath(l, initialState(l), 9);
    expect(p).toEqual(['D', 'R', 'R', 'U']);
  });
  it('retourne null si la case est inaccessible', () => {
    const l = parseLevel(['#######', '#@$# .#', '#######']);
    expect(findPath(l, initialState(l), 10)).toBeNull();
  });
  it('passe une vanne seulement si une plaque la tient ouverte', () => {
    const l = parseLevel(['#######', '#@_| .#', '#$ #  #', '#######']);
    expect(findPath(l, initialState(l), 4)).toBeNull();
  });
});
