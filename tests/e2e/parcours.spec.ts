import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import './types';

const KEY: Record<string, string> = { U: 'ArrowUp', D: 'ArrowDown', L: 'ArrowLeft', R: 'ArrowRight' };

async function swipe(page: Page, dir: string): Promise<void> {
  const box = await page.locator('#plateau').boundingBox();
  if (!box) throw new Error('plateau absent');
  const cx = box.x + box.width / 2;
  const cy = box.y + box.height / 2;
  const d = { U: [0, -60], D: [0, 60], L: [-60, 0], R: [60, 0] }[dir] as [number, number];
  await page.dispatchEvent('#plateau', 'pointerdown', { clientX: cx, clientY: cy, pointerId: 1, isPrimary: true });
  await page.dispatchEvent('#plateau', 'pointerup', { clientX: cx + d[0], clientY: cy + d[1], pointerId: 1, isPrimary: true });
}

async function waitIdle(page: Page): Promise<void> {
  await page.waitForFunction(() => window.__kevcargo.idle());
}

test('parcours : titre, apprentissage, premier quai, sauvegarde', async ({ page, isMobile }) => {
  const errors: string[] = [];
  page.on('pageerror', (e) => errors.push(String(e)));
  page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  await page.goto('/');
  await expect(page.locator('.logo')).toBeVisible();
  await expect(page.locator('#btn-jouer .eti-nom')).toHaveText('Charger');
  // Le jeune docker reste visible à l'accueil, par l'ouverture de la porte.
  await expect(page.locator('.ouverture img')).toBeVisible();
  expect(await page.locator('.ouverture img').evaluate((i: HTMLImageElement) => i.complete && i.naturalWidth > 0)).toBe(true);
  // Au doigt, l'accueil ne parle pas du clavier ; à l'ordinateur, il donne les touches.
  if (isMobile) await expect(page.locator('.titre-stats')).toHaveText(/doigt/);
  else await expect(page.locator('.titre-stats')).toHaveText(/ZQSD/);
  await expect(page.locator('.titre-stats')).not.toHaveText(isMobile ? /clavier|flèches|ZQSD/i : /doigt/);
  await page.click('#btn-jouer');
  await expect(page.locator('#intro-titre')).toHaveText('Ranger le quai');
  await page.click('#btn-intro-ok');
  await expect(page.locator('#hud-titre')).toContainText('1-1');
  const sol = await page.evaluate(() => window.__kevcargo.solution('1-1'));
  for (const d of sol) {
    if (isMobile) await swipe(page, d);
    else await page.keyboard.press(KEY[d] as string);
    await waitIdle(page);
  }
  // La caisse posée allume sa lanterne (lumière du quai).
  await page.waitForFunction(() => window.__kevcargo.lit() === 1);
  await expect(page.locator('#victoire-titre')).toBeVisible();
  await expect(page.locator('.grandes-etoiles .pleine')).toHaveCount(3);
  await page.click('#btn-suivant');
  await expect(page.locator('#hud-titre')).toContainText('1-2');
  await page.reload();
  await expect(page.locator('#btn-jouer .eti-nom')).toHaveText('Reprendre');
  await page.click('#btn-quais');
  await page.click('[data-carte="1"]');
  await expect(page.locator('[data-quai="1-1"] .pleine')).toHaveCount(3);
  await expect(page.locator('[data-quai="1-4"]')).toBeEnabled();
  await expect(page.locator('[data-quai="1-5"]')).toBeDisabled();
  expect(errors).toEqual([]);
});

test('annuler, recommencer, marcher au toucher, indice', async ({ page }) => {
  await page.goto('/');
  await page.click('#btn-jouer');
  await page.click('#btn-intro-ok');
  await expect(page.locator('#btn-annuler')).toBeDisabled();
  await page.keyboard.press('ArrowRight');
  await waitIdle(page);
  await expect(page.locator('#hud-pas')).toHaveText('1');
  await page.click('#btn-annuler');
  await expect(page.locator('#hud-pas')).toHaveText('0');
  await page.keyboard.press('ArrowRight');
  await page.keyboard.press('ArrowUp');
  await waitIdle(page);
  await page.click('#btn-recommencer');
  await expect(page.locator('#hud-pas')).toHaveText('0');
  // toucher la case en haut à gauche du quai 1-1 : le docker y marche tout seul (2 pas)
  const pt = await page.evaluate(() => window.__kevcargo.cellCenter(9));
  await page.dispatchEvent('#plateau', 'pointerdown', { clientX: pt.x, clientY: pt.y, pointerId: 2, isPrimary: true });
  await page.dispatchEvent('#plateau', 'pointerup', { clientX: pt.x, clientY: pt.y, pointerId: 2, isPrimary: true });
  await page.waitForFunction(() => window.__kevcargo.moves() === 2 && window.__kevcargo.idle());
  await expect(page.locator('#hud-pas')).toHaveText('2');
  await page.click('#btn-indice');
  await expect(page.locator('#toast')).toContainText(/Indice/);
});

