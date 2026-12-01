import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { allQuais, buildFixtures, quaisKotlin, QUAIS_KT, serialize } from '../../natif/outils/fixtures';

/**
 * La version native (Kotlin) se teste contre natif/spec/*.json et embarque les quais générés.
 * Si les règles, le solveur, la sauvegarde ou les quais web changent, ce test échoue tant que
 * les fixtures n'ont pas été régénérées (npm run natif:fixtures) : la CI native suit alors.
 */
describe('fixtures de conformité de la version native', () => {
  const built = buildFixtures();
  for (const [name, data] of Object.entries(built)) {
    it(`natif/spec/${name}.json est à jour`, () => {
      const onDisk = readFileSync(new URL(`../../natif/spec/${name}.json`, import.meta.url), 'utf8');
      expect(onDisk === serialize(data)).toBe(true);
    });
  }
  it('les quais embarqués en Kotlin sont à jour', () => {
    const onDisk = readFileSync(new URL(`../../${QUAIS_KT}`, import.meta.url), 'utf8');
    expect(onDisk === quaisKotlin(allQuais())).toBe(true);
  });
  it('couvre les 60 quais du jeu web et les 10 quais de l’embauche', () => {
    const quais = allQuais();
    expect(quais.filter((q) => q.world === 0).length).toBe(10);
    expect(quais.filter((q) => q.world > 0).length).toBe(60);
  });
});
