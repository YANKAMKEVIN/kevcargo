import { describe, expect, it } from 'vitest';
import { LEVELS, levelsOfWorld } from '../../src/data/levels';
import { WORLDS } from '../../src/data/worlds';
import { MAX_STARS, recordWin, suggested } from '../../src/meta/progress';
import { defaultSave } from '../../src/save/save';
import { manifeste } from '../../src/ui/manifeste';

describe('manifeste de la porte', () => {
  it('première visite : on charge le premier quai, rien n’est rangé', () => {
    const m = manifeste(defaultSave());
    const premier = LEVELS[0]!;
    expect(m.commence).toBe(false);
    expect(m.verbe).toBe('Charger');
    expect(m.prochain).toBe(`Quai ${premier.id} · ${premier.name}`);
    expect(m.ranges).toBe(`${LEVELS.length} quais à ranger`);
    expect(m.etoiles).toBe(`★ 0 / ${MAX_STARS}`);
    expect(m.heure).toBe(WORLDS[0]!.hour);
    expect(m.monde).toBe(WORLDS[0]!.name);
  });

  it('partie en cours : on reprend au quai conseillé, avec le compte exact', () => {
    const s = defaultSave();
    const w1 = levelsOfWorld(1);
    recordWin(s, w1[0]!.id, 10, 2, 10, 0);
    recordWin(s, w1[1]!.id, 10, 2, 10, 0);
    const m = manifeste(s);
    const q = suggested(s);
    expect(m.commence).toBe(true);
    expect(m.verbe).toBe('Reprendre');
    expect(m.prochain).toBe(`Quai ${q.id} · ${q.name}`);
    expect(m.ranges).toBe(`2 sur ${LEVELS.length} rangés`);
    expect(m.etoiles).toMatch(/^★ [1-6] \/ \d+$/);
  });

  it('l’heure affichée suit le monde du quai conseillé', () => {
    const s = defaultSave();
    for (const l of levelsOfWorld(1)) recordWin(s, l.id, 10, 2, 10, 0);
    const m = manifeste(s);
    const monde = WORLDS.find((w) => w.id === suggested(s).world)!;
    expect(m.heure).toBe(monde.hour);
    expect(m.monde).toBe(monde.name);
  });
});
