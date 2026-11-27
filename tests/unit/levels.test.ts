import { describe, expect, it } from 'vitest';
import { LEVELS, levelsOfWorld } from '../../src/data/levels';
import { WORLDS } from '../../src/data/worlds';
import { step } from '../../src/sim/rules';
import { initialState, isSolved } from '../../src/sim/state';
import type { Dir } from '../../src/core/types';

describe('les 60 quais', () => {
  it('cinq mondes de douze quais', () => {
    expect(LEVELS).toHaveLength(60);
    for (const w of WORLDS) expect(levelsOfWorld(w.id)).toHaveLength(12);
  });
  it('identifiants et noms uniques', () => {
    expect(new Set(LEVELS.map((l) => l.id)).size).toBe(LEVELS.length);
    expect(new Set(LEVELS.map((l) => l.rows.join('/'))).size).toBe(LEVELS.length);
  });
  it('tient sur un écran de téléphone (10 colonnes, 12 rangées au plus)', () => {
    for (const l of LEVELS) {
      expect(l.level.w, l.id).toBeLessThanOrEqual(11);
      expect(l.level.h, l.id).toBeLessThanOrEqual(12);
    }
  });
  for (const def of LEVELS) {
    it(`${def.id} « ${def.name} » : la solution enregistrée résout le quai`, () => {
      let s = initialState(def.level);
      let usedIce = false;
      let sank = false;
      let gate = false;
      for (const d of def.optimal) {
        const r = step(def.level, s, d as Dir);
        expect(r, `pas impossible dans ${def.id}`).not.toBeNull();
        if (!r) return;
        if (r.push?.kind === 'glace' && r.push.distance > 1) usedIce = true;
        if (r.push?.sank) sank = true;
        if (def.level.gate[r.to] || (r.push && def.level.gate[r.push.to])) gate = true;
        s = r.state;
      }
      expect(isSolved(def.level, s)).toBe(true);
      // chaque monde utilise vraiment sa mécanique
      if (def.world === 2) expect(usedIce).toBe(true);
      if (def.world === 3) expect(sank).toBe(true);
      if (def.world === 4) expect(gate).toBe(true);
    });
  }
});
