import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { LedgerAdjustmentForm } from './LedgerAdjustmentForm';

describe('LedgerAdjustmentForm', () => {
  beforeEach(() => vi.restoreAllMocks());

  it('submits the backdated delta and shows duplicate replay state', async () => {
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(new Response(JSON.stringify({
      adjustmentId: 'adj-1', accountId: 'ACC-022', originalAccrual: '0.00000', revisedAccrual: '20.54794',
      deltaAmount: '20.54794', duplicateReplay: true,
    }), { status: 200 })));
    vi.stubGlobal('fetch', fetchMock);
    render(<LedgerAdjustmentForm />);

    await userEvent.click(screen.getByRole('button', { name: 'Create adjustment' }));
    await waitFor(() => expect(fetchMock).toHaveBeenCalledOnce());
    expect(JSON.parse(String(fetchMock.mock.calls[0][1]?.body))).toMatchObject({ balanceDelta: '50000.00', idempotencyKey: 'TC-022' });
    expect(await screen.findByTestId('adjustment-result')).toHaveTextContent('20.54794');
    expect(screen.getByText('Idempotent replay — no duplicate adjustment posted.')).toBeInTheDocument();
  });

  it('shows API errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation(() => Promise.resolve(new Response(JSON.stringify({ code: 'ACCOUNT_NOT_FOUND', message: 'missing' }), { status: 404 }))));
    render(<LedgerAdjustmentForm />);
    await userEvent.click(screen.getByRole('button', { name: 'Create adjustment' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('ACCOUNT_NOT_FOUND: missing');
  });
});
