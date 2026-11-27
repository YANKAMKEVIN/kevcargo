import type { LevelDef } from '../data/levels';
import type { QuaiRecord } from '../save/schema';
import { $ } from './dom';

export function hudLevel(def: LevelDef, rec: QuaiRecord | undefined): void {
  $('#hud-titre').textContent = `${def.world}-${def.index} · ${def.name}`;
  $('#hud-record').textContent = rec ? `Record ${rec.bestMoves} · ★${rec.stars}` : `Objectif ${def.optimal.length} pas`;
}

export function hudCounters(moves: number, pushes: number, covered: number, goals: number, canUndo: boolean): void {
  $('#hud-pas').textContent = String(moves);
  $('#hud-poussees').textContent = String(pushes);
  $('#hud-lanternes').textContent = `${covered}/${goals}`;
  ($('#btn-annuler') as HTMLButtonElement).disabled = !canUndo;
  ($('#btn-recommencer') as HTMLButtonElement).disabled = !canUndo;
}
