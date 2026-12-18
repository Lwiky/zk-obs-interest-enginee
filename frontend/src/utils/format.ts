export function formatPercent(decimalRate: string): string {
  const value = Number(decimalRate);
  if (!Number.isFinite(value)) return decimalRate;
  return `${(value * 100).toFixed(5).replace(/\.?0+$/, '')}%`;
}

export function formatSignedAmount(value: string): string {
  return value.startsWith('-') ? value : `+${value}`;
}

export function typeLabel(type: string): string {
  if (type === 'NCI') return 'NCI fee';
  if (type === 'CREDIT') return 'Credit interest';
  return 'No accrual';
}
