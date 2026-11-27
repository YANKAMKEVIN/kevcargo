import { describe, expect, it } from 'vitest';
import { LEVELS, levelsOfWorld } from '../../src/data/levels';
import type { LevelDef } from '../../src/data/levels';
import { LOOKAHEAD, WORLD_UNLOCK, levelUnlocked, recordWin, starsFor, suggested, totalStars, worldUnlocked } from '../../src/meta/progress';
import { defaultSave } from '../../src/save/save';

describe('progression', () => {
  it('étoiles selon l’écart au solveur', () => {
    expect(starsFor(20, 20)).toBe(3);
    expect(starsFor(30, 20)).toBe(2);
    expect(starsFor(31, 20)).toBe(1);
  });
  it('quais ouverts d’avance', () => {
    const s = defaultSave();
    const w1 = levelsOfWorld(1);
    expect(w1.filter((l) => levelUnlocked(s, l))).toHaveLength(LOOKAHEAD);
    recordWin(s, w1[0]!.id, 10, 2, 10, 0);
    expect(w1.filter((l) => levelUnlocked(s, l))).toHaveLength(LOOKAHEAD + 1);
  });
  it('monde suivant après assez de quais', () => {
    const s = defaultSave();
    expect(worldUnlocked(s, 2)).toBe(false);
    for (const l of levelsOfWorld(1).slice(0, WORLD_UNLOCK)) recordWin(s, l.id, 100, 10, 50, 0);
    expect(worldUnlocked(s, 2)).toBe(true);
    expect(worldUnlocked(s, 3)).toBe(false);
  });
  it('un record ne baisse jamais', () => {
    const s = defaultSave();
    const id = (LEVELS[0] as LevelDef).id;
    expect(recordWin(s, id, 30, 5, 20, 0).first).toBe(true);
    expect(recordWin(s, id, 40, 6, 20, 0).improved).toBe(false);
    expect(s.quais[id]?.bestMoves).toBe(30);
    expect(recordWin(s, id, 20, 4, 20, 0).improved).toBe(true);
    expect(s.quais[id]?.stars).toBe(3);
    expect(totalStars(s)).toBe(3);
  });
  it('un indice plafonne à deux étoiles', () => {
    const s = defaultSave();
    expect(recordWin(s, (LEVELS[0] as LevelDef).id, 20, 4, 20, 1).record.stars).toBe(2);
  });
  it('quai conseillé', () => {
    const s = defaultSave();
    expect(suggested(s).id).toBe('1-1');
    recordWin(s, '1-1', 9, 2, 9, 0);
    expect(suggested(s).id).toBe('1-2');
  });
});
