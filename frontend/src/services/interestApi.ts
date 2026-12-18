import type {
  AdjustmentRequest,
  AdjustmentResponse,
  ApiErrorBody,
  CalculationRequest,
  CalculationResponse,
  CapitalizationRequest,
  CapitalizationResponse,
  DailyAccrual,
  HealthResponse,
  ReconciliationResponse,
} from '../types/interest';

const API_BASE = (import.meta.env.VITE_API_BASE ?? 'http://localhost:8090').replace(/\/$/, '');
const PREFIX = `${API_BASE}/api/v1/interest`;

export class ApiError extends Error {
  readonly code: string;
  readonly status: number;
  readonly details: string[];

  constructor(status: number, body: ApiErrorBody) {
    super(body.message);
    this.code = body.code;
    this.status = status;
    this.details = body.details ?? [];
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${PREFIX}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      'X-Actor-Id': 'web-user',
      ...(init?.headers ?? {}),
    },
  });
  const text = await response.text();
  const body = text ? JSON.parse(text) : null;
  if (!response.ok) {
    throw new ApiError(response.status, body ?? { code: 'HTTP_ERROR', message: response.statusText });
  }
  return body as T;
}

export const interestApi = {
  health: () => request<HealthResponse>('/health'),
  calculate: (payload: CalculationRequest) =>
    request<CalculationResponse>('/calculations', { method: 'POST', body: JSON.stringify(payload) }),
  accruals: (accountId: string) => request<DailyAccrual[]>(`/accounts/${encodeURIComponent(accountId)}/accruals`),
  reconciliation: (accountId: string) =>
    request<ReconciliationResponse>(`/accounts/${encodeURIComponent(accountId)}/reconciliation`),
  adjust: (payload: AdjustmentRequest) =>
    request<AdjustmentResponse>('/adjustments', { method: 'POST', body: JSON.stringify(payload) }),
  capitalize: (payload: CapitalizationRequest) =>
    request<CapitalizationResponse>('/capitalizations', { method: 'POST', body: JSON.stringify(payload) }),
};
