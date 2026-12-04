/**
 * Parcours complet de l'appli Android de KEVCARGO sur un vrai Android (émulateur de la CI ou
 * téléphone branché en USB) : installation, démarrage, polices embarquées, pont natif, écrans au
 * doigt, premier quai résolu en glissant le doigt sur le plateau (solution vérifiée par le
 * solveur), bouton retour (fenêtres, quai, quais, port, titre), arrière-plan (progression
 * enregistrée), paysage, cadence d'images, puis sortie de l'appli.
 *
 * Lancer : npm run mobile:test -- [chemin/vers/app.apk]
 * (APK de debug par défaut : il autorise l'inspection de la WebView par adb)
 */
import { back, check, diag, finish, homeAndBack, inForeground, launch, measureFps, MIN_FPS, rotate, screenPoint, sh, shot, sleep, tapOn, until, VERSION } from './android-kit.mjs';

const APK = process.argv[2] || 'android/app/build/outputs/apk/debug/app-debug.apk';
const etat = (page) => page.evaluate(() => ({ ecran: document.body.dataset.ecran, fenetre: document.getElementById('modal').classList.contains('ouvert') }));

/** Bouton retour, puis attente de l'écran attendu (et de la fenêtre fermée). */
async function retourVers(page, ecran, libelle) {
  await back();
  const ok = await until(page, libelle, (e) => document.body.dataset.ecran === e && !document.querySelector('#modal.ouvert'), 8000, ecran);
  if (ok) check(true, libelle);
  else await diag(libelle);
}

/** Glissé réel du doigt sur le plateau, dans une direction. */
async function glisser(page, dir) {
  const r = await page.evaluate(() => { const b = document.getElementById('plateau').getBoundingClientRect(); return { x: b.left + b.width / 2, y: b.top + b.height / 2 }; });
  const d = { U: [0, -80], D: [0, 80], L: [-80, 0], R: [80, 0] }[dir];
  const a = await screenPoint(page, r.x, r.y);
  const b = await screenPoint(page, r.x + d[0], r.y + d[1]);
  await sh(`input swipe ${a.x} ${a.y} ${b.x} ${b.y} 120`);
}

/** Résout le quai ouvert au doigt, pas à pas ; recommence le quai si un glissé s'est perdu. */
async function resoudre(page) {
  const id = await page.evaluate(() => window.__kevcargo.level());
  const sol = await page.evaluate((i) => window.__kevcargo.solution(i), id);
  for (let essai = 0; essai < 3 && !(await page.evaluate(() => window.__kevcargo.solved())); essai++) {
    if (essai > 0) { await tapOn(page, '#btn-recommencer'); await sleep(800); }
    for (const [n, dir] of [...sol].entries()) {
      await glisser(page, dir);
      const ok = await page.waitForFunction((k) => window.__kevcargo.moves() >= k && window.__kevcargo.idle(), n + 1, { timeout: 4000 }).then(() => true, () => false);
      if (!ok) { console.log(`      glissé ${n + 1} (${dir}) perdu : on recommence le quai`); break; }
    }
    await sleep(500);
  }
  return page.evaluate(() => window.__kevcargo.solved());
}

