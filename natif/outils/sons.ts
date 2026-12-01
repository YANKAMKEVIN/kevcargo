/**
 * Banque de sons de la version native, rendue hors ligne depuis le synthé du jeu web (src/audio/audio.ts) :
 * mêmes pas, mêmes poussées, mêmes lanternes, même nappe de port la nuit.
 * L'appli native joue ces fichiers avec les lecteurs du système (SoundPool, AVAudioPlayer) : aucune
 * synthèse en direct, donc aucun coût processeur pendant la partie.
 *
 *   npm run natif:sons      # régénère natif/composeApp/src/commonMain/composeResources/files/sons/*.wav (déterministe)
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { OfflineAudioContext } from 'node-web-audio-api';
import { AudioEngine, type Sfx } from '../../src/audio/audio';
import { rng } from '../../src/core/math';

const RATE = 44100;
const MUSIC_RATE = 22050;
const OUT = new URL('../composeApp/src/commonMain/composeResources/files/sons/', import.meta.url);

type Wave = 'sine' | 'triangle' | 'square' | 'sawtooth';

/** Les rouages privés du synthé web, branchés ici sur un contexte hors ligne. */
interface Internals {
  ctx: unknown;
  sfxGain: unknown;
  musicGain: unknown;
  noise: unknown;
  tone(freq: number, dur: number, type: Wave, vol: number, when?: number, out?: unknown, glide?: number): void;
  hiss(dur: number, freq: number, q: number, vol: number, when?: number, sweepTo?: number, out?: unknown): void;
}

function rig(seconds: number, rate: number): { a: AudioEngine; i: Internals; ctx: OfflineAudioContext } {
  const ctx = new OfflineAudioContext(1, Math.ceil(seconds * rate), rate);
  const a = new AudioEngine();
  const i = a as unknown as Internals;
  const sfxGain = ctx.createGain();
  sfxGain.gain.value = 1;
  sfxGain.connect(ctx.destination);
  const musicGain = ctx.createGain();
  musicGain.gain.value = 1;
  musicGain.connect(ctx.destination);
  const noise = ctx.createBuffer(1, rate, rate);
  const d = noise.getChannelData(0);
  const r = rng(42);
  for (let k = 0; k < rate; k++) d[k] = r() * 2 - 1;
  Object.assign(i, { ctx, sfxGain, musicGain, noise });
  return { a, i, ctx };
}

function wav(samples: Float32Array, rate: number): Buffer {
  const buf = Buffer.alloc(44 + samples.length * 2);
  buf.write('RIFF', 0);
  buf.writeUInt32LE(36 + samples.length * 2, 4);
  buf.write('WAVEfmt ', 8);
  buf.writeUInt32LE(16, 16);
  buf.writeUInt16LE(1, 20);
  buf.writeUInt16LE(1, 22);
  buf.writeUInt32LE(rate, 24);
  buf.writeUInt32LE(rate * 2, 28);
  buf.writeUInt16LE(2, 32);
  buf.writeUInt16LE(16, 34);
  buf.write('data', 36);
  buf.writeUInt32LE(samples.length * 2, 40);
  samples.forEach((v, k) => buf.writeInt16LE(Math.round(Math.max(-1, Math.min(1, v)) * 32767), 44 + k * 2));
  return buf;
}

/** Retire le silence final (seuil -66 dB) pour des fichiers courts. */
function trim(s: Float32Array): Float32Array {
  let end = s.length;
  while (end > 1 && Math.abs(s[end - 1] ?? 0) < 0.0005) end--;
  return s.slice(0, Math.min(s.length, end + Math.round(RATE * 0.01)));
}

function seedOf(name: string): number {
  return [...name].reduce((h, c) => (h * 31 + c.charCodeAt(0)) >>> 0, 7);
}

async function render(name: string, seconds: number, play: (a: AudioEngine, i: Internals) => void): Promise<void> {
  const real = Math.random;
  Math.random = rng(seedOf(name));
  try {
    const { a, i, ctx } = rig(seconds, RATE);
    play(a, i);
    const out = await ctx.startRendering();
    writeFileSync(new URL(`${name}.wav`, OUT), wav(trim(out.getChannelData(0)), RATE));
  } finally {
    Math.random = real;
  }
}

/**
 * Musique : la nappe générative du jeu web (gamme du Quai des Lanternes), 64 temps de 520 ms (33 s),
 * bouclée sans couture : la résonance de la fin revient au début.
 */
