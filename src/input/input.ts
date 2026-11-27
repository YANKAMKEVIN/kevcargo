import type { Dir } from '../core/types';

export type Action =
  | { type: 'move'; dir: Dir }
  | { type: 'tap'; x: number; y: number }
  | { type: 'undo' }
  | { type: 'restart' }
  | { type: 'hint' }
  | { type: 'back' };

const KEYS: Record<string, Action> = {
  ArrowUp: { type: 'move', dir: 'U' }, ArrowDown: { type: 'move', dir: 'D' },
  ArrowLeft: { type: 'move', dir: 'L' }, ArrowRight: { type: 'move', dir: 'R' },
  KeyW: { type: 'move', dir: 'U' }, KeyS: { type: 'move', dir: 'D' }, KeyA: { type: 'move', dir: 'L' }, KeyD: { type: 'move', dir: 'R' },
  Backspace: { type: 'undo' }, KeyZ: { type: 'undo' }, KeyU: { type: 'undo' },
  KeyR: { type: 'restart' }, KeyH: { type: 'hint' }, Escape: { type: 'back' },
};

/**
 * Clavier (flèches, WASD et ZQSD selon la disposition physique), glisser et toucher sur le plateau.
 */
export function bindInput(surface: HTMLElement, onAction: (a: Action) => void, enabled: () => boolean): () => void {
  const onKey = (e: KeyboardEvent) => {
    if (!enabled()) return;
    if ((e.target as HTMLElement | null)?.closest('input, select, textarea')) return;
    const k = e.key.toLowerCase();
    // Les codes physiques couvrent WASD (QWERTY) et ZQSD (AZERTY) d'un coup.
    const a: Action | undefined = (e.ctrlKey || e.metaKey) && k === 'z' ? { type: 'undo' } : e.ctrlKey || e.metaKey ? undefined : KEYS[e.code];
    if (!a) return;
    e.preventDefault();
    onAction(a);
  };
  let start: { x: number; y: number; id: number; t: number } | null = null;
  const onDown = (e: PointerEvent) => {
    if (!enabled()) return;
    start = { x: e.clientX, y: e.clientY, id: e.pointerId, t: performance.now() };
  };
  const onUp = (e: PointerEvent) => {
    if (!start || e.pointerId !== start.id) return;
    const dx = e.clientX - start.x;
    const dy = e.clientY - start.y;
    const dist = Math.hypot(dx, dy);
    const s = start;
    start = null;
    if (!enabled()) return;
    if (dist >= 24) {
      const dir: Dir = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 'R' : 'L') : dy > 0 ? 'D' : 'U';
      onAction({ type: 'move', dir });
    } else if (performance.now() - s.t < 600) {
      onAction({ type: 'tap', x: e.clientX, y: e.clientY });
    }
  };
  const onCancel = () => (start = null);
  window.addEventListener('keydown', onKey);
  surface.addEventListener('pointerdown', onDown);
  surface.addEventListener('pointerup', onUp);
  surface.addEventListener('pointercancel', onCancel);
  return () => {
    window.removeEventListener('keydown', onKey);
    surface.removeEventListener('pointerdown', onDown);
    surface.removeEventListener('pointerup', onUp);
    surface.removeEventListener('pointercancel', onCancel);
  };
}
