import { mkdirSync, writeFileSync } from 'node:fs';
import { allQuais, buildFixtures, quaisKotlin, QUAIS_KT, serialize } from './fixtures';

const dir = new URL('../spec/', import.meta.url);
mkdirSync(dir, { recursive: true });
for (const [name, data] of Object.entries(buildFixtures())) {
  writeFileSync(new URL(`${name}.json`, dir), serialize(data));
  console.log(`natif/spec/${name}.json`);
}
const kt = new URL(`../../${QUAIS_KT}`, import.meta.url);
mkdirSync(new URL('.', kt), { recursive: true });
writeFileSync(kt, quaisKotlin(allQuais()));
console.log(QUAIS_KT);
