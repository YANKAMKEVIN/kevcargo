import { describe, expect, it } from 'vitest';
import { flameLevel, lanternRise, RISE_MS, stride } from '../../src/render/lantern';

describe('lanternes du quai (1.3)', () => {
  it('la lanterne monte sur la caisse, dépasse un peu puis se pose', () => {
    expect(lanternRise(0)).toBe(0);
    expect(lanternRise(-50)).toBe(0);
    expect(lanternRise(RISE_MS)).toBe(1);
    expect(lanternRise(RISE_MS * 4)).toBe(1);
    const peak = Math.max(...Array.from({ length: 36 }, (_, i) => lanternRise((i / 36) * RISE_MS)));
    expect(peak).toBeGreaterThan(1);
    expect(peak).toBeLessThan(1.2);
  });

  it('mouvement réduit : la lanterne est posée tout de suite', () => {
    expect(lanternRise(0, true)).toBe(1);
  });

  it('une lanterne allumée brille toujours plus qu une éteinte', () => {
    for (let t = 0; t < 5; t += 0.13) {
      const on = flameLevel(true, t, 7);
      const off = flameLevel(false, t, 7);
      expect(on).toBeGreaterThan(0.75);
      expect(off).toBeLessThan(0.3);
      expect(off).toBeGreaterThan(0);
    }
  });

  it('Kev marche : les bottes alternent pendant le pas et se reposent à l arrivée', () => {
    expect(stride(0)).toBe(0);
    expect(stride(1)).toBe(0);
    expect(stride(0.25)).toBeCloseTo(1);
    expect(stride(0.75)).toBeCloseTo(-1);
  });
});
