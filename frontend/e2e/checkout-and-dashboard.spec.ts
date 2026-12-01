import { test, expect } from '@playwright/test';

test.describe('Dalchini Checkout & Dashboard E2E Flows', () => {
  test('customer can navigate to login page and submit credentials', async ({ page }) => {
    await page.route('**/api/auth/login', async (route) => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          success: true,
          data: {
            accessToken: 'mock-jwt-token',
            tokenType: 'Bearer',
            expiresIn: 900,
            user: {
              id: 1,
              email: 'customer@dalchini.in',
              firstName: 'Aarav',
              lastName: 'Mehta',
              phone: '9876543210',
              role: 'CUSTOMER',
            },
          },
        }),
      });
    });

    await page.goto('/login');
    await expect(page.getByRole('heading', { name: /login to dalchini/i })).toBeVisible();

    await page.locator('input[name="email"]').fill('customer@dalchini.in');
    await page.locator('input[name="password"]').fill('StrongPass123@');
    await page.getByRole('button', { name: /login/i }).click();

    await expect(page).toHaveURL('/');
  });

  test('unauthenticated visitor is redirected from protected owner/admin/delivery dashboards', async ({ page }) => {
    await page.goto('/owner');
    await expect(page).toHaveURL(/\/login/);

    await page.goto('/admin');
    await expect(page).toHaveURL(/\/login/);

    await page.goto('/delivery');
    await expect(page).toHaveURL(/\/login/);
  });

  test('authenticated owner can access owner dashboard', async ({ page }) => {
    await page.addInitScript(() => {
      localStorage.setItem('accessToken', 'mock-owner-token');
      localStorage.setItem(
        'user',
        JSON.stringify({
          id: 2,
          email: 'owner@dalchini.in',
          firstName: 'Vikram',
          lastName: 'Singh',
          phone: '9876500000',
          role: 'OWNER',
        })
      );
    });

    await page.route('**/api/auth/me', async (route) => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          success: true,
          data: {
            id: 2,
            email: 'owner@dalchini.in',
            firstName: 'Vikram',
            lastName: 'Singh',
            phone: '9876500000',
            role: 'OWNER',
          },
        }),
      });
    });

    await page.goto('/owner');
    await expect(page).toHaveURL(/\/owner/);
  });
});
