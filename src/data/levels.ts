import raw from './quais.json';
import { parseLevel } from '../sim/level';
import type { Level } from '../sim/level';
import { WORLDS } from './worlds';

interface RawQuai {
  world: number;
  rows: string[];
  optimal: string;
  pushes: number;
  hand: boolean;
}

export interface LevelDef {
  /** Identifiant stable « monde-numéro », ex. « 2-7 ». */
  readonly id: string;
  readonly world: number;
  /** Numéro dans le monde, à partir de 1. */
  readonly index: number;
  readonly name: string;
  readonly rows: readonly string[];
  /** Solution optimale (en pas) trouvée par le solveur. */
  readonly optimal: string;
  readonly optimalPushes: number;
  readonly level: Level;
}

function build(): LevelDef[] {
  const out: LevelDef[] = [];
  for (const w of WORLDS) {
    const quais = (raw as RawQuai[]).filter((q) => q.world === w.id);
    quais.forEach((q, i) => {
      out.push({
        id: `${w.id}-${i + 1}`,
        world: w.id,
        index: i + 1,
        name: w.names[i] ?? `Quai ${i + 1}`,
        rows: q.rows,
        optimal: q.optimal,
        optimalPushes: q.pushes,
        level: parseLevel(q.rows),
      });
    });
  }
  return out;
}

export const LEVELS: readonly LevelDef[] = build();
export const LEVEL_BY_ID = new Map(LEVELS.map((l) => [l.id, l]));

export function levelsOfWorld(world: number): LevelDef[] {
  return LEVELS.filter((l) => l.world === world);
}

export function nextLevel(id: string): LevelDef | undefined {
  const i = LEVELS.findIndex((l) => l.id === id);
  return i >= 0 ? LEVELS[i + 1] : undefined;
}
