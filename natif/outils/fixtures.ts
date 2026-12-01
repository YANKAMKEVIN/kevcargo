/**
 * Fixtures de conformité : le jeu web (TypeScript) est la référence exécutable.
 * Ce script en tire des cas figés (règles, solveur, chemins, indices, progression, sauvegarde)
 * que la version native Kotlin doit reproduire à l'identique, ainsi que la liste des quais de la
 * version native (les 60 quais du jeu web précédés des 10 quais d'apprentissage de « L'embauche »,
 * tous résolus ici par le solveur du jeu web).
 * Un test Vitest (`tests/unit/natif.test.ts`) vérifie que les fichiers commités sont à jour.
 *
 *   npm run natif:fixtures      # régénère natif/spec/*.json et QuaisData.kt
 */
import embauche from '../donnees/embauche.json';
import quais from '../../src/data/quais.json';
import { fnv1a, rng } from '../../src/core/math';
import { DIRS } from '../../src/core/types';
import type { Dir } from '../../src/core/types';
import type { LevelDef } from '../../src/data/levels';
import { findPath } from '../../src/game/path';
import { recordWin, starsFor } from '../../src/meta/progress';
import { defaultSave, encode, migrate, sanitize } from '../../src/save/save';
import type { SaveData } from '../../src/save/schema';
import { parseLevel } from '../../src/sim/level';
import type { Level } from '../../src/sim/level';
import { step } from '../../src/sim/rules';
import type { MoveResult } from '../../src/sim/rules';
import { initialState } from '../../src/sim/state';
import type { GameState } from '../../src/sim/state';
import { HintService } from '../../src/solver/hint';
import { deadSquares, solve } from '../../src/solver/solver';

type Json = unknown;

export interface Quai {
  id: string;
  world: number;
  rows: string[];
  optimal: string;
  pushes: number;
}

/** Les 70 quais de la version native : monde 0 (apprentissage) puis les cinq mondes du jeu web. */
export function allQuais(): Quai[] {
  const out: Quai[] = [];
  (embauche as { rows: string[] }[]).forEach((q, i) => {
    const level = parseLevel(q.rows);
    const r = solve(level, initialState(level));
    if (r.moves === null) throw new Error(`Quai d'apprentissage ${i + 1} insoluble`);
    out.push({ id: `0-${i + 1}`, world: 0, rows: q.rows, optimal: r.moves, pushes: r.pushes });
  });
  const counts = new Map<number, number>();
  for (const q of quais as { world: number; rows: string[]; optimal: string; pushes: number }[]) {
    const n = (counts.get(q.world) ?? 0) + 1;
    counts.set(q.world, n);
    out.push({ id: `${q.world}-${n}`, world: q.world, rows: q.rows, optimal: q.optimal, pushes: q.pushes });
  }
  return out;
}

const cratesText = (s: GameState): string => s.crates.map((c) => `${c.id}:${c.pos}:${c.kind[0]}`).join(',');

/** Un pas, en une ligne : « joueur|pontons|caisses|poussée », ou « x » si le pas est impossible. */
export function stepText(r: MoveResult | null): string {
  if (!r) return 'x';
  const p = r.push;
  const push = p ? `${p.id}:${p.from}:${p.to}:${p.distance}:${p.sank ? 1 : 0}` : '-';
  return `${r.state.player}|${r.state.filled}|${cratesText(r.state)}|${push}`;
}

function trace(level: Level, moves: string): string[] {
  let s = initialState(level);
  const out: string[] = [];
  for (const c of moves) {
    const r = step(level, s, c as Dir);
    out.push(stepText(r));
    if (r) s = r.state;
  }
  return out;
}

/** Marche au hasard reproductible (pas impossibles compris). */
function randomWalk(seed: number, n: number): string {
  const next = rng(seed);
  let out = '';
  for (let i = 0; i < n; i++) out += DIRS[Math.floor(next() * 4)] as Dir;
  return out;
}

function rulesFixture(all: Quai[]): Json {
  return {
    parcours: all.flatMap((q, i) => {
      const level = parseLevel(q.rows);
      const walk = randomWalk(7000 + i, 80);
      return [
        { id: q.id, moves: q.optimal, steps: trace(level, q.optimal) },
        { id: q.id, moves: walk, steps: trace(level, walk) },
      ];
    }),
  };
}

