import { LEVELS, levelsOfWorld } from '../data/levels';
import type { LevelDef } from '../data/levels';
import { WORLDS } from '../data/worlds';
import type { QuaiRecord, SaveData } from '../save/schema';

/** Nombre de quais à finir dans un monde pour ouvrir le suivant. */
export const WORLD_UNLOCK = 8;
/** Quais ouverts d'avance au-delà du dernier réussi. */
export const LOOKAHEAD = 3;

export function starsFor(moves: number, optimal: number): number {
  if (moves <= optimal) return 3;
  if (moves <= Math.ceil(optimal * 1.3) + 4) return 2;
  return 1;
}

export function completedIn(save: SaveData, world: number): number {
  return levelsOfWorld(world).filter((l) => save.quais[l.id]).length;
}

export function worldUnlocked(save: SaveData, world: number): boolean {
  if (world <= 1) return true;
  return worldUnlocked(save, world - 1) && completedIn(save, world - 1) >= WORLD_UNLOCK;
}

export function levelUnlocked(save: SaveData, def: LevelDef): boolean {
  if (!worldUnlocked(save, def.world)) return false;
  if (save.quais[def.id]) return true;
  const list = levelsOfWorld(def.world);
  const done = list.filter((l) => save.quais[l.id]).length;
  return def.index <= done + LOOKAHEAD;
}

export function totalStars(save: SaveData): number {
  return Object.values(save.quais).reduce((s, r) => s + r.stars, 0);
}

export const MAX_STARS = LEVELS.length * 3;

/** Enregistre une réussite ; retourne le record mis à jour et s'il s'agit d'un nouveau record. */
export function recordWin(save: SaveData, id: string, moves: number, pushes: number, optimal: number, hints: number): { record: QuaiRecord; improved: boolean; first: boolean } {
  const prev = save.quais[id];
  const stars = hints > 0 ? Math.min(2, starsFor(moves, optimal)) : starsFor(moves, optimal);
  if (!prev) {
    const record = { bestMoves: moves, bestPushes: pushes, stars, hints };
    save.quais[id] = record;
    return { record, improved: true, first: true };
  }
  const better = moves < prev.bestMoves || prev.bestMoves === 0;
  const record: QuaiRecord = {
    bestMoves: better ? moves : prev.bestMoves,
    bestPushes: prev.bestPushes === 0 ? pushes : Math.min(prev.bestPushes, pushes),
    stars: Math.max(prev.stars, stars),
    hints: better ? hints : prev.hints,
  };
  save.quais[id] = record;
  return { record, improved: better || stars > prev.stars, first: false };
}

/** Prochain quai conseillé : le premier ouvert et pas encore réussi. */
export function suggested(save: SaveData): LevelDef {
  for (const w of WORLDS) {
    if (!worldUnlocked(save, w.id)) break;
    const l = levelsOfWorld(w.id).find((d) => !save.quais[d.id] && levelUnlocked(save, d));
    if (l) return l;
  }
  return LEVELS[0] as LevelDef;
}
