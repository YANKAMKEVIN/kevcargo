/** Ce que fait le bouton retour du téléphone. */
export type ActionRetour = 'quitter' | 'fermer' | 'ecran';

/** Ce que voit le joueur au moment d'appuyer sur retour. */
export interface EtatRetour {
  ecran: 'titre' | 'mondes' | 'quais' | 'jeu';
  fenetre: boolean;
}

/**
 * Bouton retour : il referme d'abord la fenêtre ouverte (leçon, quai réussi, réglages) ; sinon il
 * remonte d'un écran (quai → liste des quais → quais du port → titre) ; au titre, il quitte l'appli.
 */
export function actionRetour(e: EtatRetour): ActionRetour {
  if (e.fenetre) return 'fermer';
  return e.ecran === 'titre' ? 'quitter' : 'ecran';
}
