import { auClavier, consigneAccueil } from './appareil';
import { levelsOfWorld } from '../data/levels';
import type { LevelDef } from '../data/levels';
import { artUrl } from '../data/art';
import { WORLDS } from '../data/worlds';
import { completedIn, levelUnlocked, totalStars, WORLD_UNLOCK, worldUnlocked } from '../meta/progress';
import type { SaveData } from '../save/schema';
import { h, ICONS, starsHtml } from './dom';
import { manifeste } from './manifeste';

export interface ScreenCallbacks {
  play(): void;
  openWorlds(): void;
  openWorld(world: number): void;
  openLevel(def: LevelDef): void;
  settings(): void;
  back(): void;
}

/** Une étiquette de fret : le nom de l'action, sa ligne de manifeste et son code-barres. */
function etiquette(id: string, nom: string, ligne: string, onclick: () => void, principal = false): HTMLElement {
  return h('button', { class: `btn etiquette${principal ? ' btn-principal' : ''}`, id, onclick },
    h('span', { class: 'eti-texte' }, h('span', { class: 'eti-nom' }, nom), h('small', {}, ligne)),
    h('span', { class: 'codebarre', 'aria-hidden': 'true' }),
  );
}

/** L'accueil : la porte du conteneur, entrouverte sur le quai où le docker pousse sa caisse. Titre au pochoir, bande de danger, heure du port, étiquettes de fret. */
export function renderTitle(root: HTMLElement, save: SaveData, cb: ScreenCallbacks): void {
  const m = manifeste(save);
  root.replaceChildren(
    h('div', { class: 'porte' },
      h('div', { class: 'porte-haut' },
        h('p', { class: 'code-conteneur', 'aria-hidden': 'true' }, h('span', {}, 'BRMU 406012 7'), h('span', {}, '45G1 · MAX 30 480 KG')),
        h('h1', { class: 'logo', 'aria-label': 'Kevcargo' }, h('span', { class: 'logo-kev' }, 'Kev'), h('span', { class: 'logo-cargo' }, 'cargo')),
        h('div', { class: 'danger', 'aria-hidden': 'true' }),
        h('div', { class: 'plaque' },
          h('span', {}, 'Port de Brumelune'),
          h('b', { class: 'plaque-heure' }, m.heure),
          h('span', {}, m.monde),
        ),
      ),
      h('div', { class: 'ouverture' }, h('img', { src: `${import.meta.env.BASE_URL}assets/titre.webp`, alt: 'Un jeune docker en ciré jaune pousse une caisse sur le quai, au crépuscule', decoding: 'async' })),
      h('div', { class: 'porte-bas' },
        h('div', { class: 'titre-actions' },
          etiquette('btn-jouer', m.verbe, m.prochain, () => cb.play(), true),
          etiquette('btn-quais', 'Les quais', m.ranges, () => cb.openWorlds()),
          etiquette('btn-reglages', 'Réglages', 'Son · confort', () => cb.settings()),
        ),
        h('p', { class: 'titre-stats' }, m.commence ? m.etoiles : consigneAccueil(auClavier())),
      ),
    ),
  );
}

export function renderWorlds(root: HTMLElement, save: SaveData, cb: ScreenCallbacks): void {
  const cards = WORLDS.map((w) => {
    const open = worldUnlocked(save, w.id);
    const done = completedIn(save, w.id);
    const total = levelsOfWorld(w.id).length;
    const stars = levelsOfWorld(w.id).reduce((s, l) => s + (save.quais[l.id]?.stars ?? 0), 0);
    return h('button', {
      class: `carte-monde${open ? '' : ' verrou'}`,
      'data-carte': w.id,
      style: `--ciel1:${w.palette.sky[0]};--ciel2:${w.palette.sky[1]};--accent:${w.palette.accent}${artUrl(`monde${w.id}`) ? `;--art:url(${artUrl(`monde${w.id}`)})` : ''}`,
      disabled: !open,
      onclick: () => open && cb.openWorld(w.id),
    },
      h('span', { class: 'monde-num' }, String(w.id)),
      h('span', { class: 'monde-heure' }, w.hour),
      h('span', { class: 'monde-nom' }, w.name),
      h('span', { class: 'monde-ligne' }, open ? w.tagline : `Finis ${WORLD_UNLOCK} quais du monde précédent`),
      h('span', { class: 'monde-prog' }, open ? `${done}/${total} quais · ★ ${stars}` : '', open ? null : h('span', { class: 'cadenas', html: ICONS.cadenas })),
    );
  });
  root.replaceChildren(
    h('header', { class: 'entete' },
      h('button', { class: 'btn btn-icone', 'aria-label': 'Retour', onclick: () => cb.back(), html: ICONS.retour }),
      h('h2', {}, 'Les quais de la nuit'),
      h('span', { class: 'entete-etoiles' }, `★ ${totalStars(save)}`),
    ),
    h('div', { class: 'grille-mondes' }, ...cards),
  );
}

export function renderLevels(root: HTMLElement, save: SaveData, world: number, cb: ScreenCallbacks): void {
  const w = WORLDS.find((x) => x.id === world);
  if (!w) return;
  const tiles = levelsOfWorld(world).map((def) => {
    const rec = save.quais[def.id];
    const open = levelUnlocked(save, def);
    return h('button', {
      class: `tuile-quai${rec ? ' fait' : ''}${open ? '' : ' verrou'}`,
      'data-quai': def.id,
      disabled: !open,
      onclick: () => open && cb.openLevel(def),
    },
      h('span', { class: 'quai-num' }, String(def.index)),
      h('span', { class: 'quai-nom' }, def.name),
      open ? h('span', { class: 'quai-etoiles', html: starsHtml(rec?.stars ?? 0) }) : h('span', { class: 'cadenas', html: ICONS.cadenas }),
    );
  });
  root.style.setProperty('--accent', w.palette.accent);
  root.replaceChildren(
    h('header', { class: 'entete' },
      h('button', { class: 'btn btn-icone', 'aria-label': 'Retour', onclick: () => cb.back(), html: ICONS.retour }),
      h('div', { class: 'entete-titres' }, h('h2', {}, w.name), h('p', {}, `${w.hour} · ${w.tagline}`)),
    ),
    h('div', { class: 'grille-quais' }, ...tiles),
  );
}
