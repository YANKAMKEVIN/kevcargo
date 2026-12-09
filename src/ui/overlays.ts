import type { WorldDef } from '../data/worlds';
import type { Settings } from '../save/schema';
import { artUrl } from '../data/art';
import { $, h, starsHtml } from './dom';
import { auClavier, noteTouches } from './appareil';

function modal(): HTMLElement {
  return $('#modal');
}

export function closeModal(): void {
  const m = modal();
  m.classList.remove('ouvert');
  m.replaceChildren();
}

export function isModalOpen(): boolean {
  return modal().classList.contains('ouvert');
}

function open(card: HTMLElement): void {
  const m = modal();
  m.replaceChildren(card);
  m.classList.add('ouvert');
  const first = card.querySelector<HTMLElement>('.btn-principal, button');
  first?.focus({ preventScroll: true });
}

/** Mini-schéma animé de la mécanique, dessiné en CSS. */
function mechanicDemo(w: WorldDef): HTMLElement {
  return h('div', { class: `demo demo-${w.mechanic}`, 'aria-hidden': 'true' },
    h('span', { class: 'demo-docker' }), h('span', { class: 'demo-caisse' }), h('span', { class: 'demo-cible' }),
    w.mechanic === 'eau' || w.mechanic === 'mixte' ? h('span', { class: 'demo-eau' }) : null,
    w.mechanic === 'vanne' ? h('span', { class: 'demo-vanne' }) : null,
  );
}

export function showIntro(w: WorldDef, onGo: () => void): void {
  open(h('div', { class: 'carte carte-intro', role: 'dialog', 'aria-labelledby': 'intro-titre', style: `--accent:${w.palette.accent}` },
    h('p', { class: 'carte-sur' }, `Monde ${w.id} · ${w.hour}`),
    h('h2', { id: 'intro-titre' }, w.intro.title),
    mechanicDemo(w),
    ...w.intro.lines.map((l) => h('p', {}, l)),
    h('button', { class: 'btn btn-principal', id: 'btn-intro-ok', onclick: () => { closeModal(); onGo(); } }, 'C’est parti'),
  ));
}

export interface WinInfo {
  name: string;
  moves: number;
  pushes: number;
  optimal: number;
  stars: number;
  record: boolean;
  first: boolean;
  hints: number;
  hasNext: boolean;
}

export function showWin(info: WinInfo, cb: { next(): void; replay(): void; list(): void }): void {
  const verdict = info.moves <= info.optimal
    ? 'Parfait : tu as égalé le solveur du port.'
    : `Le solveur l’a fait en ${info.optimal} pas. Trois étoiles à ${info.optimal} pas.`;
  open(h('div', { class: 'carte carte-victoire', role: 'dialog', 'aria-labelledby': 'victoire-titre' },
    h('p', { class: 'carte-sur' }, 'Quai rangé'),
    h('h2', { id: 'victoire-titre' }, info.name),
    h('div', { class: 'grandes-etoiles', html: starsHtml(info.stars) }),
    h('div', { class: 'chiffres' },
      h('div', {}, h('strong', {}, String(info.moves)), h('span', {}, 'pas')),
      h('div', {}, h('strong', {}, String(info.pushes)), h('span', {}, 'poussées')),
      h('div', {}, h('strong', {}, String(info.optimal)), h('span', {}, 'record du port')),
    ),
    h('p', { class: 'verdict' }, info.record && !info.first ? `Nouveau record ! ${verdict}` : verdict),
    info.hints > 0 ? h('p', { class: 'note' }, 'Indice utilisé : deux étoiles au plus.') : null,
    h('div', { class: 'carte-actions' },
      h('button', { class: 'btn', onclick: () => { closeModal(); cb.replay(); } }, 'Rejouer'),
      h('button', { class: 'btn', onclick: () => { closeModal(); cb.list(); } }, 'Quais'),
      info.hasNext ? h('button', { class: 'btn btn-principal', id: 'btn-suivant', onclick: () => { closeModal(); cb.next(); } }, 'Quai suivant') : null,
    ),
  ));
}

export function showSettings(s: Settings, onChange: (s: Settings) => void, onReset: () => void): void {
  const range = (label: string, key: 'music' | 'sfx') =>
    h('label', { class: 'reglage' }, h('span', {}, label),
      h('input', { type: 'range', min: 0, max: 1, step: 0.05, value: s[key], 'aria-label': label, oninput: (e: Event) => { s[key] = Number((e.target as HTMLInputElement).value); onChange(s); } }));
  const check = (label: string, key: 'haptics' | 'reducedMotion' | 'dpad') =>
    h('label', { class: 'reglage' }, h('span', {}, label),
      h('input', { type: 'checkbox', checked: s[key], 'aria-label': label, onchange: (e: Event) => { s[key] = (e.target as HTMLInputElement).checked; onChange(s); } }));
  let confirm = false;
  const reset = h('button', { class: 'btn btn-danger' }, 'Effacer la progression');
  reset.addEventListener('click', () => {
    if (!confirm) { confirm = true; reset.textContent = 'Toucher encore pour confirmer'; return; }
    onReset();
    closeModal();
  });
  open(h('div', { class: 'carte carte-reglages', role: 'dialog', 'aria-labelledby': 'reglages-titre' },
    h('h2', { id: 'reglages-titre' }, 'Réglages'),
    range('Musique', 'music'),
    range('Effets', 'sfx'),
    check('Vibrations', 'haptics'),
    check('Animations réduites', 'reducedMotion'),
    check('Flèches à l’écran', 'dpad'),
    (() => {
      const note = noteTouches(auClavier());
      return note ? h('p', { class: 'note' }, note) : null;
    })(),
    reset,
    h('button', { class: 'btn btn-principal', onclick: () => closeModal() }, 'Fermer'),
  ));
}

export function showEnding(stars: number, max: number, onClose: () => void): void {
  open(h('div', { class: 'carte carte-fin', role: 'dialog', 'aria-labelledby': 'fin-titre' },
    artUrl('fin') ? h('img', { class: 'fin-image', src: artUrl('fin') ?? '', alt: 'Le cargo s’éloigne à l’aube, salué par Kev' }) : null,
    h('p', { class: 'carte-sur' }, '6 h 02 · l’aube'),
    h('h2', { id: 'fin-titre' }, 'Le cargo largue les amarres'),
    h('p', {}, 'Toutes les lanternes brillent. Le port de Brumelune te salue d’un long coup de corne.'),
    h('p', { class: 'note' }, `★ ${stars} / ${max} : chaque quai peut encore se ranger en moins de pas.`),
    h('button', { class: 'btn btn-principal', onclick: () => { closeModal(); onClose(); } }, 'Merci, docker'),
  ));
}

let toastTimer = 0;
export function toast(text: string, ms = 2200): void {
  const t = $('#toast');
  t.textContent = text;
  t.classList.add('visible');
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => t.classList.remove('visible'), ms);
}

/** Tampon du port « QUAI RANGÉ » qui claque sur le plateau à la fin d'un quai, sans bloquer la main. */
export function tamponner(ecran: HTMLElement, nom: string): void {
  retirerTampon();
  const el = h('div', { class: 'tampon-port', 'aria-hidden': 'true' },
    h('span', { class: 'tampon-haut' }, 'Port de Kev · contrôlé'),
    h('strong', {}, 'Quai rangé'),
    h('span', { class: 'tampon-bas' }, nom));
  ecran.append(el);
  window.setTimeout(() => el.remove(), 2600);
}

export function retirerTampon(): void {
  document.querySelectorAll('.tampon-port').forEach((e) => e.remove());
}
