// Pipeline d'images : PNG bruts (Codex) -> WebP optimisés dans public/assets, puis mise à jour de src/data/art.ts.
// Usage : node tools/assets.mjs <dossier_des_png_bruts>
import sharp from 'sharp';
import { mkdirSync, existsSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const SRC = process.argv[2];
if (!SRC || !existsSync(SRC)) {
  console.error('Usage : node tools/assets.mjs <dossier>');
  process.exit(1);
}
const OUT = 'public/assets';
mkdirSync(OUT, { recursive: true });
const IDS = ['titre', 'fin', 'monde1', 'monde2', 'monde3', 'monde4', 'monde5'];
const found = {};
for (const id of IDS) {
  const src = join(SRC, `${id}.png`);
  if (!existsSync(src)) { console.warn('manquant', id); continue; }
  await sharp(src).resize({ width: 1600, withoutEnlargement: true }).webp({ quality: 76 }).toFile(join(OUT, `${id}.webp`));
  found[id] = `${id}.webp`;
}
const body = Object.entries(found).map(([k, v]) => `  ${k}: '${v}',`).join('\n');
writeFileSync('src/data/art.ts', `/**
 * Illustrations peintes disponibles dans public/assets (générées hors du jeu, voir art/).
 * Tant qu'une illustration manque, le décor peint par le code (render/backdrop.ts) la remplace.
 */
export const ART: Readonly<Record<string, string>> = {
${body}
};

export function artUrl(key: string): string | null {
  const f = ART[key];
  return f ? \`./assets/\${f}\` : null;
}
`);
console.log('ok', Object.keys(found));
