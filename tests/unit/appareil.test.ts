import { describe, expect, it } from 'vitest';
import { consigneAccueil, noteTouches } from '../../src/ui/appareil';

const TOUCHES = /clavier|flèches|ZQSD|WASD|Retour arrière/i;

describe('consignes selon l’appareil', () => {
  it('au doigt, aucune touche du clavier', () => {
    expect(consigneAccueil(false)).not.toMatch(TOUCHES);
    expect(consigneAccueil(false)).toMatch(/doigt/);
    expect(noteTouches(false)).toBeNull();
  });
  it('au clavier, les touches sont rappelées', () => {
    expect(consigneAccueil(true)).toMatch(/ZQSD/);
    expect(noteTouches(true)).toMatch(/R : recommencer/);
  });
});
