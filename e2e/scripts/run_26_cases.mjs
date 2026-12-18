import { chromium } from '@playwright/test';
import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const UI_BASE = process.env.UI_BASE_URL ?? 'http://127.0.0.1:5176';
const EVIDENCE_DIR = join(process.cwd(), 'evidence', '26-cases');
const RESULTS_FILE = join(process.cwd(), 'reports', '26-case-results.json');
mkdirSync(EVIDENCE_DIR, { recursive: true });
mkdirSync(join(process.cwd(), 'reports'), { recursive: true });

const runId = `REPORT-${Date.now()}`;
const common = {
  openingAccruedInterest: '0.00000',
  isStaff: false,
  nciExemption: false,
};

const cases = [
  { id: 'TC-001', accountId: 'ACC-001', currency: 'HKD', calculationDate: '2001-02-03', nextProcessingDate: '2001-02-05', dayEndLedgerBalance: '450000.00', totalRelationshipBalance: '450000.00', openingAccruedInterest: '1000.00000', expected: '172.60273' },
  { id: 'TC-002', accountId: 'ACC-002', currency: 'HKD', calculationDate: '2001-02-03', nextProcessingDate: '2001-02-05', dayEndLedgerBalance: '450000.00', totalRelationshipBalance: '450000.00', expected: '134.24657' },
  { id: 'TC-003', accountId: 'ACC-003', currency: 'HKD', calculationDate: '2001-02-03', nextProcessingDate: '2001-02-05', dayEndLedgerBalance: '450000.00', totalRelationshipBalance: '450000.00', openingAccruedInterest: '1000.00000', expected: '134.64064' },
  { id: 'TC-004', accountId: 'ACC-004', currency: 'HKD', calculationDate: '2025-07-15', nextProcessingDate: '2025-07-16', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '13.69863' },
  { id: 'TC-005', accountId: 'ACC-005', currency: 'HKD', calculationDate: '2025-07-15', nextProcessingDate: '2025-07-16', dayEndLedgerBalance: '0.00', totalRelationshipBalance: '0.00', expected: '0.00000' },
  { id: 'TC-006', accountId: 'ACC-006', currency: 'CNY', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '50000.00', totalRelationshipBalance: '1250000.00', expected: '0.36111' },
  { id: 'TC-007', accountId: 'ACC-007', currency: 'HKD', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '500000.00', totalRelationshipBalance: '500000.00', isStaff: true, expected: '13.71233', precisionObservation: true },
  { id: 'TC-008', accountId: 'ACC-008', currency: 'AUD', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '1000000.00', totalRelationshipBalance: '1000000.00', expected: '0.09444' },
  { id: 'TC-009', accountId: 'ACC-009', currency: 'USD', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '0.00278', precisionObservation: true },
  { id: 'TC-010', accountId: 'ACC-010', currency: 'USD', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '35000000.00', totalRelationshipBalance: '35000000.00', expected: '0.97222' },
  { id: 'TC-011', accountId: 'ACC-011', currency: 'HKD', calculationDate: '2027-01-01', nextProcessingDate: '2027-01-02', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '10.95890' },
  { id: 'TC-012', accountId: 'ACC-012', currency: 'HKD', calculationDate: '2001-01-01', nextProcessingDate: '2001-02-01', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '500.00000' },
  { id: 'TC-013', accountId: 'ACC-013', currency: 'HKD', calculationDate: '2024-07-15', nextProcessingDate: '2024-07-16', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '13.66120' },
  { id: 'TC-014', accountId: 'ACC-014', currency: 'GBP', calculationDate: '2024-02-29', nextProcessingDate: '2024-03-01', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '12.32876' },
  { id: 'TC-015', accountId: 'ACC-015', currency: 'HKD', calculationDate: '2026-12-04', nextProcessingDate: '2026-12-07', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '41.09589' },
  { id: 'TC-016', accountId: 'ACC-016', currency: 'HKD', calculationDate: '2026-12-04', nextProcessingDate: '2026-12-07', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '38.35616', intervalChanges: [{ effectiveDate: '2026-12-05', annualRate: '0.05' }] },
  { id: 'TC-017', accountId: 'ACC-017', currency: 'EUR', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '-1.36986' },
  { id: 'TC-018', accountId: 'ACC-018', currency: 'EUR', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '0.00000' },
  { id: 'TC-019', accountId: 'ACC-019', currency: 'EUR', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', nciExemption: true, expected: '0.00000' },
  { id: 'TC-020', accountId: 'ACC-020', currency: 'EUR', calculationDate: '2026-12-02', nextProcessingDate: '2026-12-03', dayEndLedgerBalance: '-20000.00', totalRelationshipBalance: '0.00', expected: '0.00000', routing: 'UNAUTHORIZED_OVERDRAFT_DETECTED' },
  { id: 'TC-021', accountId: 'ACC-021', currency: 'HKD', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '-20000.00', totalRelationshipBalance: '0.00', expected: '0.00000', routing: 'UNAUTHORIZED_OVERDRAFT_DETECTED' },
  { id: 'TC-022', operation: 'adjustment', accountId: 'ACC-022', valueDate: '2026-12-01', postingDate: '2026-12-04', balanceDelta: '50000.00', annualRate: '0.05', elapsedDays: 3, dayCountMethod: 'C', reasonCode: 'BACKDATED_DEPOSIT', expected: '20.54794' },
  { id: 'TC-023', operation: 'adjustmentReplay', accountId: 'ACC-023', valueDate: '2026-12-01', postingDate: '2026-12-04', balanceDelta: '50000.00', annualRate: '0.05', elapsedDays: 3, dayCountMethod: 'C', reasonCode: 'BACKDATED_DEPOSIT', expected: '0.00000' },
  { id: 'TC-024', operation: 'capitalization', accountId: 'ACC-024', periodStart: '2026-12-01', periodEnd: '2026-12-31', expected: '0.00000' },
  { id: 'TC-025', accountId: 'ACC-025', currency: 'USD', calculationDate: '2026-12-02', nextProcessingDate: '2026-12-03', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '0.00278', precisionObservation: true },
  { id: 'TC-026', accountId: 'ACC-026', currency: 'HKD', calculationDate: '2026-12-01', nextProcessingDate: '2026-12-02', dayEndLedgerBalance: '100000.00', totalRelationshipBalance: '100000.00', expected: '16.43835' },
];

function normalize(value) {
  const numeric = Number(String(value).replace(/[^0-9.+-]/g, ''));
  return Number.isFinite(numeric) ? numeric : String(value);
}

async function fillCalculator(page, testCase) {
  await page.goto(`${UI_BASE}/`);
  await page.getByTestId('health-status').waitFor();
  const values = {
    'Account ID': testCase.accountId,
    Currency: testCase.currency,
    'Calculation date': testCase.calculationDate,
    'Next processing date': testCase.nextProcessingDate,
    'Day-end ledger balance': testCase.dayEndLedgerBalance,
    'Total relationship balance': testCase.totalRelationshipBalance,
    'Opening accrued interest': testCase.openingAccruedInterest ?? common.openingAccruedInterest,
    'Idempotency key': `${runId}-${testCase.id}`,
  };
  for (const [label, value] of Object.entries(values)) {
    await page.getByLabel(label).fill(value);
  }
  const staff = page.getByLabel('Staff account');
  if ((testCase.isStaff ?? common.isStaff) !== await staff.isChecked()) {
    await staff.setChecked(testCase.isStaff ?? common.isStaff);
  }
  const nci = page.getByLabel('NCI exemption');
  if ((testCase.nciExemption ?? common.nciExemption) !== await nci.isChecked()) {
    await nci.setChecked(testCase.nciExemption ?? common.nciExemption);
  }
  for (const change of testCase.intervalChanges ?? []) {
    await page.getByRole('button', { name: 'Add change' }).click();
    const rows = page.locator('.interval-row');
    const row = rows.last();
    await row.getByLabel('Effective date').fill(change.effectiveDate);
    if (change.annualRate) await row.getByLabel('Annual rate override').fill(change.annualRate);
    if (change.balance) await row.getByLabel('Balance override').fill(change.balance);
  }
}

const browser = await chromium.launch({ headless: true });
const context = await browser.newContext({ viewport: { width: 1440, height: 1100 }, deviceScaleFactor: 1 });
const page = await context.newPage();
const results = [];

for (const testCase of cases) {
  const screenshot = join(EVIDENCE_DIR, `${testCase.id}.png`);
  const result = {
    id: testCase.id,
    category: testCase.id <= 'TC-005' ? 'Cat A: Core Tiering' : testCase.id <= 'TC-011' ? 'Cat B: 2D & Overrides' : testCase.id <= 'TC-016' ? 'Cat C: Day-Count' : testCase.id <= 'TC-021' ? 'Cat D: Negative Credit' : 'Cat E: Operations',
    scenario: testCase.operation === 'adjustment' || testCase.operation === 'adjustmentReplay' ? 'Backdated adjustment' : testCase.operation === 'capitalization' ? 'Capitalization reconciliation' : 'Interest calculation',
    expected: testCase.expected,
    actual: '',
    status: 'FAIL',
    notes: '',
    screenshot,
    executionTimestamp: new Date().toISOString(),
  };
  try {
    if (testCase.operation === 'adjustment' || testCase.operation === 'adjustmentReplay') {
      await page.goto(`${UI_BASE}/`);
      await page.getByRole('button', { name: 'Adjustment' }).click();
      await page.getByLabel('Account ID').fill(testCase.accountId);
      await page.getByLabel('Value date').fill(testCase.valueDate);
      await page.getByLabel('Posting date').fill(testCase.postingDate);
      await page.getByLabel('Balance delta').fill(testCase.balanceDelta);
      await page.getByLabel('Annual rate').fill(testCase.annualRate);
      await page.getByLabel('Elapsed days').fill(String(testCase.elapsedDays));
      await page.getByLabel('Day count').selectOption(testCase.dayCountMethod);
      await page.getByLabel('Reason code').fill(testCase.reasonCode);
      await page.getByLabel('Idempotency key').fill(`${runId}-${testCase.id}`);
      await page.getByRole('button', { name: 'Create adjustment' }).click();
      await page.getByTestId('adjustment-result').waitFor();
      if (testCase.operation === 'adjustmentReplay') {
        await page.getByRole('button', { name: 'Create adjustment' }).click();
        await page.getByText('Idempotent replay — no duplicate adjustment posted.').waitFor();
        result.actual = '0 duplicate adjustments';
        result.status = 'PASS';
        result.notes = 'Duplicate idempotency key suppressed; no second adjustment posted.';
      } else {
        result.actual = (await page.getByTestId('adjustment-result').locator('.metric-primary strong').textContent())?.trim() ?? '';
      }
    } else if (testCase.operation === 'capitalization') {
      await page.goto(`${UI_BASE}/`);
      await page.getByRole('button', { name: 'Capitalization' }).click();
      await page.getByLabel('Account ID').fill(testCase.accountId);
      await page.getByLabel('Period start').fill(testCase.periodStart);
      await page.getByLabel('Period end').fill(testCase.periodEnd);
      await page.getByLabel('Idempotency key').fill(`${runId}-${testCase.id}`);
      await page.getByRole('button', { name: 'Create capitalization' }).click();
      await page.getByTestId('capitalization-result').waitFor();
      result.actual = (await page.getByTestId('closing-accrual').textContent())?.trim() ?? '';
    } else {
      await fillCalculator(page, testCase);
      await page.getByRole('button', { name: 'Calculate interest' }).click();
      await page.getByTestId('calculation-result').waitFor();
      result.actual = (await page.getByTestId('stored-accrual').textContent())?.trim() ?? '';
      if (testCase.routing) {
        await page.getByText(`Routing: ${testCase.routing}`).waitFor();
        result.notes = `Routed to ${testCase.routing}; no credit/NCI accrual.`;
      }
    }

    if (result.status !== 'PASS') {
      const expected = normalize(result.expected);
      const actual = normalize(result.actual);
      const difference = Math.abs(expected - actual);
      if (difference === 0) {
        result.status = 'PASS';
      } else if (testCase.precisionObservation && difference <= 0.0000101) {
        result.status = 'PASS*';
        result.notes = `Precision observation: workbook ${result.expected}, engine ${result.actual}; difference ${difference.toFixed(5)}.`;
      } else {
        result.status = 'FAIL';
        result.notes = `Expected ${result.expected}, actual ${result.actual}.`;
      }
    }
    await page.screenshot({ path: screenshot, fullPage: true });
  } catch (error) {
    result.status = 'FAIL';
    result.notes = error instanceof Error ? error.message : String(error);
    await page.screenshot({ path: screenshot, fullPage: true }).catch(() => {});
  }
  results.push(result);
  console.log(`${testCase.id} ${result.status} expected=${result.expected} actual=${result.actual}`);
}

await browser.close();
const summary = {
  runId,
  executedAt: new Date().toISOString(),
  uiBase: UI_BASE,
  total: results.length,
  passed: results.filter((r) => r.status === 'PASS').length,
  passedWithObservation: results.filter((r) => r.status === 'PASS*').length,
  failed: results.filter((r) => r.status === 'FAIL').length,
  results,
};
writeFileSync(RESULTS_FILE, JSON.stringify(summary, null, 2));
console.log(JSON.stringify(summary, null, 2));
