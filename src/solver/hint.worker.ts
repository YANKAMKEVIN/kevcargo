/// <reference lib="webworker" />
import { LEVEL_BY_ID } from '../data/levels';
import type { GameState } from '../sim/state';
import { solve } from './solver';

interface HintRequest { id: number; levelId: string; state: GameState }

self.onmessage = (e: MessageEvent<HintRequest>) => {
  const { id, levelId, state } = e.data;
  const def = LEVEL_BY_ID.get(levelId);
  if (!def) return;
  const r = solve(def.level, state, { maxStates: 600_000 });
  (self as unknown as Worker).postMessage({ id, moves: r.moves, truncated: r.truncated });
};
