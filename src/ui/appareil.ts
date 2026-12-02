/**
 * Consignes selon l'appareil : au doigt, on ne parle jamais du clavier ;
 * avec une souris (ordinateur), les touches s'affichent.
 */
export function auClavier(): boolean {
  return typeof matchMedia === 'function' && matchMedia('(hover: hover) and (pointer: fine)').matches;
}

/** Ligne d'accueil avant la première partie. */
export function consigneAccueil(clavier: boolean): string {
  return clavier ? 'Flèches ou ZQSD pour pousser les caisses' : 'Glisse du doigt pour pousser les caisses';
}

/** Rappel des touches dans les réglages : seulement au clavier. */
export function noteTouches(clavier: boolean): string | null {
  return clavier ? 'Clavier : flèches ou ZQSD/WASD · Z ou Retour arrière : annuler · R : recommencer · H : indice' : null;
}
