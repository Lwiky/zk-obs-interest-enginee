# Acceptance Specifications — FR-01–FR-11 and TC-001–TC-026

Each scenario is expressed as an executable assertion. Golden amounts use the authoritative DOCX Section 5 values. Decimal factors use truncation toward zero.

## Functional requirement acceptance

| ID | Acceptance criterion |
|---|---|
| FR-01 | Given profile determinants, when a calculation is requested, the engine resolves precedence as account scheme override → account tier override → customer segment → product default, and automatically expires overrides after `ValidTo`. |
| FR-02 | Given a source fixing and pricing configuration, the engine composes base rate, margin, variance/spread/bonus, then applies configured floor and cap. |
| FR-03 | Given TRB and account balance, the engine locates exactly one valid cell in a contiguous 2D matrix of at most 10×10 tiers. |
| FR-04 | Given a scheme tier method, straight mode prices 100% of the balance at one tier and multi-step mode sums independently priced slices. |
| FR-05 | Given simple or compound mode, the engine uses linear `basis × N × f` or truncated compound factor `(1+f)^N−1`, with opening accrual in the highest active compound slice. |
| FR-06 | Given day method A/B/C/E and processing dates, the engine derives the correct numerator/denominator and splits intervals on effective changes. |
| FR-07 | Given any valid calculation, factors use 14-dp truncation, stored amounts 5-dp truncation, and display/payout cents per the precision contract. |
| FR-08 | Given a positive balance and negative rate, NCI creates a signed accrual and separate positive fee; exemptions/floors prevent NCI; negative balances route out of the credit engine without netting. |
| FR-09 | Given a backdated value transaction, the engine replays affected dates and appends a delta journal with a unique idempotency key; replay creates no duplicate. |
| FR-10 | Given opening accrual, daily accruals, adjustments, and capitalization, the engine proves `opening + accruals + adjustments − capitalized = closing` and emits an idempotent posting instruction. |
| FR-11 | Given a mutation or calculation, the engine persists audit metadata and enforces validation, immutability, and idempotency controls. Production throughput/latency targets remain documented but uncertified locally. |

## Golden scenarios

