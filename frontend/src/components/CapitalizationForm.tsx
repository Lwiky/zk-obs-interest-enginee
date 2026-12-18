import { FormEvent, useState } from 'react';
import { ApiError, interestApi } from '../services/interestApi';
import type { CapitalizationRequest, CapitalizationResponse } from '../types/interest';

const defaults: CapitalizationRequest = {
  accountId: 'ACC-024',
  periodStart: '2026-12-01',
  periodEnd: '2026-12-31',
  idempotencyKey: 'TC-024',
};

export function CapitalizationForm() {
  const [form, setForm] = useState(defaults);
  const [result, setResult] = useState<CapitalizationResponse | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setLoading(true);
    try {
      setResult(await interestApi.capitalize(form));
    } catch (caught) {
      setResult(null);
      setError(caught instanceof ApiError ? `${caught.code}: ${caught.message}` : 'Unable to create capitalization.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-section">
      <div className="section-heading">
        <span className="eyebrow">FR-10</span>
        <h1>Interest capitalization</h1>
        <p>Emit an idempotent posting instruction and reset the accrued position after reconciliation.</p>
      </div>

      <form className="form-card" onSubmit={submit} aria-label="Capitalization form">
        <div className="form-grid">
          <label>Account ID<input value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })} /></label>
          <label>Period start<input type="date" value={form.periodStart} onChange={(e) => setForm({ ...form, periodStart: e.target.value })} /></label>
          <label>Period end<input type="date" value={form.periodEnd} onChange={(e) => setForm({ ...form, periodEnd: e.target.value })} /></label>
          <label>Idempotency key<input value={form.idempotencyKey} onChange={(e) => setForm({ ...form, idempotencyKey: e.target.value })} /></label>
        </div>
        {error && <div className="error" role="alert">{error}</div>}
        <button className="button-primary" disabled={loading} type="submit">{loading ? 'Capitalizing…' : 'Create capitalization'}</button>
      </form>

      {result && (
        <section className="result-card" data-testid="capitalization-result" aria-live="polite">
          <h2>Capitalization result</h2>
          <div className="equation">
            <span>{result.openingAccrual}</span> + <span>{result.dailyAccruals}</span> +{' '}
            <span>{result.adjustments}</span> − <span>{result.capitalizedAmount}</span> ={' '}
            <strong data-testid="closing-accrual">{result.closingAccrual}</strong>
          </div>
          <span className={`badge ${result.reconciliationStatus === 'BALANCED' ? 'badge-credit' : 'badge-nci'}`}>
            {result.reconciliationStatus}
          </span>
          {result.duplicateReplay && <div className="notice">Idempotent replay — no duplicate posting instruction created.</div>}
        </section>
      )}
    </section>
  );
}
