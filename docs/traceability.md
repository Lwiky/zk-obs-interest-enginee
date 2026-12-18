# Requirements Traceability Matrix

## Functional requirements

| Requirement | Design component | Backend tests | Frontend tests | E2E coverage |
|---|---|---|---|---|
| FR-01 | `SchemeResolutionService` | TC-006, TC-007, TC-011, override expiry tests | Calculator shows resolved scheme | Calculator journey |
| FR-02 | `RateResolutionService` | TC-008, TC-009, TC-010, TC-025, TC-026 | Calculation breakdown rate fields | Pricing/fallback journeys |
| FR-03 | `TierService` | TC-004, TC-006, matrix validation tests | Tier slice rendering | Boundary journey |
| FR-04 | `InterestCalculationEngine` | TC-001–TC-004 | Calculation breakdown | Calculator journey |
| FR-05 | `InterestCalculationEngine` | TC-001–TC-003, TC-015–TC-016 | Stored/display rendering | Calculator journey |
| FR-06 | `DayCountService` | TC-012–TC-016 | Day-count/interval rendering | Weekend split journey |
| FR-07 | `DecimalMath` | All golden cases | Decimal display tests | API/UI assertions |
| FR-08 | `NegativeCreditInterestService` | TC-017–TC-021 | NCI/error rendering | NCI and routing journeys |
| FR-09 | `BackdatedAdjustmentService` | TC-022–TC-023 | Adjustment form/duplicate state | Adjustment replay |
| FR-10 | `CapitalizationService`, `ReconciliationService` | TC-024 | Capitalization and ledger rendering | Capitalization journey |
| FR-11 | Validation, audit, unique constraints, API errors | MockMvc/repository/idempotency tests | Accessible error states | API and UI failure journeys |

## Golden test coverage

| Category | Test IDs | Primary verifier | Supplementary verifier |
|---|---|---|---|
| A — Core tiering and modes | TC-001–TC-005 | `GoldenScenarioTest` | Calculator UI and Playwright |
| B — 2D pricing and overrides | TC-006–TC-011 | `GoldenScenarioTest` | Calculation breakdown UI |
| C — Day-count and intervals | TC-012–TC-016 | `GoldenScenarioTest` | Interval breakdown UI |
| D — NCI and boundaries | TC-017–TC-021 | `GoldenScenarioTest` | NCI/error UI |
| E — Operations | TC-022–TC-026 | `GoldenScenarioTest` | Adjustment/capitalization UI |

## Acceptance evidence

- Maven unit/integration test output is the primary evidence for all 26 golden scenarios.
- Vitest output verifies UI behavior and accessibility states.
- Playwright output verifies live React → REST → H2 journeys.
- H2 database records verify immutable accrual/adjustment/posting persistence and reconciliation.
