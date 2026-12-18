import type { CalculationResponse } from '../types/interest';
import { formatPercent, typeLabel } from '../utils/format';

interface Props {
  result: CalculationResponse;
}

export function CalculationBreakdown({ result }: Props) {
  return (
    <section className="result-card" data-testid="calculation-result" aria-live="polite">
      <div className="result-header">
        <div>
          <span className="eyebrow">Calculation result</span>
          <h2>{result.accountId}</h2>
        </div>
        <span className={`badge badge-${result.interestType.toLowerCase()}`}>{typeLabel(result.interestType)}</span>
      </div>

      <div className="metric-grid">
        <div className="metric metric-primary">
          <span>Stored accrual</span>
          <strong data-testid="stored-accrual">{result.dailyAccrualStored}</strong>
        </div>
        <div className="metric">
          <span>Display / payout</span>
          <strong data-testid="display-amount">{result.displayAmount}</strong>
        </div>
        <div className="metric">
          <span>Applied rate</span>
          <strong>{formatPercent(result.appliedRate)}</strong>
        </div>
        <div className="metric">
          <span>Daily factor</span>
          <strong>{result.dailyRateFactor}</strong>
        </div>
      </div>

      <dl className="detail-grid">
        <div><dt>Resolved scheme</dt><dd>{result.resolvedSchemeId}</dd></div>
        <div><dt>Day count</dt><dd>Method {result.dayCountMethod} / {result.daysInYear}</dd></div>
        <div><dt>Elapsed days</dt><dd>{result.elapsedDays}</dd></div>
        <div><dt>Tier method</dt><dd>{result.tierMethod}</dd></div>
        <div><dt>Calculation mode</dt><dd>{result.calcMode}</dd></div>
        <div><dt>Reconciliation</dt><dd>{result.reconciliationStatus}</dd></div>
      </dl>

      {result.routingCode && (
        <div className="warning" role="status">Routing: {result.routingCode}</div>
      )}
      {result.duplicateReplay && (
        <div className="notice" role="status">Idempotent replay — no duplicate record created.</div>
      )}

      {result.tierSlices.length > 0 && (
        <div className="table-section">
          <h3>Tier slices</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Tier</th><th>Bounds</th><th>Balance</th><th>Rate</th><th>Factor</th><th>Accrual</th></tr></thead>
              <tbody>
                {result.tierSlices.map((slice) => (
                  <tr key={slice.tierIndex}>
                    <td>{slice.tierIndex}</td>
                    <td>{slice.lowerBound} – {slice.upperBound}</td>
                    <td>{slice.balance}</td>
                    <td>{formatPercent(slice.annualRate)}</td>
                    <td>{slice.dailyRateFactor}</td>
                    <td>{slice.accruedAmount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {result.intervalBreakdowns.length > 1 && (
        <div className="table-section">
          <h3>Interval breakdown</h3>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Start</th><th>End</th><th>Days</th><th>Rate</th><th>Accrual</th></tr></thead>
              <tbody>
                {result.intervalBreakdowns.map((interval) => (
                  <tr key={`${interval.startDate}-${interval.endDate}`}>
                    <td>{interval.startDate}</td>
                    <td>{interval.endDate}</td>
                    <td>{interval.days}</td>
                    <td>{formatPercent(interval.annualRate)}</td>
                    <td>{interval.accruedAmount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </section>
  );
}
