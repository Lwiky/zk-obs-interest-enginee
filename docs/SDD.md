# HSBC OBS Credit Interest — Software Design Document

## 1. Purpose

This document specifies the implementation design for the HSBC Open Banking System (OBS) Credit Interest reference web system. It is derived from `OBS_Credit_Interest_Functional_Spec_and_Test_Cases.docx` (FR-01–FR-11, TC-001–TC-026, D01–D15) and `OBS_Credit_Interest_Design_and_Test_Cases.pptx`.

The implementation is a deterministic, locally runnable reference system consisting of:

- React + TypeScript + Vite web UI on port `5173`.
- One Java 21 / Spring Boot 3.x microservice on port `8090`.
- H2 persistence for local development and isolated test runs.
- Playwright browser verification over the live React → REST → H2 path.

It is not a distributed production banking estate. External CIF, IPS, market-feed, and GL integrations are represented by local repositories, deterministic fixtures, and persisted posting instructions.

## 2. Architecture

```text
┌──────────────────────┐       HTTP/JSON       ┌───────────────────────┐
│ React UI (:5173)     │ ────────────────────▶ │ Spring Boot API (:8090)│
│ Calculator, Ledger,  │                       │ Validation, Engine,    │
│ Adjustment, Capital. │ ◀──────────────────── │ Persistence, Audit     │
└──────────────────────┘                       └──────────┬────────────┘
                                                          │ JDBC
                                                          ▼
                                                ┌──────────────────────┐
                                                │ H2                   │
                                                │ schemes, tiers,      │
                                                │ fixings, accruals,   │
                                                │ adjustments, posting │
                                                └──────────────────────┘
```

### Backend package layout

- `com.hsbc.obs.interest.api` — REST controllers, DTOs, exception mapping.
- `com.hsbc.obs.interest.domain` — entities and value records.
- `com.hsbc.obs.interest.engine` — deterministic calculation services.
- `com.hsbc.obs.interest.repository` — Spring Data repositories.
- `com.hsbc.obs.interest.service` — orchestration, idempotency, audit, reconciliation.

All financial arithmetic uses `BigDecimal`. IEEE-754 `float`/`double` is prohibited for financial values.

## 3. Seven-stage processing pipeline

1. **Validation and ingestion** — validate account status, currency, dates, positive/zero balance, TRB, and optional interval changes.
2. **Scheme and eligibility resolution** — account scheme override → account tier override → customer segment → product default. Overrides expire automatically after `ValidTo`.
3. **Multi-layer pricing and clamping** — source fixing or fixed rate → margin composition → tier variance/spread/bonus → floor/cap.
4. **Day-count and factor derivation** — method A/B/C/E and truncate-toward-zero 14-decimal daily factor.
5. **Tier slicing and accrual** — straight whole balance or multi-step slices; simple or daily compound mode.
6. **Multi-day interval processing** — elapsed calendar days and automatic sub-intervals when rates or balances change.
7. **Adjustments, capitalization, and reconciliation** — immutable delta journals, idempotent posting instructions, and roll-forward proof.

## 4. Domain model

| Entity | Purpose | Invariants |
|---|---|---|
| `AccountInterestProfile` | Account currency/product/customer/staff/NCI flags and override dates | One active profile per account |
| `InterestSchemeDefinition` | Calculation mode, tier method, day option, base rate, version/effective dates | Versioned and immutable once deployed |
| `InterestTierMatrix` | TRB bounds × balance bounds, spreads, variances, floor/cap | Max 10×10; closed cent intervals; no gaps/overlaps |
| `MarketRateFixing` | Benchmark fixing and optional fallback | Missing unconfigured fixing raises controlled exception |
| `DailyAccrualLedger` | Date, balance, applied rate, 14-dp factor, 5-dp accrual, type/status | Append-only |
| `InterestAdjustmentLog` | Original/revised/delta amount and unique idempotency key | Immutable; replay does not duplicate |
| `InterestPostingInstruction` | Capitalization or NCI fee instruction and unique idempotency key | Immutable and non-netted |
| `ReconciliationBalanceRecord` | Opening + accruals + adjustments − capitalized = closing | Deviation tolerance: `0.00001` |
| `AuditEvent` | Actor/action/before/after/timestamp | Append-only |

## 5. Pricing and arithmetic rules

### 5.1 Four-layer pricing

1. `R_source = MarketReferenceRate or AbsoluteFixedRate`
2. `R_base = R_source × marginMultiplier + marginAdditive`
3. `R_tier = R_base × (1 + pctVariance) + tierSpread + bonusSpread`
4. `R_final = min(max(R_tier, minRateFloor), maxRateCap)`

