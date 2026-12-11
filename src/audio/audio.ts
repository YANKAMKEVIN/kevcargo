/** Sons synthétisés (aucun fichier) : WebAudio, démarré au premier geste. */
export type Sfx = 'pas' | 'pousse' | 'glisse' | 'plouf' | 'vanne' | 'lanterne' | 'victoire' | 'annule' | 'bloque' | 'clic' | 'tampon' | 'etoile';

export class AudioEngine {
  private ctx: AudioContext | null = null;
  private sfxGain: GainNode | null = null;
  private musicGain: GainNode | null = null;
  private noise: AudioBuffer | null = null;
  private musicTimer: number | null = null;
  private world = 1;
  private sfxVol = 0.8;
  private musicVol = 0.5;
  private beat = 0;

  /** À appeler lors d'un geste utilisateur (politique d'autoplay). */
  unlock(): void {
    if (this.ctx) {
      if (this.ctx.state === 'suspended') void this.ctx.resume();
      return;
    }
    const AC = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AC) return;
    const ctx = new AC();
    this.ctx = ctx;
    this.sfxGain = ctx.createGain();
    this.sfxGain.gain.value = this.sfxVol;
    this.sfxGain.connect(ctx.destination);
    this.musicGain = ctx.createGain();
    this.musicGain.gain.value = this.musicVol * 0.35;
    this.musicGain.connect(ctx.destination);
    const len = ctx.sampleRate;
    this.noise = ctx.createBuffer(1, len, ctx.sampleRate);
    const d = this.noise.getChannelData(0);
    for (let i = 0; i < len; i++) d[i] = Math.random() * 2 - 1;
    this.startMusic();
  }

  setVolumes(sfx: number, music: number): void {
    this.sfxVol = sfx;
    this.musicVol = music;
    if (this.sfxGain) this.sfxGain.gain.value = sfx;
    if (this.musicGain) this.musicGain.gain.value = music * 0.35;
  }

  setWorld(world: number): void {
    this.world = world;
  }

  suspend(hidden: boolean): void {
    if (!this.ctx) return;
    if (hidden) void this.ctx.suspend();
    else void this.ctx.resume();
  }

  private tone(freq: number, dur: number, type: OscillatorType, vol: number, when = 0, out: AudioNode | null = this.sfxGain, glide = 0): void {
    const ctx = this.ctx;
    if (!ctx || !out) return;
    const t = ctx.currentTime + when;
    const o = ctx.createOscillator();
    const g = ctx.createGain();
    o.type = type;
    o.frequency.setValueAtTime(freq, t);
    if (glide) o.frequency.exponentialRampToValueAtTime(Math.max(20, freq * glide), t + dur);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(vol, t + 0.01);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    o.connect(g).connect(out);
    o.start(t);
    o.stop(t + dur + 0.05);
  }

  private hiss(dur: number, freq: number, q: number, vol: number, when = 0, sweepTo = 0, out: AudioNode | null = this.sfxGain): void {
    const ctx = this.ctx;
    if (!ctx || !out || !this.noise) return;
    const t = ctx.currentTime + when;
    const src = ctx.createBufferSource();
    src.buffer = this.noise;
    const f = ctx.createBiquadFilter();
    f.type = 'bandpass';
    f.frequency.setValueAtTime(freq, t);
    if (sweepTo) f.frequency.exponentialRampToValueAtTime(sweepTo, t + dur);
    f.Q.value = q;
    const g = ctx.createGain();
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(vol, t + 0.015);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    src.connect(f).connect(g).connect(out);
    src.start(t, Math.random() * 0.5);
    src.stop(t + dur + 0.05);
  }

  play(s: Sfx, arg = 0): void {
    if (!this.ctx) return;
    switch (s) {
      case 'pas': this.hiss(0.06, 1800 + Math.random() * 400, 2, 0.12); break;
      case 'pousse': this.tone(110, 0.14, 'triangle', 0.35, 0, this.sfxGain, 0.7); this.hiss(0.1, 600, 1.5, 0.2); break;
      case 'glisse': this.hiss(0.15 + arg * 0.05, 3200, 3, 0.18, 0, 1400); this.tone(1320, 0.12, 'sine', 0.06); break;
      case 'plouf': this.hiss(0.45, 900, 0.8, 0.4, 0, 200); this.tone(180, 0.3, 'sine', 0.3, 0, this.sfxGain, 0.4); break;
      case 'vanne': this.tone(220, 0.25, 'square', 0.08); this.tone(330, 0.3, 'square', 0.06, 0.06); this.hiss(0.2, 400, 4, 0.15); break;
      case 'lanterne': {
        const base = [659, 784, 880, 988, 1175][arg % 5] ?? 784;
        this.tone(base, 0.6, 'sine', 0.22);
        this.tone(base * 2, 0.4, 'sine', 0.06, 0.02);
        break;
      }
      case 'victoire': [523, 659, 784, 1047, 1319].forEach((f, i) => { this.tone(f, 0.7, 'triangle', 0.18, i * 0.09); this.tone(f / 2, 0.8, 'sine', 0.08, i * 0.09); }); break;
      case 'annule': this.tone(520, 0.08, 'sine', 0.12, 0, this.sfxGain, 0.6); break;
      case 'bloque': this.tone(90, 0.09, 'square', 0.06); break;
      // Étoile qui tombe sur la carte : tintement qui monte d'une quinte à chaque étoile.
      case 'etoile': { const f = [784, 1047, 1319][arg] ?? 1319; this.tone(f, 0.35, 'triangle', 0.16); this.tone(f * 1.5, 0.25, 'sine', 0.05, 0.03); break; }
      case 'clic': this.tone(880, 0.05, 'triangle', 0.1); break;
      // Tampon du port : coup sourd du bois sur le papier, puis le claquement de l'encre.
      case 'tampon': this.tone(70, 0.22, 'square', 0.22, 0, this.sfxGain, 0.5); this.hiss(0.12, 700, 1.2, 0.35); this.tone(140, 0.08, 'triangle', 0.12, 0.02); break;
    }
  }

  /** Musique d'ambiance générative : nappe d'accords, notes pincées, ressac. */
  private startMusic(): void {
    if (this.musicTimer !== null) return;
    const scales: Record<number, number[]> = {
      1: [220, 247, 277, 330, 370, 440, 494],
      2: [196, 233, 262, 294, 349, 392, 466],
      3: [174, 196, 220, 262, 294, 349, 392],
      4: [185, 208, 247, 277, 330, 370, 415],
      5: [233, 262, 294, 349, 392, 466, 523],
    };
    const tick = () => {
      if (!this.ctx || this.ctx.state !== 'running') return;
      const sc = scales[this.world] ?? (scales[1] as number[]);
      const b = this.beat++;
      if (b % 8 === 0) {
        const root = sc[(b / 8) % 2 === 0 ? 0 : 3] ?? 220;
        for (const m of [1, 1.5, 2]) this.tone(root * m / 2, 4.2, 'sine', 0.05, 0, this.musicGain);
        this.hiss(3.5, 500, 0.6, 0.05, 0, 250, this.musicGain);
      }
      if (Math.random() < 0.55) {
        const n = sc[Math.floor(Math.random() * sc.length)] ?? 440;
        this.tone(n * (Math.random() < 0.3 ? 2 : 1), 1.1, 'triangle', 0.045, Math.random() * 0.1, this.musicGain);
      }
    };
    this.musicTimer = window.setInterval(tick, 520);
  }
}
