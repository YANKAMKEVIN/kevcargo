export const SAVE_VERSION = 2;

export interface Settings {
  music: number;
  sfx: number;
  haptics: boolean;
  /** Animation réduite (accessibilité). */
  reducedMotion: boolean;
  /** Afficher les flèches tactiles en plus du glisser/toucher. */
  dpad: boolean;
}

/** Record d'un quai terminé. */
export interface QuaiRecord {
  /** Moins de pas pour le réussir. */
  bestMoves: number;
  /** Moins de poussées. */
  bestPushes: number;
  /** Étoiles obtenues (1 à 3). */
  stars: number;
  /** Indices utilisés lors de la meilleure partie. */
  hints: number;
}

export interface SaveData {
  version: typeof SAVE_VERSION;
  quais: Record<string, QuaiRecord>;
  settings: Settings;
  stats: { moves: number; pushes: number; undos: number; sunk: number };
  /** Mondes dont la carte d'introduction a déjà été montrée. */
  introsSeen: number[];
  /** Dernier quai ouvert (reprise). */
  last: string | null;
  endingSeen: boolean;
  writes: number;
}

/** Prototype : liste des quais terminés + son on/off. */
export interface SaveDataV1 {
  version: 1;
  done: string[];
  sound: boolean;
}

export const DEFAULT_SETTINGS: Settings = { music: 0.5, sfx: 0.8, haptics: true, reducedMotion: false, dpad: false };