| TC | Scenario / setup | Required assertion |
|---|---|---|
| TC-001 | HKD `450000`, 2 days, Method C `/365`, straight T3 `0.07`; opening accrual `1000` | factor `0.00019178082191`; stored `172.60273`; display `172.60`; type `CREDIT` |
| TC-002 | HKD `450000`, multi-step slices `100000@0.04`, `200000@0.05`, `150000@0.07`, 2 days `/365` | factors `0.00010958904109`, `0.00013698630136`, `0.00019178082191`; stored `134.24657`; display `134.25` |
| TC-003 | HKD `451000` compound basis (`450000 + 1000 opening`), slices `99999.99@0.04`, `200000@0.05`, `151000.01@0.07`, 2 days | compound factors `0.00021919009190`, `0.00027399136800`, `0.00038359842370`; stored `134.64064`; display `134.64` |
| TC-004 | Boundary balances `99999.99` and `100000`, Method C `/365`, 1 day | `99999.99` selects T1 `0.04` and stores `10.95890`; `100000` selects T2 `0.05` and stores `13.69863` |
| TC-005 | Balance `0.00`, any positive rate, 1 day | stored `0.00000`; display `0.00`; no error |
| TC-006 | ESSA CNY 2D matrix, base `0.0025`, Method B `/360`, 1 day | Q1 rate `0`; Q2 on `50000` stores `0.34722`; Q3 on `4000` stores `0.00111`; Q4 on `50000` stores `0.36111` |
| TC-007 | Staff HKD base `0.00001`, preferential spread `0.01` below 5m; no stacking | at `500000` rate `0.01001`, factor `/365 = 0.00002742465753`; at `6000000` rate `0.00001`, factor `0.00000002739726` |
| TC-008 | AUD four tiers, ONAUBD `0.02575`, spreads `-0.0275/-0.025/-0.02/-0.01`; T2 account override source `0.025034` | effective rates `0`, `0.000034`, `0.00575`, `0.01575`; T1 floored at zero |
| TC-009 | USD `100000`; USDTD2 `0.000819`, margin multiplier `0.90`, spread `-0.0017`, floor `0.00001`, cap `0.001`, Method B `/360`, 1 day | final rate `0.00001`; stored `0.00277`; audit marks floor application |
| TC-010 | USD corporate `35000000`, located T2, derived negative rate floored to `0.00001`, Method B `/360`, 1 day | applied rate `0.00001`; stored `0.97222` |
| TC-011 | HKD `100000`, scheme override `0.06` valid through 2026-12-31; default `0.04` on 2027-01-01, Method C `/365` | 2026-12-31 stores `16.43835`; 2027-01-01 stores `10.95890` under default scheme |
| TC-012 | Method A full 30-day month, HKD `100000`, rate `0.06` | analytical stored `500.00000`; display `500.00` |
| TC-013 | Method C HKD `100000`, rate `0.05`, 1 day | non-leap `/365` factor `0.00013698630136`, stored `13.69863`; leap `/366` factor `0.00013661202185`, stored `13.66120` |
| TC-014 | Method E leap date, GBP `100000`, rate `0.045`, 1 day | denominator fixed `365`; factor `0.00012328767123`; stored `12.32876`; display `12.33` |
| TC-015 | Friday–Monday, HKD `100000`, rate `0.05`, Method C `/365`, 3 days | stored `41.09589`; display `41.10` |
| TC-016 | Friday 1 day `0.04`, weekend 2 days `0.05`, HKD `100000`, Method C `/365` | subtotals `10.95890` + `27.39726`; total stored `38.35616`; display `38.36` |
| TC-017 | EUR `100000`, rate `-0.005`, Method C `/365`, 1 day, no exemption/floor | factor `-0.00001369863013`; signed stored `-1.36986`; separate customer fee `1.37`; type `NCI` |
| TC-018 | Derived rate `-0.003`, configured floor `0`, positive EUR balance | applied rate `0`; stored NCI `0.00000` |
| TC-019 | EUR `100000`, rate `-0.005`, `nciExemption=true` | applied rate clamped to `0`; accrual `0.00000`; audit reason `EXEMPTION_APPLIED` |
| TC-020 | Day 1 EUR `+100000 @ -0.005`, day 2 EUR `-20000` debit OD `0.08` | day 1 NCI fee `1.37`; day 2 debit charge `4.38` routed separately; no cross-netting |
| TC-021 | HKD `-20000`, no overdraft eligibility | credit accrual `0.00000`; routing/error code `UNAUTHORIZED_OVERDRAFT_DETECTED` |
| TC-022 | Backdated deposit delta `+50000`, 3 days, rate `0.05`, Method C `/365` | factor `0.00013698630136`; delta stored `+20.54794`; adjustment recorded on posting date |
| TC-023 | Replay TC-022 with same idempotency key | first adjustment `20.54794`; replay returns original result and inserts zero duplicate adjustments |
| TC-024 | Opening `1000`, daily accruals `100`, adjustments `20`, capitalization `1120` | closing accrual `0.00000`; reconciliation `BALANCED`; idempotent posting instruction |
| TC-025 | Missing USDTD2 fixing with configured fallback USDTDR `0.00001` | fallback triggered; applied rate `0.00001`; audit warning; without configured fallback raise `MARKET_FIXING_MISSING` |
| TC-026 | Base `0.0475` + spread `0.015` = `0.0625`, cap `0.06`, HKD `100000`, Method C `/365`, 1 day | applied rate `0.06`; stored `16.43835` |

## API and UI acceptance

- Health returns `UP` on port `8090`.
- TC-001 through the UI displays `172.60273` stored and `172.60` display.
- Duplicate adjustment and capitalization requests visibly report `duplicateReplay=true` and do not create duplicate records.
- Reconciliation visibly proves TC-024 closing accrual `0.00000`.
- API validation and domain errors surface accessible messages without exposing stack traces.
