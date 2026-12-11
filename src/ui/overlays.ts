import type { WorldDef } from '../data/worlds';
import { WORLD_BY_ID } from '../data/worlds';
import type { Settings } from '../save/schema';
import { artUrl } from '../data/art';
import { $, h, starsHtml } from './dom';
import { auClavier, noteTouches } from './appareil';
import type { Pose, Suite } from './bilan';
import { annonceSuite, defile, horaires, phrasePerf, poseKev, titreVictoire } from './bilan';

function modal(): HTMLElement {
  return $('#modal');
}

export function closeModal(): void {
  viderFile();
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
  id: string;
  world: number;
  name: string;
  moves: number;
  pushes: number;
  optimal: number;
  stars: number;
  record: boolean;
  first: boolean;
  hints: number;
  hasNext: boolean;
  suite?: Suite;
  /** Mouvement réduit : tout arrive d'un coup. */
  reduit: boolean;
}

let fileTimers: number[] = [];
function viderFile(): void {
  fileTimers.forEach((t) => window.clearTimeout(t));
  fileTimers = [];
}
function plusTard(ms: number, f: () => void): void {
  if (ms <= 0) f();
  else fileTimers.push(window.setTimeout(f, ms));
}

/** Kev en médaillon, découpé dans l'illustration du titre : il salue, ou il pousse encore. */
function medaillonKev(pose: Pose): HTMLElement {
  const url = artUrl('titre');
  return h('div', { class: `kev-bilan pose-${pose}`, 'aria-hidden': 'true' },
    h('span', { class: 'kev-medaillon', style: url ? `background-image:url(${url})` : undefined }),
    pose === 'salut' ? h('span', { class: 'kev-main' }) : null);
}

export function showWin(info: WinInfo, cb: { next(): void; replay(): void; list(): void; etoile?(i: number): void; suite?(): void }): void {
  viderFile();
  const t = horaires(info.stars, info.reduit);
  const vu = (el: HTMLElement, ms: number, f?: () => void) => {
    el.classList.add('en-file');
    plusTard(ms, () => { el.classList.add('vu'); f?.(); });
    return el;
  };
  const etoiles = h('div', { class: 'grandes-etoiles', html: starsHtml(info.stars) });
  etoiles.querySelectorAll<HTMLElement>('.pleine').forEach((e, i) => vu(e, t.etoiles[i] ?? 0, () => cb.etoile?.(i)));
  const compteur = (n: number, label: string) => {
    const s = h('strong', {}, info.reduit ? String(n) : '0');
    return { el: h('div', {}, s, h('span', {}, label)), s, n };
  };
  const cs = [compteur(info.moves, 'pas'), compteur(info.pushes, 'poussées'), compteur(info.optimal, 'record du port')];
  const chiffres = vu(h('div', { class: 'chiffres' }, ...cs.map((c) => c.el)), t.chiffres, () => {
    if (info.reduit) return;
    const t0 = performance.now();
    const tick = () => {
      const dt = performance.now() - t0;
      cs.forEach((c) => { c.s.textContent = String(defile(c.n, dt, 450)); });
      if (dt < 450 && document.contains(chiffres)) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  });
  const perf = { id: info.id, moves: info.moves, optimal: info.optimal, stars: info.stars, record: info.record, first: info.first, hints: info.hints };
  open(h('div', { class: 'carte carte-victoire', role: 'dialog', 'aria-labelledby': 'victoire-titre', 'data-pose': poseKev(perf) },
    vu(medaillonKev(poseKev(perf)), t.kev),
    vu(h('h2', { id: 'victoire-titre', class: 'bulle-kev' }, titreVictoire(perf)), t.titre),
    h('p', { class: 'carte-sur' }, `Quai rangé · ${info.id} · ${info.name}`),
    etoiles,
    chiffres,
    vu(h('p', { class: 'verdict' }, phrasePerf(perf)), t.phrase),
    info.hints > 0 ? h('p', { class: 'note' }, 'Indice utilisé : deux étoiles au plus.') : null,
    vu(h('p', { class: 'suite-quai' }, annonceSuite({ world: info.world }, info.suite, (w) => WORLD_BY_ID.get(w)?.name ?? '')), t.suite, cb.suite),
    info.hasNext ? h('button', { class: 'btn btn-principal btn-large', id: 'btn-suivant', onclick: () => { closeModal(); cb.next(); } }, 'Quai suivant') : null,
    h('div', { class: 'carte-actions' },
      h('button', { class: 'btn', onclick: () => { closeModal(); cb.replay(); } }, 'Rejouer'),
      h('button', { class: 'btn', onclick: () => { closeModal(); cb.list(); } }, 'Quais'),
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
