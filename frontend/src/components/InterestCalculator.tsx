import { FormEvent, useState } from 'react';
import { ApiError, interestApi } from '../services/interestApi';
import type { CalculationRequest, CalculationResponse, IntervalChangeRequest } from '../types/interest';
import { CalculationBreakdown } from './CalculationBreakdown';

const defaultForm: CalculationRequest = {
  accountId: 'ACC-001',
  currency: 'HKD',
  calculationDate: '2001-02-03',
  nextProcessingDate: '2001-02-05',
  dayEndLedgerBalance: '450000.00',
  totalRelationshipBalance: '450000.00',
  openingAccruedInterest: '1000.00000',
  isStaff: false,
  nciExemption: false,
  productCode: 'AVA',
  customerGroup: 'RETAIL',
  idempotencyKey: 'TC-001',
  intervalChanges: [],
};

export function InterestCalculator() {
  const [form, setForm] = useState<CalculationRequest>(defaultForm);
  const [result, setResult] = useState<CalculationResponse | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  function update<K extends keyof CalculationRequest>(key: K, value: CalculationRequest[K]) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  function updateInterval(index: number, key: keyof IntervalChangeRequest, value: string) {
    setForm((current) => ({
      ...current,
      intervalChanges: current.intervalChanges?.map((change, i) =>
        i === index ? { ...change, [key]: value || undefined } : change),
    }));
  }

  function addInterval() {
    setForm((current) => ({
      ...current,
      intervalChanges: [
        ...(current.intervalChanges ?? []),
        { effectiveDate: current.calculationDate },
      ],
    }));
  }

  function removeInterval(index: number) {
    setForm((current) => ({
      ...current,
      intervalChanges: current.intervalChanges?.filter((_, i) => i !== index),
    }));
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError('');
    if (!form.nextProcessingDate || form.nextProcessingDate <= form.calculationDate) {
      setError('Next processing date must be after the calculation date.');
      return;
    }
    setLoading(true);
    try {
      const cleaned = {
        ...form,
        intervalChanges: form.intervalChanges?.filter((change) =>
          change.effectiveDate && (change.annualRate || change.balance)),
      };
      setResult(await interestApi.calculate(cleaned));
    } catch (caught) {
      setResult(null);
      setError(caught instanceof ApiError ? `${caught.code}: ${caught.message}` : 'Unable to calculate interest.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-section">
      <div className="section-heading">
        <span className="eyebrow">FR-01–FR-07</span>
        <h1>Credit interest calculator</h1>
        <p>Resolve the active scheme, price the tier, derive deterministic factors, and persist the accrual.</p>
      </div>

      <form className="form-card" onSubmit={submit} aria-label="Interest calculator form">
        <div className="form-grid">
          <label>Account ID
            <input value={form.accountId} onChange={(e) => update('accountId', e.target.value)} required />
          </label>
          <label>Currency
            <input value={form.currency} maxLength={3} onChange={(e) => update('currency', e.target.value.toUpperCase())} required />
          </label>
          <label>Calculation date
            <input type="date" value={form.calculationDate} onChange={(e) => update('calculationDate', e.target.value)} required />
          </label>
          <label>Next processing date
            <input type="date" value={form.nextProcessingDate} onChange={(e) => update('nextProcessingDate', e.target.value)} required />
          </label>
          <label>Day-end ledger balance
            <input value={form.dayEndLedgerBalance} onChange={(e) => update('dayEndLedgerBalance', e.target.value)} required />
          </label>
          <label>Total relationship balance
            <input value={form.totalRelationshipBalance} onChange={(e) => update('totalRelationshipBalance', e.target.value)} required />
          </label>
          <label>Opening accrued interest
            <input value={form.openingAccruedInterest} onChange={(e) => update('openingAccruedInterest', e.target.value)} required />
          </label>
          <label>Idempotency key
            <input value={form.idempotencyKey ?? ''} onChange={(e) => update('idempotencyKey', e.target.value)} />
          </label>
          <label>Product code
            <input value={form.productCode ?? ''} onChange={(e) => update('productCode', e.target.value)} />
          </label>
          <label>Customer group
            <input value={form.customerGroup ?? ''} onChange={(e) => update('customerGroup', e.target.value)} />
          </label>
        </div>

        <div className="checkbox-row">
          <label><input type="checkbox" checked={form.isStaff} onChange={(e) => update('isStaff', e.target.checked)} /> Staff account</label>
          <label><input type="checkbox" checked={form.nciExemption} onChange={(e) => update('nciExemption', e.target.checked)} /> NCI exemption</label>
        </div>

        <div className="interval-editor">
          <div className="subsection-heading">
            <h2>Effective interval changes</h2>
            <button type="button" className="button-secondary" onClick={addInterval}>Add change</button>
          </div>
          {form.intervalChanges?.length === 0 && <p className="muted">No rate or balance changes in this interval.</p>}
          {form.intervalChanges?.map((change, index) => (
            <div className="interval-row" key={index}>
              <label>Effective date
                <input type="date" value={change.effectiveDate} onChange={(e) => updateInterval(index, 'effectiveDate', e.target.value)} />
              </label>
              <label>Annual rate override
                <input placeholder="0.05" value={change.annualRate ?? ''} onChange={(e) => updateInterval(index, 'annualRate', e.target.value)} />
              </label>
              <label>Balance override
                <input placeholder="100000.00" value={change.balance ?? ''} onChange={(e) => updateInterval(index, 'balance', e.target.value)} />
              </label>
              <button type="button" className="button-link" onClick={() => removeInterval(index)}>Remove</button>
            </div>
          ))}
        </div>

        {error && <div className="error" role="alert">{error}</div>}
        <button className="button-primary" disabled={loading} type="submit">
          {loading ? 'Calculating…' : 'Calculate interest'}
        </button>
      </form>

      {result && <CalculationBreakdown result={result} />}
    </section>
  );
}
