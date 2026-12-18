export interface HealthResponse {
  status: 'UP' | string;
}

export interface IntervalChangeRequest {
  effectiveDate: string;
  annualRate?: string;
  balance?: string;
}

export interface CalculationRequest {
  accountId: string;
  currency: string;
  calculationDate: string;
  nextProcessingDate: string;
  dayEndLedgerBalance: string;
  totalRelationshipBalance: string;
  openingAccruedInterest: string;
  isStaff: boolean;
  nciExemption: boolean;
  productCode?: string;
  customerGroup?: string;
  idempotencyKey?: string;
  intervalChanges?: IntervalChangeRequest[];
}

export interface TierSlice {
  tierIndex: number;
  lowerBound: string;
  upperBound: string;
  balance: string;
  annualRate: string;
  dailyRateFactor: string;
  accruedAmount: string;
}

export interface IntervalBreakdown {
  startDate: string;
  endDate: string;
  days: number;
  annualRate: string;
  accruedAmount: string;
}

export interface CalculationResponse {
  id?: string;
  accountId: string;
  calculationDate: string;
  resolvedSchemeId: string;
  dayCountMethod: 'A' | 'B' | 'C' | 'E';
  daysInYear: number;
  elapsedDays: number;
  tierMethod: 'STRAIGHT' | 'MULTI_STEP';
  calcMode: 'SIMPLE' | 'COMPOUND';
  appliedRate: string;
  dailyRateFactor: string;
  rawCalculatedAmount: string;
  dailyAccrualStored: string;
  displayAmount: string;
  interestType: 'CREDIT' | 'NCI' | 'NONE';
  reconciliationStatus: string;
  tierSlices: TierSlice[];
  intervalBreakdowns: IntervalBreakdown[];
  routingCode?: string | null;
  duplicateReplay?: boolean;
}

export interface DailyAccrual {
  accrualId: string;
  accountId: string;
  accrualDate: string;
  dayEndBalance: string;
  appliedRate: string;
  dailyFactor: string;
  accruedAmount: string;
  interestType: string;
  status: string;
}

export interface AdjustmentRequest {
  accountId: string;
  valueDate: string;
  postingDate: string;
  balanceDelta: string;
  annualRate: string;
  elapsedDays: number;
  dayCountMethod: 'A' | 'B' | 'C' | 'E';
  reasonCode: string;
  idempotencyKey: string;
}

export interface AdjustmentResponse {
  adjustmentId?: string;
  accountId: string;
  originalAccrual: string;
  revisedAccrual: string;
  deltaAmount: string;
  duplicateReplay: boolean;
}

export interface CapitalizationRequest {
  accountId: string;
  periodStart: string;
  periodEnd: string;
  idempotencyKey: string;
}

export interface CapitalizationResponse {
  accountId: string;
  openingAccrual: string;
  dailyAccruals: string;
  adjustments: string;
  capitalizedAmount: string;
  closingAccrual: string;
  reconciliationStatus: string;
  duplicateReplay: boolean;
  postingInstructionId?: string;
}

export interface ReconciliationResponse {
  accountId: string;
  openingAccrual: string;
  dailyAccruals: string;
  adjustments: string;
  capitalizedAmount: string;
  closingAccrual: string;
  reconciliationStatus: string;
}

export interface ApiErrorBody {
  code: string;
  message: string;
  details?: string[];
}
