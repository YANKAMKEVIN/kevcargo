/**
 * Fin de quai mise en scène : les lanternes s'embrasent une à une de gauche à droite, puis le tampon
 * du port « QUAI RANGÉ » claque sur le plateau, et la carte de victoire n'arrive qu'après.
 * Courbes et ordre pures, testés dans tests/unit/tampon.test.ts.
 */
import { clamp } from '../core/math';

/** Écart entre deux lanternes de la cascade (ms). */
export const CASCADE_PAS = 140;
/** Le tampon claque après la cascade, au plus tard à ce délai (ms). */
export const DELAI_TAMPON_MAX = 900;
/** La carte de victoire arrive quand le quai illuminé a été vu (ms). */
export const DELAI_CARTE = 2000;
/** Durée de la frappe du tampon (ms). */
export const FRAPPE_MS = 260;

/** Ordre de la cascade : de gauche à droite, puis de haut en bas (balayage de lumière). */
export function ordreCascade(points: readonly { x: number; y: number }[]): number[] {
  return points.map((p, i) => ({ p, i })).sort((a, b) => a.p.x - b.p.x || a.p.y - b.p.y).map((e) => e.i);
}

/** Délai du tampon : juste après la dernière lanterne de la cascade, sans dépasser DELAI_TAMPON_MAX. */
export function delaiTampon(lanternes: number): number {
  return Math.min(DELAI_TAMPON_MAX, 260 + Math.max(0, lanternes - 1) * CASCADE_PAS);
}

/** Échelle du tampon pendant la frappe : tombe de haut (2,4), écrase un peu (0,92), se pose (1). */
export function frappe(t: number): number {
  const k = clamp(t / FRAPPE_MS, 0, 1);
  if (k < 0.55) { const u = k / 0.55; return 2.4 - 1.48 * u * u; }
  if (k < 0.8) return 0.92 + 0.08 * ((k - 0.55) / 0.25);
  return 1;
}
