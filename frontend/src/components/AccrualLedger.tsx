import { FormEvent, useState } from 'react';
import { ApiError, interestApi } from '../services/interestApi';
import type { DailyAccrual, ReconciliationResponse } from '../types/interest';
import { formatPercent } from '../utils/format';

export function AccrualLedger() {
  const [accountId, setAccountId] = useState('ACC-024');
  const [accruals, setAccruals] = useState<DailyAccrual[]>([]);
  const [reconciliation, setReconciliation] = useState<ReconciliationResponse | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function load(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError('');
    try {
      const [accrualRows, proof] = await Promise.all([
        interestApi.accruals(accountId),
        interestApi.reconciliation(accountId),
      ]);
      setAccruals(accrualRows);
      setReconciliation(proof);
    } catch (caught) {
      setAccruals([]);
      setReconciliation(null);
      setError(caught instanceof ApiError ? `${caught.code}: ${caught.message}` : 'Unable to load ledger.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-section">
      <div className="section-heading">
        <span className="eyebrow">FR-10</span>
        <h1>Accrual ledger and reconciliation</h1>
        <p>Review persisted daily accrual records and the roll-forward proof for an account.</p>
      </div>

      <form className="inline-form" onSubmit={load} aria-label="Accrual ledger lookup">
        <label>Account ID
          <input value={accountId} onChange={(event) => setAccountId(event.target.value)} required />
        </label>
        <button className="button-primary" type="submit" disabled={loading}>{loading ? 'Loading…' : 'Load ledger'}</button>
      </form>
      {error && <div className="error" role="alert">{error}</div>}

      {reconciliation && (
        <section className="result-card" data-testid="reconciliation-card">
          <h2>Roll-forward proof</h2>
          <div className="equation">
            <span>{reconciliation.openingAccrual}</span> + <span>{reconciliation.dailyAccruals}</span> +{' '}
            <span>{reconciliation.adjustments}</span> − <span>{reconciliation.capitalizedAmount}</span> ={' '}
            <strong>{reconciliation.closingAccrual}</strong>
          </div>
          <span className={`badge ${reconciliation.reconciliationStatus === 'BALANCED' ? 'badge-credit' : 'badge-nci'}`}>
            {reconciliation.reconciliationStatus}
          </span>
        </section>
      )}

      {accruals.length > 0 ? (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Date</th><th>Balance</th><th>Rate</th><th>Factor</th><th>Accrual</th><th>Type</th><th>Status</th></tr></thead>
            <tbody>
              {accruals.map((row) => (
                <tr key={row.accrualId}>
                  <td>{row.accrualDate}</td>
                  <td>{row.dayEndBalance}</td>
                  <td>{formatPercent(row.appliedRate)}</td>
                  <td>{row.dailyFactor}</td>
                  <td>{row.accruedAmount}</td>
                  <td>{row.interestType}</td>
                  <td>{row.status}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : reconciliation && <p className="empty">No daily accrual records found for this account.</p>}
    </section>
  );
}
