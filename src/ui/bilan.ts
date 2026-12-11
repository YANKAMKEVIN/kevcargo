/**
 * Bilan de fin de quai : Kev salue, nomme la performance, les étoiles tombent une à une,
 * puis la suite arrive en dernier. Fonctions pures (testées) et minuterie de la file.
 */

export interface Perf {
  id: string;
  moves: number;
  optimal: number;
  stars: number;
  record: boolean;
  first: boolean;
  hints: number;
}

export type Pose = 'salut' | 'pousse';

/** Intervalle entre deux éléments qui arrivent sur la carte (grille : 300 ms). */
export const PAS_FILE = 300;

const PARFAITS = ['Pile au solveur !', 'Rangé au cordeau !', 'Du travail d’orfèvre !'];
const BIENS = ['Bien rangé !', 'Le quai est propre !'];

function graine(id: string): number {
  let n = 0;
  for (const c of id) n = (n * 31 + c.charCodeAt(0)) >>> 0;
  return n;
}

/** Titre de victoire, choisi parmi 8 selon la performance (et le quai, pour varier). */
export function titreVictoire(p: Perf): string {
  if (p.hints > 0) return 'Rangé, avec un coup de main !';
  if (p.record && !p.first) return 'Nouveau record !';
  if (p.moves <= p.optimal) return PARFAITS[graine(p.id) % PARFAITS.length] as string;
  if (p.stars >= 2) return BIENS[graine(p.id) % BIENS.length] as string;
  return 'Ça tient ! On peut faire mieux.';
}

/** Phrase qui nomme la performance, en chiffres. */
export function phrasePerf(p: Perf): string {
  const pas = (n: number) => `${n} pas`;
  if (p.moves <= p.optimal) return `${pas(p.moves)}, autant que le solveur du port.`;
  const ecart = p.moves - p.optimal;
  return `${pas(p.moves)} : le solveur en fait ${p.optimal}. ${ecart === 1 ? 'Un pas' : `${ecart} pas`} à gagner pour trois étoiles.`;
}

/** Kev salue quand c'est parfait, sinon il pousse encore. */
export function poseKev(p: Perf): Pose {
  return p.moves <= p.optimal && p.hints === 0 ? 'salut' : 'pousse';
}

export interface Suite { id: string; name: string; world: number }

/** Ce qui vient ensuite, annoncé en dernier sur la carte. */
export function annonceSuite(courant: { world: number }, suite: Suite | undefined, nomMonde: (w: number) => string): string {
  if (!suite) return 'Tous les quais sont rangés.';
  if (suite.world !== courant.world) return `Monde ${suite.world} ouvert : ${nomMonde(suite.world)}`;
  return `Ensuite : ${suite.id} · ${suite.name}`;
}

/**
 * Moments d'arrivée (ms) des éléments de la carte : Kev, titre, chaque étoile, chiffres,
 * phrase, puis la suite et les boutons. En mouvement réduit, tout arrive d'un coup.
 */
export function horaires(etoiles: number, reduit: boolean): { kev: number; titre: number; etoiles: number[]; chiffres: number; phrase: number; suite: number } {
  if (reduit) return { kev: 0, titre: 0, etoiles: Array.from({ length: etoiles }, () => 0), chiffres: 0, phrase: 0, suite: 0 };
  const e = Array.from({ length: etoiles }, (_, i) => PAS_FILE * (2 + i));
  const apres = PAS_FILE * (2 + Math.max(etoiles, 1));
  return { kev: 0, titre: PAS_FILE, etoiles: e, chiffres: apres, phrase: apres + PAS_FILE, suite: apres + 2 * PAS_FILE };
}

/** Valeur affichée par un compteur qui défile, au temps t (ms) sur une durée d. */
export function defile(cible: number, t: number, d: number): number {
  if (d <= 0 || t >= d) return cible;
  if (t <= 0) return 0;
  const k = t / d;
  return Math.round(cible * (1 - (1 - k) * (1 - k)));
}
