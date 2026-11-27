import { expect, test } from '@playwright/test';
import './types';

test('campagne complète : les 60 quais joués dans le vrai jeu, du premier à l’aube', async ({ page }) => {
  test.setTimeout(600_000);
  const errors: string[] = [];
  page.on('pageerror', (e) => errors.push(String(e)));
  await page.goto('/');
  await page.click('#btn-jouer');
  for (let n = 0; n < 60; n++) {
    const intro = page.locator('#btn-intro-ok');
    if (await intro.isVisible()) await intro.click();
    const id = await page.evaluate(() => window.__kevcargo.level());
    expect(id).not.toBeNull();
    await page.evaluate((lid) => window.__kevcargo.queue(window.__kevcargo.solution(lid as string)), id);
    await page.waitForFunction(() => window.__kevcargo.solved(), undefined, { timeout: 60_000 });
    if (n === 59) {
      await expect(page.locator('#fin-titre')).toBeVisible();
      await page.getByRole('button', { name: 'Merci, docker' }).click();
    }
    await expect(page.locator('#victoire-titre')).toBeVisible();
    await expect(page.locator('.grandes-etoiles .pleine')).toHaveCount(3);
    if (n < 59) await page.click('#btn-suivant');
  }
  const save = await page.evaluate(() => window.__kevcargo.save());
  expect(Object.keys(save.quais)).toHaveLength(60);
  expect(errors).toEqual([]);
});
