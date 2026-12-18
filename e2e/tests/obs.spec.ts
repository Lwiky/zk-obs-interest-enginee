import { expect, test, type Page } from '@playwright/test';

const API_BASE = process.env.API_BASE_URL ?? 'http://localhost:8090';
const uniqueKey = (prefix: string) => `${prefix}-${Date.now()}`;

async function expectApiUp(request: import('@playwright/test').APIRequestContext) {
  const response = await request.get(`${API_BASE}/api/v1/interest/health`);
  expect(response.ok()).toBeTruthy();
  await expect(response.json()).resolves.toEqual({ status: 'UP' });
}

async function fillBaseCalculator(
  page: Page,
  overrides: Partial<{
    accountId: string;
    currency: string;
    calculationDate: string;
    nextProcessingDate: string;
    dayEndLedgerBalance: string;
    totalRelationshipBalance: string;
    openingAccruedInterest: string;
    idempotencyKey: string;
  }>,
) {
  await page.goto('/');
  await expect(page.getByTestId('health-status')).toContainText('API UP');
  const fields: Array<[string, string | undefined]> = [
    ['Account ID', overrides.accountId],
    ['Currency', overrides.currency],
    ['Calculation date', overrides.calculationDate],
    ['Next processing date', overrides.nextProcessingDate],
    ['Day-end ledger balance', overrides.dayEndLedgerBalance],
    ['Total relationship balance', overrides.totalRelationshipBalance],
    ['Opening accrued interest', overrides.openingAccruedInterest],
    ['Idempotency key', overrides.idempotencyKey],
  ];
  for (const [label, value] of fields) {
    if (value !== undefined) {
      await page.getByLabel(label).fill(value);
    }
  }
}

test.beforeEach(async ({ request }) => {
  await expectApiUp(request);
});

test('TC-001 calculator journey persists and renders exact result', async ({ page, request }) => {
  const key = uniqueKey('E2E-TC001');
  await fillBaseCalculator(page, { idempotencyKey: key });
  await page.getByRole('button', { name: 'Calculate interest' }).click();

  await expect(page.getByTestId('stored-accrual')).toHaveText('172.60273');
  await expect(page.getByTestId('display-amount')).toHaveText('172.60');
  await expect(page.getByText('SCH-HKD-STD-01')).toBeVisible();
  await expect(page.getByTestId('calculation-result').getByText('Credit interest', { exact: true })).toBeVisible();

  const accruals = await request.get(`${API_BASE}/api/v1/interest/accounts/ACC-001/accruals`);
  expect(accruals.ok()).toBeTruthy();
  const rows = await accruals.json();
  expect(rows.some((row: { accruedAmount: unknown }) => String(row.accruedAmount) === '172.60273')).toBeTruthy();
});

test('mid-weekend rate change renders automatic interval split', async ({ page }) => {
  await fillBaseCalculator(page, {
    accountId: 'ACC-016',
    calculationDate: '2026-12-04',
    nextProcessingDate: '2026-12-07',
    dayEndLedgerBalance: '100000.00',
    totalRelationshipBalance: '100000.00',
    openingAccruedInterest: '0.00000',
    idempotencyKey: uniqueKey('E2E-TC016'),
  });
  await page.getByRole('button', { name: 'Add change' }).click();
  await page.getByLabel('Effective date').fill('2026-12-05');
  await page.getByLabel('Annual rate override').fill('0.05');
  await page.getByRole('button', { name: 'Calculate interest' }).click();

  await expect(page.getByTestId('stored-accrual')).toHaveText('38.35616');
  await expect(page.getByText('Interval breakdown')).toBeVisible();
  await expect(page.getByRole('cell', { name: '10.95890' }).first()).toBeVisible();
  await expect(page.getByRole('cell', { name: '27.39726' })).toBeVisible();
});

test('NCI and fallback pricing remain separated and deterministic', async ({ page }) => {
  await fillBaseCalculator(page, {
    accountId: 'ACC-017', currency: 'EUR', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02',
    dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', openingAccruedInterest: '0.00000',
    idempotencyKey: uniqueKey('E2E-TC017'),
  });
  await page.getByRole('button', { name: 'Calculate interest' }).click();
  await expect(page.getByText('NCI fee')).toBeVisible();
  await expect(page.getByTestId('stored-accrual')).toHaveText('-1.36986');
  await expect(page.getByTestId('display-amount')).toHaveText('1.37');

  await fillBaseCalculator(page, {
    accountId: 'ACC-025', currency: 'USD', calculationDate: '2026-12-02', nextProcessingDate: '2026-12-03',
    dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', openingAccruedInterest: '0.00000',
    idempotencyKey: uniqueKey('E2E-TC025'),
  });
  await page.getByRole('button', { name: 'Calculate interest' }).click();
  await expect(page.getByTestId('stored-accrual')).toHaveText('0.00277');
  await expect(page.getByTestId('calculation-result').locator('strong').filter({ hasText: '0.001%' })).toBeVisible();
});

test('negative balance routes without credit accrual', async ({ page }) => {
  await fillBaseCalculator(page, {
    accountId: 'ACC-021', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02',
    dayEndLedgerBalance: '-20000.00', totalRelationshipBalance: '-20000.00', openingAccruedInterest: '0.00000',
    idempotencyKey: uniqueKey('E2E-TC021'),
  });
  await page.getByRole('button', { name: 'Calculate interest' }).click();
  await expect(page.getByText('Routing: UNAUTHORIZED_OVERDRAFT_DETECTED')).toBeVisible();
  await expect(page.getByTestId('stored-accrual')).toHaveText('0.00000');
});

test('backdated adjustment creates delta and replays idempotently', async ({ page }) => {
  const key = uniqueKey('E2E-TC022');
  await page.goto('/');
  await page.getByRole('button', { name: 'Adjustment' }).click();
  await page.getByLabel('Idempotency key').fill(key);
  await page.getByRole('button', { name: 'Create adjustment' }).click();
  await expect(page.getByTestId('adjustment-result')).toContainText('20.54794');

  await page.getByRole('button', { name: 'Create adjustment' }).click();
  await expect(page.getByText('Idempotent replay — no duplicate adjustment posted.')).toBeVisible();
});

test('capitalization proves roll-forward and replays idempotently', async ({ page }) => {
  const key = uniqueKey('E2E-TC024');
  await page.goto('/');
  await page.getByRole('button', { name: 'Capitalization' }).click();
  await page.getByLabel('Idempotency key').fill(key);
  await page.getByRole('button', { name: 'Create capitalization' }).click();
  await expect(page.getByTestId('closing-accrual')).toHaveText('0.00000');
  await expect(page.getByText('BALANCED')).toBeVisible();

  await page.getByRole('button', { name: 'Create capitalization' }).click();
  await expect(page.getByText('Idempotent replay — no duplicate posting instruction created.')).toBeVisible();
});

test('ledger displays accrual and reconciliation proof', async ({ page }) => {
  const key = uniqueKey('E2E-LEDGER');
  await fillBaseCalculator(page, { idempotencyKey: key });
  await page.getByRole('button', { name: 'Calculate interest' }).click();
  await expect(page.getByTestId('stored-accrual')).toHaveText('172.60273');

  await page.getByRole('button', { name: 'Ledger' }).click();
  await page.getByLabel('Account ID').fill('ACC-001');
  await page.getByRole('button', { name: 'Load ledger' }).click();
  await expect(page.getByRole('cell', { name: '172.60273' }).first()).toBeVisible();
  await expect(page.getByTestId('reconciliation-card')).toContainText('BALANCED');
});
