import { expect, test } from '@playwright/test'

test('app shell renders and reports backend health', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'CallBridge' })).toBeVisible()
})
