import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { InterestCalculator } from './InterestCalculator';
import type { CalculationResponse } from '../types/interest';

const tc001: CalculationResponse = {
  id: 'calc-001', accountId: 'ACC-001', calculationDate: '2001-02-03', resolvedSchemeId: 'SCH-HKD-STD-01',
  dayCountMethod: 'C', daysInYear: 365, elapsedDays: 2, tierMethod: 'STRAIGHT', calcMode: 'SIMPLE',
  appliedRate: '0.070000000', dailyRateFactor: '0.00019178082191', rawCalculatedAmount: '172.602739719000',
  dailyAccrualStored: '172.60273', displayAmount: '172.60', interestType: 'CREDIT', reconciliationStatus: 'BALANCED',
  tierSlices: [], intervalBreakdowns: [], routingCode: null, duplicateReplay: false,
};

function jsonResponse(status: number, body: unknown, ok = true) {
  return Promise.resolve(new Response(JSON.stringify(body), { status, statusText: ok ? 'OK' : 'Error' }));
}

describe('InterestCalculator', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('submits the default TC-001 payload and renders exact stored/display results', async () => {
    const fetchMock = vi.fn().mockImplementation(() => jsonResponse(201, tc001));
    vi.stubGlobal('fetch', fetchMock);
    render(<InterestCalculator />);

    await userEvent.click(screen.getByRole('button', { name: 'Calculate interest' }));

    await waitFor(() => expect(fetchMock).toHaveBeenCalledOnce());
    const [url, init] = fetchMock.mock.calls[0];
    expect(String(url)).toContain('/api/v1/interest/calculations');
    expect(JSON.parse(String(init?.body))).toMatchObject({
      accountId: 'ACC-001', dayEndLedgerBalance: '450000.00', idempotencyKey: 'TC-001', nciExemption: false,
    });
    expect(await screen.findByTestId('stored-accrual')).toHaveTextContent('172.60273');
    expect(screen.getByTestId('display-amount')).toHaveTextContent('172.60');
    expect(screen.getByText('SCH-HKD-STD-01')).toBeInTheDocument();
  });

  it('shows stable API errors and validates processing dates', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation(() => jsonResponse(422, { code: 'TIER_CONFIG_INVALID', message: 'Tier gap' }, false)));
    render(<InterestCalculator />);
    await userEvent.click(screen.getByRole('button', { name: 'Calculate interest' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('TIER_CONFIG_INVALID: Tier gap');

    vi.restoreAllMocks();
    await userEvent.clear(screen.getByLabelText('Next processing date'));
    await userEvent.type(screen.getByLabelText('Next processing date'), '2001-02-03');
    await userEvent.click(screen.getByRole('button', { name: 'Calculate interest' }));
    expect(screen.getByRole('alert')).toHaveTextContent('must be after');
  });

  it('renders NCI fee and routing state clearly', async () => {
    const nci: CalculationResponse = { ...tc001, id: 'calc-017', accountId: 'ACC-017', interestType: 'NCI', dailyAccrualStored: '-1.36986', displayAmount: '1.37', routingCode: null };
    vi.stubGlobal('fetch', vi.fn().mockImplementation(() => jsonResponse(201, nci)));
    render(<InterestCalculator />);
    await userEvent.click(screen.getByRole('button', { name: 'Calculate interest' }));
    expect(await screen.findByText('NCI fee')).toBeInTheDocument();
    expect(screen.getByTestId('stored-accrual')).toHaveTextContent('-1.36986');
    expect(screen.getByTestId('display-amount')).toHaveTextContent('1.37');
  });
});
