import { describe, expect, it } from 'vitest';
import { CASCADE_PAS, DELAI_CARTE, DELAI_TAMPON_MAX, FRAPPE_MS, delaiTampon, frappe, ordreCascade } from '../../src/render/tampon';

describe('fin de quai', () => {
  it('allume les lanternes de gauche à droite, puis de haut en bas', () => {
    expect(ordreCascade([{ x: 5, y: 1 }, { x: 1, y: 4 }, { x: 1, y: 2 }, { x: 3, y: 0 }])).toEqual([2, 1, 3, 0]);
    expect(ordreCascade([])).toEqual([]);
  });

  it('le tampon claque après la dernière lanterne, sans faire attendre', () => {
    expect(delaiTampon(1)).toBe(260);
    expect(delaiTampon(3)).toBe(260 + 2 * CASCADE_PAS);
    expect(delaiTampon(20)).toBe(DELAI_TAMPON_MAX);
    // La carte arrive après la frappe, et la fête tient sous les 2 s.
    expect(DELAI_TAMPON_MAX + FRAPPE_MS).toBeLessThan(DELAI_CARTE);
    expect(DELAI_CARTE).toBeLessThanOrEqual(2000);
  });

  it('le tampon tombe de haut, écrase puis se pose', () => {
    expect(frappe(0)).toBeCloseTo(2.4);
    expect(frappe(FRAPPE_MS * 0.55)).toBeCloseTo(0.92);
    expect(frappe(FRAPPE_MS)).toBe(1);
    expect(frappe(-10)).toBeCloseTo(2.4);
    let prev = Infinity;
    for (let t = 0; t <= FRAPPE_MS * 0.55; t += 10) { expect(frappe(t)).toBeLessThanOrEqual(prev); prev = frappe(t); }
  });
});
