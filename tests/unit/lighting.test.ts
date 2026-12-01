import { describe, expect, it } from 'vitest';
import { bloom, dawnLift, nightDepth } from '../../src/render/lighting';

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