let error = null;
try {
  const t0 = Date.now();
  const page = await launch(APK);
  await until(page, 'le jeu démarre', () => !!window.__kevcargo && document.body.dataset.ecran === 'titre' && !!document.querySelector('#btn-jouer'), 60000);
  check(true, `appli ouverte et écran titre affiché en ${((Date.now() - t0) / 1000).toFixed(1)} s`);
  // Charge les polices depuis les fichiers de l'appli (elles ne sont lues qu'à leur premier usage).
  await page.evaluate(() => Promise.all(['400 20px "Saira Stencil One"', '700 20px "IBM Plex Mono"', '700 20px Nunito'].map((f) => document.fonts.load(f))).then(() => document.fonts.ready)).catch(() => {});
  check(
    await page.evaluate(() => ['Saira Stencil One', 'IBM Plex Mono', 'Nunito'].every((n) => [...document.fonts].some((f) => f.family.replace(/"/g, '') === n && f.status === 'loaded'))),
    'polices embarquées chargées (hors ligne)',
  );
  check(await page.evaluate(() => window.Capacitor?.isNativePlatform() && document.documentElement.classList.contains('natif')), 'pont natif Capacitor actif');
  check((await sh('logcat -d -s Capacitor/Console:*')).includes(`KEVCARGO natif prêt v${VERSION}`), `plugin App branché (journal : « natif prêt v${VERSION} »)`);
  await sleep(1500);
  check(await page.evaluate(() => !navigator.serviceWorker?.controller), "pas de service worker dans l'appli (fichiers déjà embarqués)");
  check(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), 'portrait : aucun débordement horizontal');
  await shot('1-titre');

  // Réglages au doigt : la fenêtre se referme au retour, le titre reste.
  await tapOn(page, '#btn-reglages');
  await until(page, 'réglages au toucher', () => !!document.querySelector('#reglages-titre'));
  await retourVers(page, 'titre', 'retour sur les réglages : ils se referment, le titre reste');

  // Quais du port puis liste des quais au doigt ; le retour remonte écran par écran.
  await tapOn(page, '#btn-quais');
  await until(page, 'quais du port au toucher', () => document.body.dataset.ecran === 'mondes');
  await tapOn(page, '[data-carte="1"]');
  await until(page, 'liste des quais du premier monde', () => document.body.dataset.ecran === 'quais');
  await shot('2-quais');
  await retourVers(page, 'mondes', 'retour depuis la liste des quais : quais du port');
  await retourVers(page, 'titre', 'retour depuis les quais du port : titre');

  // Premier quai : la leçon se referme au retour, puis le quai est résolu au doigt.
  await tapOn(page, '#btn-jouer');
  await until(page, 'premier quai et sa leçon', () => document.body.dataset.ecran === 'jeu' && !!document.querySelector('#intro-titre'), 15000);
  await retourVers(page, 'jeu', 'retour sur la leçon : elle se referme, le quai reste');
  const id = await page.evaluate(() => window.__kevcargo.level());
  check(await resoudre(page), `quai ${id} résolu en glissant le doigt sur le plateau`);
  await until(page, 'fenêtre du quai réussi', () => !!document.querySelector('#victoire-titre'), 8000);
  check(!!(await page.evaluate((i) => window.__kevcargo.save().quais[i], id)), 'quai réussi enregistré');
  await shot('3-reussi');
  await retourVers(page, 'jeu', 'retour sur la fenêtre de réussite : elle se referme');

  // Deuxième quai ouvert au doigt : cadence, arrière-plan, paysage.
  await retourVers(page, 'quais', 'retour dans un quai : liste des quais');
  const quai2 = await page.evaluate(() => document.querySelectorAll('[data-quai]')[1].dataset.quai);
  await tapOn(page, `[data-quai="${quai2}"]`);
  await until(page, 'deuxième quai', (prev) => document.body.dataset.ecran === 'jeu' && window.__kevcargo.level() !== prev, 15000, id);
  const id2 = await page.evaluate(() => window.__kevcargo.level());
  await glisser(page, (await page.evaluate((i) => window.__kevcargo.solution(i), id2))[0]);
  await sleep(800);
  check((await page.evaluate(() => window.__kevcargo.moves())) >= 1, `un pas au doigt dans le quai ${id2}`);
  const fps = await measureFps(page);
  check(fps >= MIN_FPS, `cadence dans un quai : ${fps.toFixed(0)} images/s (minimum ${MIN_FPS} sur l'émulateur sans carte graphique)`);

  // Arrière-plan (bouton accueil) : progression enregistrée, quai toujours ouvert au retour.
  const cle = 'kevcargo.save';
  await page.evaluate((k) => localStorage.removeItem(k), cle);
  await homeAndBack();
  await sleep(1500);
  const sauve = await page.evaluate((k) => !!localStorage.getItem(k), cle);
  if (!check(sauve && (await etat(page)).ecran === 'jeu', `après un passage en arrière-plan : progression enregistrée (${sauve}), quai toujours ouvert`)) await diag('après accueil');

  // Paysage (téléphone tenu à l'horizontale) : plateau entier, commandes visibles.
  await rotate(page, 1);
  const land = await page.evaluate(() => {
    const inside = (sel) => { const b = document.querySelector(sel)?.getBoundingClientRect(); return !!b && b.width > 0 && b.left >= -1 && b.right <= innerWidth + 1 && b.top >= -1 && b.bottom <= innerHeight + 1; };
    return { w: innerWidth, h: innerHeight, landscape: innerWidth > innerHeight, overflow: document.documentElement.scrollWidth > innerWidth + 1, plateau: inside('#plateau'), retour: inside('#btn-retour-jeu'), annuler: inside('#btn-annuler') };
  });
  check(land.landscape && !land.overflow && land.plateau && land.retour && land.annuler, `paysage : plateau entier et commandes visibles (${JSON.stringify(land)})`);
  await shot('4-paysage');
  await rotate(page, 0);

  // Le retour remonte jusqu'au titre et quitte l'appli.
  await retourVers(page, 'quais', 'retour dans un quai : liste des quais');
  await retourVers(page, 'mondes', 'retour depuis la liste des quais : quais du port');
  await retourVers(page, 'titre', 'retour depuis les quais du port : titre');
  await sleep(800);
  await back();
  await sleep(2500);
  if (!check(!(await inForeground()), "retour depuis le titre : l'appli se ferme")) await diag('retour au titre');
} catch (e) {
  error = e;
  if (/closed/.test(String(e))) {
    await diag('page de la WebView fermée').catch(() => {});
    console.log((await sh('logcat -d -v time').catch(() => '')).split('\n').filter((l) => /chromium|WebView|renderer|lowmem|lmkd|kill|crash|SIGSEGV|OOM/i.test(l)).slice(-40).map((l) => '      | ' + l.trim()).join('\n'));
  }
}
await finish(error);
