import { describe, expect, it } from 'vitest';
import { bloom, dawnLift, edgeFade, falloff, nightDepth, veilAt } from '../../src/render/lighting';

describe('la nuit sur le quai', () => {
  it('la nuit s’épaissit jusqu’aux Écluses puis l’aube approche au Phare', () => {
    const d = [1, 2, 3, 4, 5].map(nightDepth);
    expect(d[0]).toBeLessThan(d[1] as number);
    expect(d[1]).toBeLessThan(d[2] as number);
    expect(d[2]).toBeLessThan(d[3] as number);
    expect(d[4]).toBeLessThan(d[3] as number);
    for (const v of d) { expect(v).toBeGreaterThan(0.2); expect(v).toBeLessThan(0.8); }
    expect(nightDepth(0)).toBe(nightDepth(1));
    expect(nightDepth(9)).toBe(nightDepth(5));
  });
  it('une lanterne qui s’allume jaillit, dépasse puis se pose', () => {
    expect(bloom(0)).toBe(0);
    expect(bloom(220)).toBeCloseTo(1.35, 2);
    expect(bloom(120)).toBeGreaterThan(0.8);
    expect(bloom(2000)).toBeCloseTo(1, 3);
    expect(bloom(400)).toBeGreaterThan(bloom(900));
    expect(bloom(0, true)).toBe(1);
  });
  it('à la victoire le voile se lève comme une aube', () => {
    expect(dawnLift(0)).toBe(1);
    expect(dawnLift(700)).toBeGreaterThan(0.3);
    expect(dawnLift(700)).toBeLessThan(0.9);
    expect(dawnLift(1400)).toBeCloseTo(0.15, 5);
    expect(dawnLift(5000)).toBeCloseTo(0.15, 5);
  });
});

describe('le voile percé de lumières', () => {
  it('une lumière perce fort au centre et s’éteint à son bord', () => {
    expect(falloff(0)).toBe(1);
    expect(falloff(0.55)).toBeCloseTo(0.6, 5);
    expect(falloff(1)).toBe(0);
    expect(falloff(2)).toBe(0);
    expect(falloff(0.3)).toBeGreaterThan(falloff(0.8));
  });
  it('le voile est plein au centre et nul aux bords (aucune arête visible)', () => {
    expect(edgeFade(200, 400, 400, 800)).toBe(1);
    expect(edgeFade(0, 400, 400, 800)).toBe(0);
    expect(edgeFade(0, 0, 400, 800)).toBe(0);
    expect(edgeFade(30, 400, 400, 800)).toBeLessThan(0.5);
  });
  it('sous une lanterne la nuit s’ouvre, loin d’elle elle reste entière', () => {
    const lights = [{ x: 200, y: 400, r: 100, power: 1, warmth: 1 }];
    expect(veilAt(200, 400, 400, 800, 0.6, lights)).toBe(0);
    expect(veilAt(200, 470, 400, 800, 0.6, lights)).toBeGreaterThan(0);
    expect(veilAt(200, 470, 400, 800, 0.6, lights)).toBeLessThan(0.6);
    expect(veilAt(200, 300 - 50, 400, 800, 0.6, lights)).toBeCloseTo(0.6, 5);
    expect(veilAt(200, 400, 400, 800, 0.6, [])).toBeCloseTo(0.6, 5);
  });
});