const SOLVE_LIMIT = 40_000;

function solverFixture(all: Quai[]): Json {
  return {
    limite: SOLVE_LIMIT,
    quais: all.map((q) => {
      const level = parseLevel(q.rows);
      const r = solve(level, initialState(level), { maxStates: SOLVE_LIMIT });
      return {
        id: q.id,
        moves: r.moves,
        pushes: r.pushes,
        explored: r.explored,
        truncated: r.truncated,
        dead: deadSquares(level).map((d) => (d ? '1' : '0')).join(''),
      };
    }),
  };
}

function pathsFixture(all: Quai[]): Json {
  return {
    quais: all.map((q) => {
      const level = parseLevel(q.rows);
      let s = initialState(level);
      // À mi-solution : caisses déplacées, pontons, vannes.
      for (const c of q.optimal.slice(0, Math.floor(q.optimal.length / 2))) s = (step(level, s, c as Dir) as MoveResult).state;
      const paths = (st: GameState) =>
        Array.from({ length: level.w * level.h }, (_, cell) => {
          const p = findPath(level, st, cell);
          return p === null ? 'x' : p.join('');
        });
      return { id: q.id, depart: paths(initialState(level)), milieu: paths(s), avance: Math.floor(q.optimal.length / 2) };
    }),
  };
}

function hintsFixture(all: Quai[]): Json {
  const hints = new HintService();
  return {
    quais: all.map((q) => {
      const level = parseLevel(q.rows);
      const def = { id: q.id, optimal: q.optimal, level } as unknown as LevelDef;
      const walk = randomWalk(9000 + all.indexOf(q), 6);
      const cases: Json[] = [];
      for (const moves of [q.optimal.slice(0, Math.floor(q.optimal.length / 3)), q.optimal, walk]) {
        let s = initialState(level);
        for (const c of moves) s = step(level, s, c as Dir)?.state ?? s;
        const r = hints.fromSolution(def, s);
        cases.push({ moves, suite: r === null ? null : r.join('') });
      }
      return { id: q.id, cas: cases };
    }),
  };
}

function progressFixture(): Json {
  const stars: Json[] = [];
  for (const optimal of [1, 3, 10, 14, 37, 128]) {
    for (const extra of [0, 1, 4, 5, 6, 8, 12, 20, 43, 44, 60]) stars.push([optimal + extra, optimal, starsFor(optimal + extra, optimal)]);
  }
  const save = defaultSave();
  const wins: Json[] = [];
  const plays: [string, number, number, number, number][] = [
    ['1-1', 9, 4, 3, 0], ['1-1', 3, 2, 3, 0], ['1-1', 5, 2, 3, 0], ['1-2', 14, 3, 14, 1], ['1-2', 14, 3, 14, 0],
    ['1-3', 80, 30, 36, 0], ['1-3', 50, 11, 36, 2], ['1-3', 36, 20, 36, 0], ['2-1', 12, 6, 10, 0], ['2-1', 12, 5, 10, 0],
  ];
  for (const [id, moves, pushes, optimal, hints] of plays) {
    const r = recordWin(save, id, moves, pushes, optimal, hints);
    wins.push({ id, moves, pushes, optimal, hints, record: { ...r.record }, improved: r.improved, first: r.first });
  }
  return { etoiles: stars, victoires: wins };
}

/** Enveloppe `{"sum","data"}` écrite à la main (sauvegardes anciennes ou abîmées). */
const envelope = (data: string, sum = fnv1a(data)): string => JSON.stringify({ sum, data });

