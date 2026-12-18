import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AccrualLedger } from './AccrualLedger';

describe('AccrualLedger', () => {
  beforeEach(() => vi.restoreAllMocks());

  it('loads accrual rows and reconciliation proof', async () => {
    const accruals = [{ accrualId: 'a1', accountId: 'ACC-024', accrualDate: '2026-12-01', dayEndBalance: '100000.00', appliedRate: '0.050000000', dailyFactor: '0.00013698630136', accruedAmount: '13.69863', interestType: 'CREDIT', status: 'BALANCED' }];
    const proof = { accountId: 'ACC-024', openingAccrual: '1000.00000', dailyAccruals: '100.00000', adjustments: '20.00000', capitalizedAmount: '1120.00000', closingAccrual: '0.00000', reconciliationStatus: 'BALANCED' };
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(new Response(JSON.stringify(accruals), { status: 200 }))
      .mockResolvedValueOnce(new Response(JSON.stringify(proof), { status: 200 }));
    vi.stubGlobal('fetch', fetchMock);
    render(<AccrualLedger />);

    await userEvent.click(screen.getByRole('button', { name: 'Load ledger' }));
    await waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(2));
    expect(await screen.findByTestId('reconciliation-card')).toHaveTextContent('1000.00000');
    expect(screen.getByText('13.69863')).toBeInTheDocument();
    expect(screen.getAllByText('BALANCED').length).toBeGreaterThan(0);
  });
});
