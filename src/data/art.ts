/**
 * Illustrations peintes disponibles dans public/assets (générées hors du jeu, voir art/).
 * Tant qu'une illustration manque, le décor peint par le code (render/backdrop.ts) la remplace.
 */
export const ART: Readonly<Record<string, string>> = {
  titre: 'titre.webp',
  fin: 'fin.webp',
  monde1: 'monde1.webp',
  monde2: 'monde2.webp',
  monde3: 'monde3.webp',
  monde4: 'monde4.webp',
  monde5: 'monde5.webp',
};

export function artUrl(key: string): string | null {
  const f = ART[key];
  return f ? `./assets/${f}` : null;
}
