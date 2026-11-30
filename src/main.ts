import '@fontsource/fraunces/600.css';
import '@fontsource/fraunces/800.css';
import '@fontsource/nunito/400.css';
import '@fontsource/nunito/700.css';
import '@fontsource/nunito/800.css';
import './ui/styles.css';
import { App } from './game/app';
import type { KeyValueStore } from './save/save';
import { memoryStore } from './save/save';
import { initNatif, isNative } from './native/natif';

function storage(): KeyValueStore {
  try {
    const k = '__kevcargo_test__';
    localStorage.setItem(k, '1');
    localStorage.removeItem(k);
    return localStorage;
  } catch {
    return memoryStore();
  }
}

const app = new App(storage());
(window as unknown as { __kevcargo: ReturnType<App['debug']> }).__kevcargo = app.debug();

initNatif(app);

// Dans l'appli Android, les fichiers sont déjà embarqués : pas de service worker.
if ('serviceWorker' in navigator && import.meta.env.PROD && !isNative()) {
  window.addEventListener('load', () => void navigator.serviceWorker.register('./sw.js').catch(() => undefined));
}
