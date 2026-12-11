import { describe, expect, it } from 'vitest';
import { annonceSuite, defile, horaires, PAS_FILE, phrasePerf, poseKev, titreVictoire } from '../../src/ui/bilan';
import type { Perf } from '../../src/ui/bilan';
import { LEVELS, nextLevel } from '../../src/data/levels';

const base: Perf = { id: '1-1', moves: 3, optimal: 3, stars: 3, record: true, first: true, hints: 0 };

describe('bilan de fin de quai', () => {
  it('nomme la performance : parfait, record, indice, deux étoiles, une étoile', () => {
    expect(titreVictoire(base)).toMatch(/!$/);
    expect(titreVictoire({ ...base, first: false })).toBe('Nouveau record !');
    expect(titreVictoire({ ...base, hints: 1 })).toBe('Rangé, avec un coup de main !');
    expect(['Bien rangé !', 'Le quai est propre !']).toContain(titreVictoire({ ...base, moves: 5, stars: 2, first: true }));
    expect(titreVictoire({ ...base, moves: 20, stars: 1 })).toBe('Ça tient ! On peut faire mieux.');
  });

  it('varie les titres sur la campagne : au moins 6 titres différents', () => {
    const titres = new Set<string>();
    for (const l of LEVELS) {
      for (const p of [{ moves: 3, stars: 3, first: true }, { moves: 9, stars: 2, first: true }, { moves: 30, stars: 1, first: true }, { moves: 3, stars: 3, first: false }]) {
        titres.add(titreVictoire({ ...base, id: l.id, ...p }));
      }
      titres.add(titreVictoire({ ...base, id: l.id, hints: 1 }));
    }
    expect(titres.size).toBeGreaterThanOrEqual(6);
    expect(titres.size).toBeLessThanOrEqual(8);
  });

  it('dit l’écart avec le solveur, en chiffres', () => {
    expect(phrasePerf(base)).toBe('3 pas, autant que le solveur du port.');
    expect(phrasePerf({ ...base, moves: 4 })).toBe('4 pas : le solveur en fait 3. Un pas à gagner pour trois étoiles.');
    expect(phrasePerf({ ...base, moves: 18, optimal: 14 })).toContain('4 pas à gagner');
  });

  it('Kev salue quand c’est parfait sans indice, sinon il pousse encore', () => {
    expect(poseKev(base)).toBe('salut');
    expect(poseKev({ ...base, moves: 5 })).toBe('pousse');
    expect(poseKev({ ...base, hints: 1 })).toBe('pousse');
  });

  it('annonce la suite : quai suivant, nouveau monde, ou fin', () => {
    const nom = (w: number) => `Monde-${w}`;
    const n = nextLevel('1-1');
    expect(annonceSuite({ world: 1 }, n, nom)).toBe(`Ensuite : 1-2 · ${n?.name}`);
    const dernierDu1 = LEVELS.filter((l) => l.world === 1).at(-1);
    const premierDu2 = nextLevel(dernierDu1?.id ?? '');
    expect(annonceSuite({ world: 1 }, premierDu2, nom)).toBe('Monde 2 ouvert : Monde-2');
    expect(annonceSuite({ world: 5 }, undefined, nom)).toBe('Tous les quais sont rangés.');
  });

  it('fait arriver les éléments en file, toutes les 300 ms, la suite en dernier', () => {
    const t = horaires(3, false);
    expect(t.etoiles).toEqual([2 * PAS_FILE, 3 * PAS_FILE, 4 * PAS_FILE]);
    const tous = [t.kev, t.titre, ...t.etoiles, t.chiffres, t.phrase, t.suite];
    for (let i = 1; i < tous.length; i++) expect((tous[i] as number) - (tous[i - 1] as number)).toBe(PAS_FILE);
    expect(Math.max(...tous)).toBe(t.suite);
    expect(t.suite).toBeLessThanOrEqual(2100);
    const r = horaires(2, true);
    expect([r.kev, r.titre, ...r.etoiles, r.chiffres, r.phrase, r.suite].every((x) => x === 0)).toBe(true);
  });

  it('les compteurs défilent de 0 jusqu’à la valeur', () => {
    expect(defile(18, 0, 450)).toBe(0);
    expect(defile(18, 450, 450)).toBe(18);
    const mi = defile(18, 225, 450);
    expect(mi).toBeGreaterThan(9);
    expect(mi).toBeLessThan(18);
    expect(defile(7, 100, 0)).toBe(7);
  });
});