async function music(): Promise<void> {
  const real = Math.random;
  Math.random = rng(2026);
  const beatS = 0.52;
  const beats = 64;
  const tailS = 5;
  const loopLen = Math.round(beats * beatS * MUSIC_RATE);
  const scale = [220, 247, 277, 330, 370, 440, 494];
  try {
    const { i, ctx } = rig(beats * beatS + tailS, MUSIC_RATE);
    for (let b = 0; b < beats; b++) {
      const when = b * beatS + 0.002;
      if (b % 8 === 0) {
        const root = scale[(b / 8) % 2 === 0 ? 0 : 3] ?? 220;
        for (const m of [1, 1.5, 2]) i.tone((root * m) / 2, 4.2, 'sine', 0.05, when, i.musicGain);
        i.hiss(3.5, 500, 0.6, 0.05, when, 250, i.musicGain);
      }
      if (Math.random() < 0.55) {
        const n = scale[Math.floor(Math.random() * scale.length)] ?? 440;
        i.tone(n * (Math.random() < 0.3 ? 2 : 1), 1.1, 'triangle', 0.045, when + Math.random() * 0.1, i.musicGain);
      }
    }
    const out = (await ctx.startRendering()).getChannelData(0);
    const loop = out.slice(0, loopLen);
    for (let k = 0; loopLen + k < out.length; k++) loop[k] = (loop[k] ?? 0) + (out[loopLen + k] ?? 0);
    // La nappe est douce : on la remonte pour que le curseur de musique ait de la marge.
    let peak = 0;
    for (const v of loop) peak = Math.max(peak, Math.abs(v));
    const gain = peak > 0 ? 0.5 / peak : 1;
    writeFileSync(new URL('musique.wav', OUT), wav(loop.map((v) => v * gain), MUSIC_RATE));
  } finally {
    Math.random = real;
  }
}

/** Nombre de notes de lanterne (la gamme monte au fil des lanternes allumées). */
export const LANTERN_NOTES = 5;

const WEB: [string, number, Sfx, number][] = [
  ['pas', 0.2, 'pas', 0],
  ['pousse', 0.4, 'pousse', 0],
  ['glisse', 0.6, 'glisse', 2],
  ['plouf', 0.8, 'plouf', 0],
  ['vanne', 0.6, 'vanne', 0],
  ['victoire', 1.6, 'victoire', 0],
  ['annule', 0.3, 'annule', 0],
  ['bloque', 0.3, 'bloque', 0],
  ['clic', 0.2, 'clic', 0],
];

async function main(): Promise<void> {
  mkdirSync(OUT, { recursive: true });
  for (const [name, seconds, sfx, arg] of WEB) await render(name, seconds, (a) => a.play(sfx, arg));
  for (let k = 0; k < LANTERN_NOTES; k++) await render(`lanterne_${k}`, 0.9, (a) => a.play('lanterne', k));
  // Sons propres à la version native, bâtis avec les mêmes briques (tone, hiss).
  for (let k = 0; k < 3; k++) {
    await render(`etoile_${k}`, 0.8, (_, i) => {
      const f = [784, 988, 1319][k] ?? 784;
      i.tone(f, 0.5, 'triangle', 0.2);
      i.tone(f * 2, 0.35, 'sine', 0.07, 0.03);
    });
  }
  await render('impasse', 0.7, (_, i) => {
    i.tone(196, 0.22, 'triangle', 0.22);
    i.tone(147, 0.4, 'triangle', 0.22, 0.16);
  });
  await render('depart', 2.6, (_, i) => {
    // Corne de brume du cargo qui largue les amarres : deux longues notes graves, souffle de vapeur.
    for (const [f, when] of [[98, 0], [123, 1.05]] as const) {
      i.tone(f, 1.1, 'sawtooth', 0.16, when);
      i.tone(f * 1.5, 1.1, 'sine', 0.1, when);
      i.tone(f * 2, 1, 'triangle', 0.05, when);
    }
    i.hiss(2.2, 700, 0.7, 0.06, 0, 300);
  });
  await render('rituel', 1.4, (_, i) => {
    // La lanterne du port s'allume : une petite montée, puis un accord qui tient.
    [523, 659, 784, 1047].forEach((f, k) => i.tone(f, 0.9, 'sine', 0.16, k * 0.08));
    i.hiss(0.5, 2600, 2, 0.05, 0, 5200);
  });
  await music();
  console.log('sons rendus dans composeApp/src/commonMain/composeResources/files/sons');
}

void main();
