# Binding Decisions D01–D15

| ID | Binding implementation rule |
|---|---|
| D01 | Truncate intermediate factors toward zero to 14 decimals. Use the analytical 30/360 result for a full Method A 30-day month; TC-012 must produce exactly `500.00000`. |
| D02 | For multi-day compound multi-step processing, add opening accrued interest to the ledger balance and allocate it to the highest active tier slice. |
| D03 | Tier boundaries are closed currency-cent intervals, such as `[0.00, 4999.99]`, `[5000.00, 999999.99]`. Gaps and overlaps are invalid. |
| D04 | Staff salary preferential rates are assigned through `STAFF_IND = 'Y'` as a distinct staff rate plan. |
| D05 | Staff salary accounts do not receive customer relationship bonuses unless explicitly configured; double stacking is prohibited. |
| D06 | AUD workbook cases use AUD currency and AUD thresholds despite a cosmetic source header error. |
| D07 | Percentage margins on source rates are supported. |
| D08 | Tier boundary gaps in legacy configuration are defects; correct the boundary to a contiguous cent interval. |
| D09 | Fixtures use explicit static dates. Dynamic `TODAY()` evaluation is prohibited. |
| D10 | NCI is a separate customer fee charge (`NCI_CHARGE`) and is never netted against credit or overdraft interest. |
| D11 | Method A follows 30/360: 30 days per full month and 360 days per year. |
| D12 | Rate composition order is fixed: source fixing → base margin → tier variance/spread → floor/cap. |
| D13 | Golden-scenario fixtures fully specify all dates, balances, and denominators; missing values are not inferred at runtime. |
| D14 | A scheme supports at most 10 TRB tiers and 10 account-balance tiers. |
| D15 | Market fallback to prior fixing is permitted only when explicitly configured; otherwise raise a controlled pricing exception. |

## Implementation clarifications

- JSON rates are decimal fractions. `0.07` means 7%.
- `trunc14`, `trunc5`, and signed NCI truncation use `RoundingMode.DOWN` (toward zero).
- Display and payout amounts use half-up cents unless a source case explicitly names truncation and produces the same result.
- Historical PASS* observations are not acceptance oracles. The DOCX Section 5 oracles and D01–D15 decisions govern tests.