test('réglages : flèches à l’écran mémorisées', async ({ page }) => {
  await page.goto('/');
  await page.click('#btn-reglages');
  await page.getByLabel('Flèches à l’écran').check();
  await page.getByRole('button', { name: 'Fermer' }).click();
  await page.reload();
  expect(await page.evaluate(() => window.__kevcargo.save().settings.dpad)).toBe(true);
  await page.click('#btn-jouer');
  await page.click('#btn-intro-ok');
  await expect(page.locator('.croix')).toBeVisible();
  await page.locator('[data-dir="R"]').dispatchEvent('pointerdown');
  await waitIdle(page);
  await expect(page.locator('#hud-pas')).toHaveText('1');
});

test('une sauvegarde abîmée est restaurée depuis la copie de secours', async ({ page }) => {
  await page.goto('/');
  await page.click('#btn-jouer');
  await page.click('#btn-intro-ok');
  for (const d of await page.evaluate(() => window.__kevcargo.solution('1-1'))) await page.keyboard.press(KEY[d] as string);
  await expect(page.locator('#victoire-titre')).toBeVisible();
  await page.click('#btn-suivant');
  await page.evaluate(() => localStorage.setItem('kevcargo.save', '{abîmé'));
  await page.reload();
  await expect(page.locator('#toast')).toContainText('copie de secours');
  await expect(page.locator('#btn-jouer .eti-nom')).toHaveText('Reprendre');
});

test('fin de quai : cascade des lanternes, tampon du port, puis la carte', async ({ page }) => {
  await page.goto('/');
  await page.click('#btn-jouer');
  await page.click('#btn-intro-ok');
  await page.evaluate(() => window.__kevcargo.start('2-3'));
  await page.click('#btn-intro-ok', { timeout: 1500 }).catch(() => undefined);
  const sol = await page.evaluate(() => window.__kevcargo.solution('2-3'));
  await page.evaluate((s) => window.__kevcargo.queue(s), sol);
  await page.waitForFunction(() => window.__kevcargo.solved(), undefined, { timeout: 60_000 });
  // Le tampon claque d'abord, sur le plateau, sans bloquer la main ; la carte n'est pas encore là.
  const tampon = page.locator('.tampon-port');
  await expect(tampon).toBeVisible({ timeout: 3000 });
  await expect(tampon).toContainText('Quai rangé');
  await expect(tampon).toContainText('Butée');
  await expect(tampon).toHaveCSS('pointer-events', 'none');
  await expect(page.locator('#victoire-titre')).toBeHidden();
  // Toutes les lanternes du quai sont allumées pendant la fête.
  const goals = await page.evaluate(() => window.__kevcargo.lit());
  expect(goals).toBeGreaterThanOrEqual(2);
  // Puis la carte arrive, et le tampon s'efface.
  await expect(page.locator('#victoire-titre')).toBeVisible({ timeout: 4000 });
  await expect(tampon).toHaveCount(0, { timeout: 3000 });
});

test('bilan : Kev salue, les étoiles tombent une à une, la suite arrive en dernier', async ({ page }) => {
  await page.goto('/');
  await page.click('#btn-jouer');
  await page.click('#btn-intro-ok');
  const sol = await page.evaluate(() => window.__kevcargo.solution('1-1'));
  await page.evaluate((s) => window.__kevcargo.queue(s), sol);
  await expect(page.locator('#victoire-titre')).toBeVisible({ timeout: 5000 });
  const carte = page.locator('.carte-victoire');
  await expect(carte).toHaveAttribute('data-pose', 'salut');
  await expect(page.locator('.kev-main')).toBeVisible();
  // Le gros bouton est là tout de suite, assez grand pour le pouce.
  const bouton = await page.locator('#btn-suivant').boundingBox();
  expect(bouton?.width ?? 0).toBeGreaterThanOrEqual(240);
  expect(bouton?.height ?? 0).toBeGreaterThanOrEqual(52);
  // La suite n'est pas encore là quand la carte s'ouvre ; elle arrive en dernier.
  const suite = page.locator('.suite-quai');
  await expect(suite).not.toHaveClass(/\bvu\b/);
  await expect(page.locator('.grandes-etoiles .etoile.vu')).toHaveCount(3, { timeout: 3000 });
  await expect(suite).toHaveClass(/\bvu\b/, { timeout: 3000 });
  await expect(suite).toHaveText('Ensuite : 1-2 · Deux de plus');
  await expect(page.locator('.verdict')).toHaveText('3 pas, autant que le solveur du port.');
  await expect(page.locator('.chiffres strong').first()).toHaveText('3');
  // Un quai moins bien rangé : Kev pousse encore, et la phrase chiffre l'écart.
  await page.click('#btn-suivant');
  const sol2 = await page.evaluate(() => window.__kevcargo.solution('1-2'));
  await page.evaluate((s) => window.__kevcargo.queue(`LRLR${s}`), sol2);
  await expect(page.locator('#victoire-titre')).toBeVisible({ timeout: 8000 });
  await expect(carte).toHaveAttribute('data-pose', 'pousse');
  await expect(page.locator('.verdict')).toContainText('à gagner pour trois étoiles', { timeout: 3000 });
});