Rates are decimal fractions (`0.07` = 7%). A configured 90% margin multiplier means multiplication by `0.90`, as required by TC-009.

### 5.2 Precision

| Stage | Rule |
|---|---|
| Daily factor | `trunc14(rate / daysInYear)`, toward zero |
| Compound factor | `trunc14((1 + f)^N − 1)`, toward zero |
| Stored accrual | `trunc5(rawAmount)`, toward zero |
| Display/payout | `HALF_UP` to currency cents unless the source explicitly overrides |
| Method A full 30-day month | Analytical contractual accrual, yielding exactly `500.00000` for TC-012 |

`trunc` toward zero is implemented with `RoundingMode.DOWN`, preserving signed NCI behavior.

### 5.3 Tiering

- Boundaries are closed currency-cent intervals.
- Straight tiering applies the located tier rate to the full balance.
- Multi-step tiering slices from the lowest tier through the highest active tier.
- Compound multi-step processing adds opening accrued interest to the highest active slice.
- Staff salary bonus is a separate staff plan and never stacks with relationship bonuses.

### 5.4 Day-count

| Method | Numerator | Denominator |
|---|---|---|
| A | 30 days per full month | 360 |
| B | Actual days | 360 |
| C | Actual days | 365 or 366 |
| E | Actual days | Fixed 365 |

Intervals run from calculation date through `nextProcessingDate − 1`. Rate/balance changes split intervals deterministically.

## 6. Negative credit interest and routing

- NCI applies only when `dayEndLedgerBalance > 0` and applied rate is negative.
- NCI accrual is signed negative; customer fee instruction is `abs(displayAmount)` with type `NCI_CHARGE`.
- NCI is never netted against credit or debit overdraft interest.
- `nciExemption = true` clamps the applied rate to zero.
- A zero floor prevents NCI.
- A negative ledger balance generates no credit/NCI accrual and returns routing code `UNAUTHORIZED_OVERDRAFT_DETECTED`.

## 7. API design

All endpoints use `/api/v1/interest` and JSON. The authoritative machine-readable contract is `../openapi.yaml`.

- `GET /health`
- `POST /calculations`
- `GET /calculations/{calculationId}`
- `GET /accounts/{accountId}/accruals`
- `POST /adjustments`
- `POST /capitalizations`
- `GET /accounts/{accountId}/reconciliation`
- `GET /schemes`
- `GET /market-rates`

High-precision rates, factors, and raw amounts are serialized as strings. Stored/display monetary amounts may be numeric JSON decimals but are represented by `BigDecimal` internally.

### Error contract

```json
{
  "code": "VALIDATION_ERROR",
  "message": "nextProcessingDate must be after calculationDate",
  "details": []
}
```

Stable codes include `VALIDATION_ERROR`, `ACCOUNT_NOT_FOUND`, `TIER_CONFIG_INVALID`, `MARKET_FIXING_MISSING`, `UNAUTHORIZED_OVERDRAFT_DETECTED`, `IDEMPOTENCY_CONFLICT`, and `RECONCILIATION_MISMATCH`.

## 8. Persistence design

Flyway creates the schema. Local development uses a file-backed H2 database under `backend/data`; tests use an isolated in-memory database. Idempotency keys are unique constraints as well as service-level lookup keys. Duplicate requests return the original immutable result rather than inserting a second financial record.

H2 console and CORS are enabled only for localhost development.

## 9. Audit and boundary controls

Every calculation, adjustment, capitalization, rate/fixture mutation, and validation rejection writes an append-only audit event containing action, actor (when supplied by `X-Actor-Id`), timestamp, entity key, and before/after or request summary. This provides an audit trail for the local reference implementation; it is not a substitute for enterprise authentication or maker-checker workflow.

## 10. TDD strategy

1. Write JUnit golden tests for TC-001–TC-026 against the generic engine.
2. Add service-level tests for precedence, overrides, fallback, NCI, adjustment replay, and reconciliation.
3. Add MockMvc and repository tests before controller/persistence implementation.
4. Add Vitest component tests before React components.
5. Add Playwright tests for the live UI/API/H2 path.

Requirement IDs and test IDs remain in test names and the traceability matrix. Expected outputs are never hard-coded inside production code by test ID.

## 11. Non-functional boundaries

The OBS source contains targets for 10 million accounts in two hours and 50 ms p99 inquiry latency. Those production NFRs are documented requirements but are not certified by this H2 local reference implementation. Security controls are limited to validation, local CORS, audit metadata, immutable records, and idempotency.