function saveFixture(): Json {
  const full: SaveData = {
    ...defaultSave(),
    quais: { '1-1': { bestMoves: 3, bestPushes: 2, stars: 3, hints: 0 }, '1-2': { bestMoves: 20, bestPushes: 5, stars: 2, hints: 1 }, '3-4': { bestMoves: 61, bestPushes: 19, stars: 1, hints: 0 } },
    settings: { music: 0.25, sfx: 1, haptics: false, reducedMotion: true, dpad: true },
    stats: { moves: 1234, pushes: 321, undos: 45, sunk: 6 },
    introsSeen: [1, 2, 3],
    last: '3-5',
    endingSeen: true,
    writes: 77,
  };
  const texts: Record<string, string> = {
    neuve: encode(defaultSave()),
    complete: encode(full),
    v1: envelope(JSON.stringify({ version: 1, done: ['1-1', '1-2', 42, '9-9'], sound: false })),
    v1SansVersion: envelope(JSON.stringify({ done: ['2-3'], sound: true })),
    abimee: envelope(JSON.stringify({
      version: 2,
      quais: { '1-1': { bestMoves: -4, bestPushes: 2.6, stars: 9, hints: 'x' }, '7-7': { bestMoves: 1, bestPushes: 1, stars: 1, hints: 0 }, '1-2': null, '1-3': 5, '2-2': { stars: 2.5 } },
      settings: { music: 4, sfx: 'fort', haptics: 1, reducedMotion: true, dpad: null },
      stats: { moves: 10.5, pushes: -3, undos: 2e13, sunk: null },
      introsSeen: [-1, 1, 6, 7.5, '3', 4],
      last: '9-1',
      endingSeen: 1,
      writes: 12.4,
    })),
    champsAbsents: envelope(JSON.stringify({ version: 2 })),
    sommeFausse: envelope(JSON.stringify(defaultSave()), '00000000'),
    tropRecente: envelope(JSON.stringify({ ...defaultSave(), version: 99 })),
    pasDuJson: 'kevcargo',
    donneesNonObjet: envelope('[1,2]'),
  };
  const decode = (text: string): SaveData | null => {
    try {
      const env = JSON.parse(text) as { sum: string; data: string };
      if (typeof env.data !== 'string' || fnv1a(env.data) !== env.sum) return null;
      const raw = JSON.parse(env.data) as Record<string, unknown>;
      if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null;
      return sanitize(migrate(raw));
    } catch {
      return null;
    }
  };
  return {
    sommes: ['', 'kevcargo', 'é€😀 quai', JSON.stringify(defaultSave())].map((t) => [t, fnv1a(t)]),
    cas: Object.entries(texts).map(([nom, texte]) => ({ nom, texte, attendu: decode(texte) })),
  };
}

export function buildFixtures(): Record<string, Json> {
  const all = allQuais();
  return {
    quais: { quais: all },
    regles: rulesFixture(all),
    solveur: solverFixture(all),
    chemins: pathsFixture(all),
    indices: hintsFixture(all),
    progression: progressFixture(),
    sauvegarde: saveFixture(),
  };
}

export const serialize = (data: Json): string => `${JSON.stringify(data)}\n`;

/** Données Kotlin des quais (le domaine natif ne lit aucun fichier au démarrage). */
export function quaisKotlin(all: Quai[]): string {
  const esc = (s: string) => s.replace(/\\/g, '\\\\').replace(/\$/g, '\\$').replace(/"/g, '\\"');
  const items = all.map((q) => {
    const rows = q.rows.map((r) => `"${esc(r)}"`).join(', ');
    return `        RawQuai(${q.world}, listOf(${rows}), "${q.optimal}", ${q.pushes}),`;
  });
  return [
    'package dev.kevin.kevcargo.data.levels',
    '',
    '// Fichier généré par `npm run natif:fixtures` (natif/outils/fixtures.ts) : ne pas modifier à la main.',
    '// Quais du jeu web (src/data/quais.json) précédés des quais d\'apprentissage (natif/donnees/embauche.json).',
    '',
    '/** Un quai tel que le générateur l\'a produit : monde, grille, solution optimale du solveur, poussées. */',
    'data class RawQuai(',
    '    val world: Int,',
    '    val rows: List<String>,',
    '    val optimal: String,',
    '    val pushes: Int,',
    ')',
    '',
    '@Suppress("MaxLineLength", "LargeClass")',
    'internal object QuaisData {',
    '    val ALL: List<RawQuai> =',
    '        listOf(',
    ...items,
    '        )',
    '}',
    '',
  ].join('\n');
}

export const QUAIS_KT = 'natif/core/src/commonMain/kotlin/dev/kevin/kevcargo/data/levels/QuaisData.kt';
