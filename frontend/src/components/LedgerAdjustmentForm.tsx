import { FormEvent, useState } from 'react';
import { ApiError, interestApi } from '../services/interestApi';
import type { AdjustmentRequest, AdjustmentResponse } from '../types/interest';

const defaults: AdjustmentRequest = {
  accountId: 'ACC-022',
  valueDate: '2026-12-01',
  postingDate: '2026-12-04',
  balanceDelta: '50000.00',
  annualRate: '0.05',
  elapsedDays: 3,
  dayCountMethod: 'C',
  reasonCode: 'BACKDATED_DEPOSIT',
  idempotencyKey: 'TC-022',
};

export function LedgerAdjustmentForm() {
  const [form, setForm] = useState(defaults);
  const [result, setResult] = useState<AdjustmentResponse | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setLoading(true);
    try {
      setResult(await interestApi.adjust(form));
    } catch (caught) {
      setResult(null);
      setError(caught instanceof ApiError ? `${caught.code}: ${caught.message}` : 'Unable to create adjustment.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-section">
      <div className="section-heading">
        <span className="eyebrow">FR-09</span>
        <h1>Backdated adjustment</h1>
        <p>Replay the historical balance delta and append an immutable, idempotent adjustment journal.</p>
      </div>

      <form className="form-card" onSubmit={submit} aria-label="Backdated adjustment form">
        <div className="form-grid">
          <label>Account ID<input value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })} /></label>
          <label>Value date<input type="date" value={form.valueDate} onChange={(e) => setForm({ ...form, valueDate: e.target.value })} /></label>
          <label>Posting date<input type="date" value={form.postingDate} onChange={(e) => setForm({ ...form, postingDate: e.target.value })} /></label>
          <label>Balance delta<input value={form.balanceDelta} onChange={(e) => setForm({ ...form, balanceDelta: e.target.value })} /></label>
          <label>Annual rate<input value={form.annualRate} onChange={(e) => setForm({ ...form, annualRate: e.target.value })} /></label>
          <label>Elapsed days<input type="number" min={1} value={form.elapsedDays} onChange={(e) => setForm({ ...form, elapsedDays: Number(e.target.value) })} /></label>
          <label>Day count
            <select value={form.dayCountMethod} onChange={(e) => setForm({ ...form, dayCountMethod: e.target.value as AdjustmentRequest['dayCountMethod'] })}>
              <option value="A">A — 30/360</option><option value="B">B — Actual/360</option>
              <option value="C">C — Actual/365-366</option><option value="E">E — Actual/365 fixed</option>
            </select>
          </label>
          <label>Reason code<input value={form.reasonCode} onChange={(e) => setForm({ ...form, reasonCode: e.target.value })} /></label>
          <label>Idempotency key<input value={form.idempotencyKey} onChange={(e) => setForm({ ...form, idempotencyKey: e.target.value })} /></label>
        </div>
        {error && <div className="error" role="alert">{error}</div>}
        <button className="button-primary" disabled={loading} type="submit">{loading ? 'Posting…' : 'Create adjustment'}</button>
      </form>

      {result && (
        <section className="result-card" data-testid="adjustment-result" aria-live="polite">
          <h2>Adjustment result</h2>
          <div className="metric-grid">
            <div className="metric"><span>Original accrual</span><strong>{result.originalAccrual}</strong></div>
            <div className="metric"><span>Revised accrual</span><strong>{result.revisedAccrual}</strong></div>
            <div className="metric metric-primary"><span>Delta amount</span><strong>{result.deltaAmount}</strong></div>
          </div>
          {result.duplicateReplay && <div className="notice">Idempotent replay — no duplicate adjustment posted.</div>}
        </section>
      )}
    </section>
  );
}
