/**
 * Illustrations peintes disponibles dans public/assets (générées hors du jeu, voir art/).
 * Tant qu'une illustration manque, le décor peint par le code (render/backdrop.ts) la remplace.
 */
export const ART: Readonly<Record<string, string>> = {};

export function artUrl(key: string): string | null {
  const f = ART[key];
  return f ? `./assets/${f}` : null;
}
