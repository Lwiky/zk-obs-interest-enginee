import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { CapitalizationForm } from './CapitalizationForm';

describe('CapitalizationForm', () => {
  beforeEach(() => vi.restoreAllMocks());

  it('renders the roll-forward equation and idempotent replay', async () => {
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(new Response(JSON.stringify({
      accountId: 'ACC-024', openingAccrual: '1000.00000', dailyAccruals: '100.00000', adjustments: '20.00000',
      capitalizedAmount: '1120.00000', closingAccrual: '0.00000', reconciliationStatus: 'BALANCED',
      duplicateReplay: true, postingInstructionId: 'post-1',
    }), { status: 200 })));
    vi.stubGlobal('fetch', fetchMock);
    render(<CapitalizationForm />);

    await userEvent.click(screen.getByRole('button', { name: 'Create capitalization' }));
    await waitFor(() => expect(fetchMock).toHaveBeenCalledOnce());
    expect(await screen.findByTestId('closing-accrual')).toHaveTextContent('0.00000');
    expect(screen.getByText('BALANCED')).toBeInTheDocument();
    expect(screen.getByText('Idempotent replay — no duplicate posting instruction created.')).toBeInTheDocument();
  });

  it('shows API errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation(() => Promise.resolve(new Response(JSON.stringify({ code: 'RECONCILIATION_MISMATCH', message: 'mismatch' }), { status: 422 }))));
    render(<CapitalizationForm />);
    await userEvent.click(screen.getByRole('button', { name: 'Create capitalization' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('RECONCILIATION_MISMATCH: mismatch');
  });
});
