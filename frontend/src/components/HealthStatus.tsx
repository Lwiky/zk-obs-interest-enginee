import { useEffect, useState } from 'react';
import { interestApi } from '../services/interestApi';

export function HealthStatus() {
  const [status, setStatus] = useState<'UP' | 'DOWN' | 'CHECKING'>('CHECKING');

  useEffect(() => {
    let mounted = true;
    interestApi
      .health()
      .then((health) => mounted && setStatus(health.status === 'UP' ? 'UP' : 'DOWN'))
      .catch(() => mounted && setStatus('DOWN'));
    return () => {
      mounted = false;
    };
  }, []);

  return (
    <div className={`health health-${status.toLowerCase()}`} data-testid="health-status">
      <span className="health-dot" aria-hidden="true" />
      <span>{status === 'CHECKING' ? 'Checking API…' : `API ${status}`}</span>
    </div>
  );
}
