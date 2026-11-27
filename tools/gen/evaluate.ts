import { parseLevel } from '../../src/sim/level';
import { step } from '../../src/sim/rules';
import { initialState } from '../../src/sim/state';
import { solve } from '../../src/solver/solver';
import type { Dir } from '../../src/core/types';
import type { Mechanic } from './carve';

export interface Metrics {
  rows: string[];
  moves: string;
  pushes: number;
  switches: number;
  slides: number;
  sinks: number;
  gatePasses: number;
  explored: number;
  score: number;
}

function solvable(rows: string[], maxStates: number): { moves: string | null; truncated: boolean } {
  try {
    const lv = parseLevel(rows);
    const r = solve(lv, initialState(lv), { maxStates });
    return { moves: r.moves, truncated: r.truncated };
  } catch {
    return { moves: null, truncated: false };
  }
}

export function evaluate(rows: string[], mechanics: readonly Mechanic[], maxStates: number): Metrics | null {
  const level = parseLevel(rows);
  const res = solve(level, initialState(level), { maxStates });
  if (!res.moves) return null;
  let s = initialState(level);
  let last = -1;
  let switches = 0;
  let slides = 0;
  let sinks = 0;
  let gatePasses = 0;
  for (const c of res.moves) {
    const r = step(level, s, c as Dir);
    if (!r) return null;
    if (r.push) {
      if (r.push.id !== last) switches++;
      last = r.push.id;
      if (r.push.kind === 'glace' && r.push.distance >= 2) slides++;
      if (r.push.sank) sinks++;
    }
    if (level.gate[r.to] || (r.push && level.gate[r.push.to])) gatePasses++;
    s = r.state;
  }
  const mech = new Set(mechanics);
  // Nécessité : chaque mécanique du quai doit vraiment servir.
  if (mech.has('eau')) {
    if (sinks === 0) return null;
    const v = solvable(rows.map((r) => r.replace(/~/g, '#')), maxStates);
    if (v.moves !== null || v.truncated) return null;
  }
  if (mech.has('vanne')) {
    if (gatePasses === 0) return null;
    const v = solvable(rows.map((r) => r.replace(/\|/g, '#')), maxStates);
    if (v.moves !== null || v.truncated) return null;
  }
  if (mech.has('glace')) {
    if (slides === 0) return null;
    const v = solvable(rows.map((r) => r.replace(/i/g, '$')), maxStates);
    if (v.moves !== null && v.moves.length <= res.moves.length) return null;
  }
  const score = res.pushes * 2 + switches * 4 + Math.log2(res.explored) * 3 + res.moves.length * 0.2;
  return { rows, moves: res.moves, pushes: res.pushes, switches, slides, sinks, gatePasses, explored: res.explored, score };
}
