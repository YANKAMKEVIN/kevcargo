import { AudioEngine } from '../audio/audio';
import type { Dir } from '../core/types';
import { artUrl } from '../data/art';
import { LEVELS, LEVEL_BY_ID, nextLevel } from '../data/levels';
import type { LevelDef } from '../data/levels';
import { WORLD_BY_ID, WORLDS } from '../data/worlds';
import { bindInput } from '../input/input';
import type { Action } from '../input/input';
import { MAX_STARS, recordWin, suggested, totalStars } from '../meta/progress';
import { paintBackdrop } from '../render/backdrop';
import { BoardRenderer } from '../render/renderer';
import { defaultSave, loadSave, writeSave } from '../save/save';
import type { KeyValueStore } from '../save/save';
import type { SaveData } from '../save/schema';
import { gatesOpen, goalsCovered } from '../sim/state';
import { HintService } from '../solver/hint';
import { $ } from '../ui/dom';
import { hudCounters, hudLevel } from '../ui/hud';
import { closeModal, isModalOpen, retirerTampon, showEnding, showIntro, showSettings, showWin, tamponner, toast } from '../ui/overlays';
import { DELAI_CARTE, delaiTampon } from '../render/tampon';
import { renderLevels, renderTitle, renderWorlds } from '../ui/screens';
import type { ScreenCallbacks } from '../ui/screens';
import { Session } from './session';
import type { ActionRetour, EtatRetour } from '../native/retour';

type Screen = 'titre' | 'mondes' | 'quais' | 'jeu';

/** Orchestration : écrans, partie, sauvegarde, sons. */
export class App {
  save: SaveData;
  screen: Screen = 'titre';
  session: Session | null = null;
  private world = 1;
  private readonly renderer: BoardRenderer;
  private readonly audio = new AudioEngine();
  private readonly hints = new HintService();
  private queue: Dir[] = [];
  private last = performance.now();
  private winTimer = 0;
  private readonly cb: ScreenCallbacks;

