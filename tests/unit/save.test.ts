import { describe, expect, it } from 'vitest';
import { fnv1a } from '../../src/core/math';
import { BACKUP_KEY, SAVE_KEY, defaultSave, encode, loadSave, memoryStore, migrate, sanitize, writeSave } from '../../src/save/save';
import { SAVE_VERSION } from '../../src/save/schema';

describe('sauvegarde', () => {
  it('aller-retour', () => {
    const st = memoryStore();
    const d = defaultSave();
    d.quais['1-1'] = { bestMoves: 12, bestPushes: 3, stars: 3, hints: 0 };
    d.settings.music = 0.2;
    expect(writeSave(st, d)).toBe(true);
    const r = loadSave(st);
    expect(r.source).toBe('principale');
    expect(r.data.quais['1-1']?.bestMoves).toBe(12);
    expect(r.data.settings.music).toBe(0.2);
  });
  it('sauvegarde neuve si rien', () => {
    expect(loadSave(memoryStore()).source).toBe('neuve');
  });
  it('bascule sur la copie de secours si la principale est abîmée', () => {
    const st = memoryStore();
    const d = defaultSave();
    d.quais['1-1'] = { bestMoves: 10, bestPushes: 2, stars: 2, hints: 0 };
    writeSave(st, d);
    d.quais['1-2'] = { bestMoves: 20, bestPushes: 4, stars: 1, hints: 0 };
    writeSave(st, d);
    st.setItem(SAVE_KEY, st.getItem(SAVE_KEY)!.replace('"sum":"', '"sum":"x'));
    const r = loadSave(st);
    expect(r.source).toBe('secours');
    expect(r.data.quais['1-1']).toBeDefined();
    expect(r.data.quais['1-2']).toBeUndefined();
  });
  it('rejette une somme de contrôle fausse et du JSON cassé', () => {
    const st = memoryStore();
    st.setItem(SAVE_KEY, '{pas du json');
    st.setItem(BACKUP_KEY, JSON.stringify({ sum: 'deadbeef', data: '{}' }));
    expect(loadSave(st).source).toBe('neuve');
  });
  it('migre un prototype v1', () => {
    const v1 = { version: 1, done: ['1-1', '1-2', 'inconnu'], sound: false };
    const json = JSON.stringify(v1);
    const st = memoryStore();
    st.setItem(SAVE_KEY, JSON.stringify({ sum: fnv1a(json), data: json }));
    const r = loadSave(st);
    expect(r.data.version).toBe(SAVE_VERSION);
    expect(Object.keys(r.data.quais).sort()).toEqual(['1-1', '1-2']);
    expect(r.data.settings.music).toBe(0);
  });
  it('refuse une sauvegarde venue du futur', () => {
    expect(() => migrate({ version: 99 })).toThrow(/plus récente/);
  });
  it('nettoie les valeurs absurdes', () => {
    const s = sanitize({ version: 2, quais: { '1-1': { bestMoves: -5, stars: 9 }, '9-9': { bestMoves: 3 } }, settings: { music: 7, sfx: 'fort' }, introsSeen: [1, 99, 'x'], last: 'nope' });
    expect(s.quais['1-1']).toEqual({ bestMoves: 0, bestPushes: 0, stars: 3, hints: 0 });
    expect(s.quais['9-9']).toBeUndefined();
    expect(s.settings.music).toBe(1);
    expect(s.settings.sfx).toBe(0.8);
    expect(s.introsSeen).toEqual([1]);
    expect(s.last).toBeNull();
  });
  it('survit à un stockage qui lève des exceptions', () => {
    const broken = { getItem: () => { throw new Error('x'); }, setItem: () => { throw new Error('plein'); }, removeItem: () => undefined };
    expect(loadSave(broken).source).toBe('neuve');
    expect(writeSave(broken, defaultSave())).toBe(false);
  });
  it('encode est stable', () => {
    const d = defaultSave();
    expect(encode(d)).toBe(encode(d));
  });
});
