import { describe, expect, it } from 'vitest';
import { parseLevel, serialize, LevelFormatError } from '../../src/sim/level';
import { replay, step } from '../../src/sim/rules';
import { gatesOpen, goalsCovered, initialState, isSolved, stateKey } from '../../src/sim/state';
import type { GameState } from '../../src/sim/state';

const lv = (rows: string[]) => parseLevel(rows);
const show = (rows: string[], s: GameState) => serialize(lv(rows), s.player, s.crates, s.filled);

describe('lecture des quais', () => {
  it('lit murs, marques, caisses et docker', () => {
    const l = lv(['#####', '#@$.#', '#####']);
    expect(l.w).toBe(5);
    expect(l.start.player).toBe(6);
    expect(l.start.crates).toEqual([{ pos: 7, kind: 'bois' }]);
    expect(l.goals).toEqual([8]);
  });
  it('refuse les quais invalides', () => {
    expect(() => lv(['#####', '# $.#', '#####'])).toThrow(LevelFormatError);
    expect(() => lv(['#####', '#@$X#', '#####'])).toThrow(/inconnu/);
    expect(() => lv(['#####', '#@ .#', '#####'])).toThrow(/Moins de caisses/);
    expect(() => lv(['######', '#@$.|#', '######'])).toThrow(/Vanne sans plaque/);
    expect(() => lv(['#####', '#@@.#', '#####'])).toThrow(/Deux/);
  });
  it('réécrit un état à l’identique', () => {
    const rows = ['#######', '#@$ .~#', '#i _ |#', '#######'];
    const l = lv(rows);
    expect(serialize(l, l.start.player, l.start.crates, 0)).toEqual(rows);
  });
});

describe('caisses de bois', () => {
  const rows = ['######', '#@$ .#', '######'];
  it('se poussent d’une case', () => {
    const l = lv(rows);
    const r = step(l, initialState(l), 'R');
    expect(r?.push).toMatchObject({ distance: 1, sank: false });
    expect(show(rows, r!.state)).toEqual(['######', '# @$.#', '######']);
  });
  it('ne traversent pas les murs ni une autre caisse', () => {
    const l = lv(['######', '#@$$.#', '######']);
    expect(step(l, initialState(l), 'R')).toBeNull();
    const l2 = lv(['#####', '#@$#.', '#####'].map((r) => r.padEnd(5, '#')));
    expect(step(l2, initialState(l2), 'R')).toBeNull();
  });
  it('le quai est résolu quand chaque marque porte une caisse', () => {
    const l = lv(rows);
    const s = replay(l, initialState(l), 'RR');
    expect(s && isSolved(l, s)).toBe(true);
    expect(goalsCovered(l, s!)).toBe(1);
  });
  it('le docker ne sort pas du plateau', () => {
    const l = lv(['@$.', '###', '###'].map((r, i) => (i === 0 ? r : r)));
    expect(step(l, initialState(l), 'L')).toBeNull();
    expect(step(l, initialState(l), 'U')).toBeNull();
  });
});

describe('caisses de glace', () => {
  it('glissent jusqu’au mur', () => {
    const rows = ['########', '#@i   .#', '########'];
    const l = lv(rows);
    const r = step(l, initialState(l), 'R');
    expect(r?.push).toMatchObject({ distance: 4, kind: 'glace' });
    expect(r && isSolved(l, r.state)).toBe(true);
    expect(r?.to).toBe(10);
  });
  it('s’arrêtent contre une caisse', () => {
    const rows = ['########', '#@i  $.#', '########'];
    const l = lv(rows);
    const r = step(l, initialState(l), 'R');
    expect(show(rows, r!.state)).toEqual(['########', '# @ i$.#', '########']);
  });
  it('glissent par-dessus une marque sans s’y arrêter', () => {
    const rows = ['#########', '#@i . .$#', '#########'];
    const l = lv(rows);
    const r = step(l, initialState(l), 'R');
    expect(r?.push?.to).toBe(15);
  });
});

describe('eau', () => {
  const rows = ['#######', '#@$~ .#', '#######'];
  it('le docker ne nage pas', () => {
    const l = lv(['#####', '#@~.#', '#$  #', '#####']);
    expect(step(l, initialState(l), 'R')).toBeNull();
  });
  it('une caisse poussée dans l’eau coule et forme un ponton', () => {
    const l = lv(rows);
    const r = step(l, initialState(l), 'R');
    expect(r?.push).toMatchObject({ sank: true, to: 10 });
    expect(r!.state.crates).toHaveLength(0);
    expect(r!.state.filled).toBe(1);
    const r2 = step(l, r!.state, 'R');
    expect(r2?.to).toBe(10);
  });
  it('une caisse de glace coule à la première eau rencontrée', () => {
    const rowsIce = ['########', '#@i ~ .#', '########'];
    const l = lv(rowsIce);
    const r = step(l, initialState(l), 'R');
    expect(r?.push).toMatchObject({ sank: true, distance: 2 });
  });
});

describe('plaques et vannes', () => {
  const rows = ['########', '#@ _| .#', '#  $   #', '########'];
  it('vanne fermée sans pression', () => {
    const l = lv(rows);
    expect(gatesOpen(l, initialState(l))).toBe(false);
  });
  it('le docker sur la plaque ouvre la vanne, et elle se referme quand il part', () => {
    const l = lv(rows);
    const s = replay(l, initialState(l), 'RR');
    expect(s && gatesOpen(l, s)).toBe(true);
    const r = step(l, s!, 'R');
    expect(r?.to).toBe(12);
    expect(gatesOpen(l, r!.state)).toBe(false);
  });
  it('une caisse sur la plaque garde la vanne ouverte', () => {
    const l = lv(['########', '#   | .#', '#@$_#  #', '########']);
    const s = replay(l, initialState(l), 'R');
    expect(s && gatesOpen(l, s)).toBe(true);
    const through = replay(l, s!, 'URRR');
    expect(through?.player).toBe(13);
  });
  it('une vanne fermée bloque aussi les caisses', () => {
    const l = lv(['#######', '#@$|._#', '#######']);
    expect(step(l, initialState(l), 'R')).toBeNull();
  });
});

describe('clé d’état', () => {
  it('ne dépend pas de l’ordre des caisses de même type', () => {
    const a: GameState = { player: 1, crates: [{ id: 0, pos: 5, kind: 'bois' }, { id: 1, pos: 3, kind: 'bois' }], filled: 0 };
    const b: GameState = { player: 1, crates: [{ id: 1, pos: 3, kind: 'bois' }, { id: 0, pos: 5, kind: 'bois' }], filled: 0 };
    expect(stateKey(a)).toBe(stateKey(b));
  });
  it('distingue bois et glace, et les pontons', () => {
    const a: GameState = { player: 1, crates: [{ id: 0, pos: 5, kind: 'bois' }], filled: 0 };
    const b: GameState = { player: 1, crates: [{ id: 0, pos: 5, kind: 'glace' }], filled: 0 };
    expect(stateKey(a)).not.toBe(stateKey(b));
    expect(stateKey(a)).not.toBe(stateKey({ ...a, filled: 1 }));
  });
});