  constructor(private readonly store: KeyValueStore) {
    const loaded = loadSave(store);
    this.save = loaded.data;
    if (loaded.source === 'secours') queueMicrotask(() => toast('Sauvegarde restaurée depuis la copie de secours'));
    this.renderer = new BoardRenderer($('#plateau') as HTMLCanvasElement);
    this.cb = {
      play: () => this.startLevel(this.save.last && !this.save.quais[this.save.last] ? (LEVEL_BY_ID.get(this.save.last) as LevelDef) : suggested(this.save)),
      openWorlds: () => this.show('mondes'),
      openWorld: (w) => { this.world = w; this.show('quais'); },
      openLevel: (def) => this.startLevel(def),
      settings: () => this.openSettings(),
      back: () => this.back(),
    };
    this.applySettings();
    bindInput($('#plateau'), (a) => this.onAction(a), () => this.screen === 'jeu' && !isModalOpen());
    window.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && isModalOpen()) closeModal();
      else if (e.key === 'Escape' && this.screen !== 'jeu' && this.screen !== 'titre') this.back();
    });
    this.bindButtons();
    window.addEventListener('resize', () => this.onResize());
    document.addEventListener('visibilitychange', () => this.audio.suspend(document.hidden));
    const unlock = () => this.audio.unlock();
    window.addEventListener('pointerdown', unlock);
    window.addEventListener('keydown', unlock);
    this.show('titre');
    requestAnimationFrame((t) => this.loop(t));
  }

  private bindButtons(): void {
    $('#btn-retour-jeu').addEventListener('click', () => this.back());
    $('#btn-annuler').addEventListener('click', () => this.onAction({ type: 'undo' }));
    $('#btn-recommencer').addEventListener('click', () => this.onAction({ type: 'restart' }));
    $('#btn-indice').addEventListener('click', () => this.onAction({ type: 'hint' }));
    $('#btn-reglages-jeu').addEventListener('click', () => this.openSettings());
    for (const b of document.querySelectorAll<HTMLButtonElement>('[data-dir]')) {
      b.addEventListener('pointerdown', (e) => { e.preventDefault(); this.onAction({ type: 'move', dir: b.dataset.dir as Dir }); });
    }
  }

  private persist(): void {
    writeSave(this.store, this.save);
  }

  private applySettings(): void {
    const s = this.save.settings;
    this.audio.setVolumes(s.sfx, s.music);
    this.renderer.reducedMotion = s.reducedMotion;
    document.body.classList.toggle('avec-croix', s.dpad);
    document.body.classList.toggle('mouvement-reduit', s.reducedMotion);
  }

  private openSettings(): void {
    showSettings({ ...this.save.settings }, (s) => { this.save.settings = s; this.applySettings(); this.persist(); this.onResize(); }, () => {
      const settings = this.save.settings;
      this.save = defaultSave();
      this.save.settings = settings;
      this.persist();
      this.show('titre');
      toast('Progression effacée');
    });
  }

  show(screen: Screen): void {
    this.screen = screen;
    for (const el of document.querySelectorAll<HTMLElement>('.ecran')) el.classList.toggle('actif', el.id === screen);
    document.body.dataset.ecran = screen;
    if (screen === 'titre') renderTitle($('#titre'), this.save, this.cb);
    if (screen === 'mondes') renderWorlds($('#mondes'), this.save, this.cb);
    if (screen === 'quais') renderLevels($('#quais'), this.save, this.world, this.cb);
    const w = WORLD_BY_ID.get(screen === 'titre' ? 1 : this.world) ?? WORLDS[0];
    if (w) {
      document.body.dataset.monde = String(w.id);
      this.audio.setWorld(w.id);
      paintBackdrop($('#decor') as HTMLCanvasElement, w.palette, w.id);
      this.setArt(screen === 'titre' ? 'titre' : `monde${w.id}`);
    }
  }

  private artKey = '';
  /** Illustration peinte en fond, en fondu, si elle existe. */
  private setArt(key: string): void {
    if (key === this.artKey) return;
    this.artKey = key;
    const el = $('#decor-art');
    el.classList.remove('charge');
    const url = artUrl(key);
    if (!url) return;
    const img = new Image();
    img.onload = () => {
      if (this.artKey !== key) return;
      el.style.backgroundImage = `url(${url})`;
      el.classList.add('charge');
    };
    img.src = url;
  }

  /** Ce que voit le joueur (bouton retour du téléphone). */
  etatRetour(): EtatRetour { return { ecran: this.screen, fenetre: isModalOpen() }; }

  /** Applique l'action du bouton retour (sauf « quitter ») : comme le bouton « Retour » de l'écran. */
  retour(a: Exclude<ActionRetour, 'quitter'>): void {
    if (a === 'fermer') closeModal();
    else this.back();
  }

  /** L'appli passe derrière (true) ou revient (false) : son coupé, progression enregistrée. */
  veille(active: boolean): void {
    this.audio.suspend(active);
    if (active) this.persist();
  }

  private back(): void {
    if (isModalOpen()) return closeModal();
    if (this.screen === 'jeu') this.show('quais');
    else if (this.screen === 'quais') this.show('mondes');
    else this.show('titre');
  }

  startLevel(def: LevelDef): void {
    window.clearTimeout(this.winTimer);
    retirerTampon();
    closeModal();
    this.world = def.world;
    this.session = new Session(def);
    this.queue = [];
    this.save.last = def.id;
    this.persist();
    this.show('jeu');
    const w = WORLD_BY_ID.get(def.world);
    if (!w) return;
    this.renderer.setLevel(def, this.session.state, w.palette);
    hudLevel(def, this.save.quais[def.id]);
    this.refreshHud();
    if (!this.save.introsSeen.includes(def.world)) {
      this.save.introsSeen.push(def.world);
      this.persist();
      showIntro(w, () => undefined);
    }
  }

  private refreshHud(): void {
    const s = this.session;
    if (!s) return;
    hudCounters(s.moves, s.pushes, goalsCovered(s.def.level, s.state), s.def.level.goals.length, s.canUndo);
  }

  private onResize(): void {
    if (this.screen === 'jeu') this.renderer.resize();
    const w = WORLD_BY_ID.get(this.screen === 'titre' ? 1 : this.world);
    if (w) paintBackdrop($('#decor') as HTMLCanvasElement, w.palette, w.id);
  }

  private vibrate(ms: number): void {
    if (this.save.settings.haptics && 'vibrate' in navigator) navigator.vibrate(ms);
  }

  onAction(a: Action): void {
    const s = this.session;
    if (!s) return;
    switch (a.type) {
      case 'move':
        if (this.queue.length < 3) this.queue.push(a.dir);
        break;
      case 'tap': {
        const cell = this.renderer.cellAt(a.x, a.y);
        if (cell < 0) return;
        const { w } = s.def.level;
        const dx = (cell % w) - (s.state.player % w);
        const dy = Math.floor(cell / w) - Math.floor(s.state.player / w);
        if (Math.abs(dx) + Math.abs(dy) === 1) {
          this.queue = [dx === 1 ? 'R' : dx === -1 ? 'L' : dy === 1 ? 'D' : 'U'];
          return;
        }
        const path = s.pathTo(cell);
        if (path) this.queue = path;
        else this.audio.play('bloque');
        break;
      }
      case 'undo':
        this.queue = [];
        if (s.undo()) { this.renderer.snap(s.state); this.audio.play('annule'); this.save.stats.undos++; }
        this.refreshHud();
        break;
      case 'restart':
        this.queue = [];
        s.restart();
        this.renderer.snap(s.state);
        this.audio.play('annule');
        this.refreshHud();
        break;
      case 'hint':
        void this.hint();
        break;
      case 'back':
        this.back();
        break;
    }
  }

  private async hint(): Promise<void> {
    const s = this.session;
    if (!s || s.solved) return;
    toast('Le maître de quai réfléchit…', 1200);
    const r = await this.hints.ask(s.def, s.state);
    if (this.session !== s) return;
    if (r.kind === 'ok' && r.dirs[0]) {
      s.hints++;
      this.renderer.showHint(r.dirs.slice(0, 3));
      toast(`Indice : ${r.dirs.length} pas suffisent d’ici.`);
    } else if (r.kind === 'impasse') toast('Impasse : une caisse est coincée. Annule quelques pas.', 3000);
    else toast('Trop de possibilités d’ici : annule un peu et redemande.', 3000);
  }

  private playOne(dir: Dir): void {
    const s = this.session;
    if (!s) return;
    const lv = s.def.level;
    const before = goalsCovered(lv, s.state);
    const openBefore = gatesOpen(lv, s.state);
    const r = s.move(dir);
    if (!r) {
      this.queue = [];
      this.renderer.bump();
      this.audio.play('bloque');
      return;
    }
    this.renderer.onMove(r);
    this.save.stats.moves++;
    if (r.push) {
      this.save.stats.pushes++;
      this.vibrate(12);
      if (r.push.sank) { this.save.stats.sunk++; this.audio.play('plouf'); window.setTimeout(() => this.vibrate(30), 150); }
      else if (r.push.kind === 'glace') this.audio.play('glisse', r.push.distance);
      else this.audio.play('pousse');
    } else this.audio.play('pas');
    const after = goalsCovered(lv, r.state);
    if (after > before) { this.audio.play('lanterne', after); window.setTimeout(() => this.vibrate(25), 120); }
    if (gatesOpen(lv, r.state) !== openBefore) this.audio.play('vanne');
    this.refreshHud();
    if (s.solved) this.win();
  }

  private win(): void {
    const s = this.session;
    if (!s) return;
    this.queue = [];
    const def = s.def;
    const res = recordWin(this.save, def.id, s.moves, s.pushes, def.optimal.length, s.hints);
    this.persist();
    this.winTimer = window.setTimeout(() => {
      const n = this.renderer.cheer();
      this.audio.play('victoire');
      this.vibrate(40);
      this.winTimer = window.setTimeout(() => {
        if (this.session !== s) return;
        this.audio.play('tampon');
        this.vibrate(60);
        this.renderer.bump();
        tamponner($('#jeu'), def.name);
      }, delaiTampon(n));
    }, 260);
    const next = nextLevel(def.id);
    const allDone = LEVELS.every((l) => this.save.quais[l.id]);
    this.winTimer = window.setTimeout(() => {
      if (this.session !== s) return;
      retirerTampon();
      const after = () => {
        const reduit = this.save.settings.reducedMotion || matchMedia('(prefers-reduced-motion: reduce)').matches;
        showWin({
          id: def.id, world: def.world, name: def.name, moves: s.moves, pushes: s.pushes, optimal: def.optimal.length,
          stars: res.record.stars, record: res.improved, first: res.first, hints: s.hints, hasNext: !!next,
          suite: next ? { id: next.id, name: next.name, world: next.world } : undefined, reduit,
        }, {
          next: () => next && this.startLevel(next),
          replay: () => this.startLevel(def),
          list: () => this.show('quais'),
          etoile: (i) => { this.audio.play('etoile', i); this.vibrate(10 + i * 6); },
          suite: () => this.audio.play('clic'),
        });
      };
      if (allDone && !this.save.endingSeen) {
        this.save.endingSeen = true;
        this.persist();
        showEnding(totalStars(this.save), MAX_STARS, after);
      } else after();
    }, DELAI_CARTE);
  }

  private loop(now: number): void {
    const dt = Math.min(0.05, (now - this.last) / 1000);
    this.last = now;
    if (this.screen === 'jeu') {
      if (this.queue.length && !this.renderer.busy(now)) this.playOne(this.queue.shift() as Dir);
      this.renderer.frame(now, dt);
    }
    requestAnimationFrame((t) => this.loop(t));
  }

  /** Accès de test (parcours automatisé) : rejoue des pas comme un joueur. */
  debug() {
    return {
      level: () => this.session?.def.id ?? null,
      solved: () => this.session?.solved ?? false,
      moves: () => this.session?.moves ?? 0,
      queue: (dirs: string) => { for (const d of dirs) this.queue.push(d as Dir); },
      idle: () => this.queue.length === 0 && !this.renderer.busy(),
      solution: (id: string) => LEVEL_BY_ID.get(id)?.optimal ?? '',
      save: () => this.save,
      cellCenter: (cell: number) => this.renderer.cellCenter(cell),
      lit: () => this.renderer.litCount(),
      start: (id: string) => { const d = LEVEL_BY_ID.get(id); if (d) this.startLevel(d); },
    };
  }
}
