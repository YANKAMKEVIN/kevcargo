import { LEVELS } from '../data/levels';
import { WORLDS } from '../data/worlds';
import { suggested, totalStars, MAX_STARS } from '../meta/progress';
import type { SaveData } from '../save/schema';

/**
 * Ce que la porte du conteneur affiche à l'accueil : rien d'inventé, tout vient de la sauvegarde.
 * L'heure est celle du monde où la nuit en est, et l'étiquette principale nomme le prochain quai.
 */
export interface Manifeste {
  /** Une partie a déjà commencé : l'étiquette principale dit « Reprendre ». */
  readonly commence: boolean;
  /** Verbe de l'étiquette principale. */
  readonly verbe: 'Charger' | 'Reprendre';
  /** Heure du monde en cours, telle que le port l'affiche (« 18 h 40 »). */
  readonly heure: string;
  /** Nom du monde en cours. */
  readonly monde: string;
  /** Prochain quai conseillé : « Quai 1-3 · L’allée des filets ». */
  readonly prochain: string;
  /** Quais déjà rangés, sur le total : « 2 sur 60 rangés », ou « 60 quais à ranger » au début. */
  readonly ranges: string;
  /** Étoiles gagnées sur le maximum : « ★ 5 / 180 ». */
  readonly etoiles: string;
}

export function manifeste(save: SaveData): Manifeste {
  const faits = Object.keys(save.quais).length;
  const quai = suggested(save);
  const monde = WORLDS.find((w) => w.id === quai.world) ?? WORLDS[0];
  if (!monde) throw new Error('Aucun monde');
  return {
    commence: faits > 0,
    verbe: faits > 0 ? 'Reprendre' : 'Charger',
    heure: monde.hour,
    monde: monde.name,
    prochain: `Quai ${quai.id} · ${quai.name}`,
    ranges: faits === 0 ? `${LEVELS.length} quais à ranger` : `${faits} sur ${LEVELS.length} rangé${faits > 1 ? 's' : ''}`,
    etoiles: `★ ${totalStars(save)} / ${MAX_STARS}`,
  };
}
