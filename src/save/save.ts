import { fnv1a } from '../core/math';
import { LEVEL_BY_ID } from '../data/levels';
import { DEFAULT_SETTINGS, SAVE_VERSION } from './schema';
import type { QuaiRecord, SaveData, SaveDataV1, Settings } from './schema';

/** Stockage clé/valeur (localStorage en jeu, mémoire en test). */
export interface KeyValueStore {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export const SAVE_KEY = 'kevcargo.save';
export const BACKUP_KEY = 'kevcargo.save.bak';

interface Envelope {
  sum: string;
  data: string;
}

export function defaultSave(): SaveData {
  return {
    version: SAVE_VERSION,
    quais: {},
    settings: { ...DEFAULT_SETTINGS },
    stats: { moves: 0, pushes: 0, undos: 0, sunk: 0 },
    introsSeen: [],
    last: null,
    endingSeen: false,
    writes: 0,
  };
}

type Migration = (raw: Record<string, unknown>) => Record<string, unknown>;

/** MIGRATIONS[n] transforme une sauvegarde vN en vN+1. */
export const MIGRATIONS: Record<number, Migration> = {
  1: (raw) => {
    const v1 = raw as unknown as SaveDataV1;
    const quais: Record<string, QuaiRecord> = {};
    for (const id of Array.isArray(v1.done) ? v1.done : []) {
      if (typeof id === 'string') quais[id] = { bestMoves: 0, bestPushes: 0, stars: 1, hints: 0 };
    }
    const off = v1.sound === false;
    return { ...defaultSave(), quais, settings: { ...DEFAULT_SETTINGS, music: off ? 0 : DEFAULT_SETTINGS.music, sfx: off ? 0 : DEFAULT_SETTINGS.sfx } };
  },
};

export function migrate(raw: Record<string, unknown>): Record<string, unknown> {
  let current = raw;
  let version = typeof current.version === 'number' ? current.version : 1;
  if (version > SAVE_VERSION) throw new Error(`Sauvegarde plus récente que le jeu (v${version})`);
  while (version < SAVE_VERSION) {
    const m = MIGRATIONS[version];
    if (!m) throw new Error(`Migration manquante depuis v${version}`);
    current = { ...m(current), version: version + 1 };
    version++;
  }
  return current;
}

const num = (v: unknown, lo: number, hi: number, fallback: number): number =>
  typeof v === 'number' && Number.isFinite(v) ? Math.min(hi, Math.max(lo, v)) : fallback;
const bool = (v: unknown, fallback: boolean): boolean => (typeof v === 'boolean' ? v : fallback);

function sanitizeSettings(raw: unknown): Settings {
  const s = (raw ?? {}) as Partial<Settings>;
  return {
    music: num(s.music, 0, 1, DEFAULT_SETTINGS.music),
    sfx: num(s.sfx, 0, 1, DEFAULT_SETTINGS.sfx),
    haptics: bool(s.haptics, DEFAULT_SETTINGS.haptics),
    reducedMotion: bool(s.reducedMotion, DEFAULT_SETTINGS.reducedMotion),
    dpad: bool(s.dpad, DEFAULT_SETTINGS.dpad),
  };
}

/** Valide chaque champ : une sauvegarde abîmée ne doit jamais faire planter le jeu. */
export function sanitize(raw: Record<string, unknown>): SaveData {
  const out = defaultSave();
  const quais = (raw.quais ?? {}) as Record<string, Partial<QuaiRecord>>;
  for (const [id, rec] of Object.entries(quais)) {
    if (!LEVEL_BY_ID.has(id) || !rec || typeof rec !== 'object') continue;
    out.quais[id] = {
      bestMoves: Math.round(num(rec.bestMoves, 0, 1e6, 0)),
      bestPushes: Math.round(num(rec.bestPushes, 0, 1e6, 0)),
      stars: Math.round(num(rec.stars, 1, 3, 1)),
      hints: Math.round(num(rec.hints, 0, 1e6, 0)),
    };
  }
  out.settings = sanitizeSettings(raw.settings);
  const st = (raw.stats ?? {}) as Partial<SaveData['stats']>;
  out.stats = {
    moves: Math.round(num(st.moves, 0, 1e12, 0)),
    pushes: Math.round(num(st.pushes, 0, 1e12, 0)),
    undos: Math.round(num(st.undos, 0, 1e12, 0)),
    sunk: Math.round(num(st.sunk, 0, 1e12, 0)),
  };
  out.introsSeen = Array.isArray(raw.introsSeen) ? (raw.introsSeen as unknown[]).filter((n): n is number => typeof n === 'number' && n >= 1 && n <= 5) : [];
  out.last = typeof raw.last === 'string' && LEVEL_BY_ID.has(raw.last) ? raw.last : null;
  out.endingSeen = raw.endingSeen === true;
  out.writes = Math.round(num(raw.writes, 0, Number.MAX_SAFE_INTEGER, 0));
  return out;
}

function decode(text: string | null): SaveData | null {
  if (!text) return null;
  try {
    const env = JSON.parse(text) as Envelope;
    if (typeof env.data !== 'string' || fnv1a(env.data) !== env.sum) return null;
    const raw = JSON.parse(env.data) as Record<string, unknown>;
    if (!raw || typeof raw !== 'object') return null;
    return sanitize(migrate(raw));
  } catch {
    return null;
  }
}

export function encode(data: SaveData): string {
  const json = JSON.stringify(data);
  return JSON.stringify({ sum: fnv1a(json), data: json } satisfies Envelope);
}

export interface LoadResult {
  data: SaveData;
  source: 'principale' | 'secours' | 'neuve';
}

/** Charge la sauvegarde principale, ou la copie de secours si la principale est abîmée. */
export function loadSave(store: KeyValueStore): LoadResult {
  const main = decode(safeGet(store, SAVE_KEY));
  if (main) return { data: main, source: 'principale' };
  const backup = decode(safeGet(store, BACKUP_KEY));
  if (backup) return { data: backup, source: 'secours' };
  return { data: defaultSave(), source: 'neuve' };
}

/** Écrit la sauvegarde ; l'ancienne version valide devient la copie de secours. */
export function writeSave(store: KeyValueStore, data: SaveData): boolean {
  try {
    data.writes++;
    const previous = safeGet(store, SAVE_KEY);
    if (previous && decode(previous)) store.setItem(BACKUP_KEY, previous);
    store.setItem(SAVE_KEY, encode(data));
    return true;
  } catch {
    return false;
  }
}

function safeGet(store: KeyValueStore, key: string): string | null {
  try {
    return store.getItem(key);
  } catch {
    return null;
  }
}

export function memoryStore(): KeyValueStore & { map: Map<string, string> } {
  const map = new Map<string, string>();
  return {
    map,
    getItem: (k) => map.get(k) ?? null,
    setItem: (k, v) => void map.set(k, v),
    removeItem: (k) => void map.delete(k),
  };
}
