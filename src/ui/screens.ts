import { auClavier, consigneAccueil } from './appareil';
import { levelsOfWorld } from '../data/levels';
import type { LevelDef } from '../data/levels';
import { artUrl } from '../data/art';
import { WORLDS } from '../data/worlds';
import { completedIn, levelUnlocked, MAX_STARS, totalStars, WORLD_UNLOCK, worldUnlocked } from '../meta/progress';
import type { SaveData } from '../save/schema';
import { h, ICONS, starsHtml } from './dom';

export interface ScreenCallbacks {
  play(): void;
  openWorlds(): void;
  openWorld(world: number): void;
  openLevel(def: LevelDef): void;
  settings(): void;
  back(): void;
}

export function renderTitle(root: HTMLElement, save: SaveData, cb: ScreenCallbacks): void {
  const started = Object.keys(save.quais).length > 0;
  root.replaceChildren(
    h('div', { class: 'titre-bloc' },
      h('p', { class: 'surtitre' }, 'Port de Brumelune · une nuit, soixante quais'),
      h('h1', { class: 'logo' }, h('span', { class: 'logo-kev' }, 'Kev'), h('span', { class: 'logo-cargo' }, 'cargo')),
      h('p', { class: 'accroche' }, 'Le dernier cargo part à l’aube. Range chaque caisse sur sa lanterne.'),
      h('div', { class: 'titre-actions' },
        h('button', { class: 'btn btn-principal', id: 'btn-jouer', onclick: () => cb.play() }, started ? 'Continuer' : 'Jouer'),
        h('button', { class: 'btn', id: 'btn-quais', onclick: () => cb.openWorlds() }, 'Les quais'),
        h('button', { class: 'btn btn-icone', 'aria-label': 'Réglages', id: 'btn-reglages', onclick: () => cb.settings(), html: ICONS.reglages }),
      ),
      h('p', { class: 'titre-stats' }, started ? `★ ${totalStars(save)} / ${MAX_STARS}` : consigneAccueil(auClavier())),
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
