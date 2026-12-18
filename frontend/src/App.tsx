import { useState } from 'react';
import { AccrualLedger } from './components/AccrualLedger';
import { CapitalizationForm } from './components/CapitalizationForm';
import { HealthStatus } from './components/HealthStatus';
import { InterestCalculator } from './components/InterestCalculator';
import { LedgerAdjustmentForm } from './components/LedgerAdjustmentForm';

type Page = 'calculator' | 'ledger' | 'adjustment' | 'capitalization';

const pages: Array<{ id: Page; label: string }> = [
  { id: 'calculator', label: 'Calculator' },
  { id: 'ledger', label: 'Ledger' },
  { id: 'adjustment', label: 'Adjustment' },
  { id: 'capitalization', label: 'Capitalization' },
];

export default function App() {
  const [page, setPage] = useState<Page>('calculator');

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="brand-block">
          <div className="brand-mark">HSBC</div>
          <div>
            <span className="eyebrow">Open Banking System</span>
            <h1>Credit Interest Engine</h1>
          </div>
        </div>
        <HealthStatus />
      </header>

      <nav className="tab-nav" aria-label="Primary navigation">
        {pages.map((item) => (
          <button
            key={item.id}
            className={page === item.id ? 'tab active' : 'tab'}
            onClick={() => setPage(item.id)}
            type="button"
          >
            {item.label}
          </button>
        ))}
      </nav>

      <main>
        {page === 'calculator' && <InterestCalculator />}
        {page === 'ledger' && <AccrualLedger />}
        {page === 'adjustment' && <LedgerAdjustmentForm />}
        {page === 'capitalization' && <CapitalizationForm />}
      </main>

      <footer className="app-footer">
        Deterministic BigDecimal accrual • React → REST → H2 local reference
      </footer>
    </div>
  );
}
