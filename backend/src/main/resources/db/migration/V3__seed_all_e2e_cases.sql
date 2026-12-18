insert into INTEREST_SCHEME_DEF
(SCHEME_ID, VERSION_NO, SCHEME_NAME, CALC_MODE, TIER_METHOD, DAY_OPTION, BASE_RATE_CODE, FIXED_RATE, MARGIN_MULTIPLIER, MARGIN_ADDITIVE, EFFECTIVE_FROM, EFFECTIVE_TO)
values
('SCH-TC002', 1, 'TC-002 Multi-Step Simple', 'SIMPLE', 'MULTI_STEP', 'C', 'FIXED', null, 1, 0, date '2001-01-01', null),
('SCH-TC003', 1, 'TC-003 Multi-Step Compound', 'COMPOUND', 'MULTI_STEP', 'C', 'FIXED', null, 1, 0, date '2001-01-01', null),
('SCH-TC006', 1, 'TC-006 ESSA CNY 2D Matrix', 'SIMPLE', 'STRAIGHT', 'B', 'FIXED', null, 1, 0, date '2001-01-01', null),
('SCH-TC007', 1, 'TC-007 Staff Preferential', 'SIMPLE', 'STRAIGHT', 'C', 'FIXED', null, 1, 0, date '2001-01-01', null),
('SCH-TC008', 1, 'TC-008 MSA AUD Override', 'SIMPLE', 'STRAIGHT', 'B', 'FIXED', null, 1, 0, date '2001-01-01', null),
('SCH-TC009', 1, 'TC-009 EMSA USD Four-Layer', 'SIMPLE', 'STRAIGHT', 'B', 'FIXED', null, 0.9, 0, date '2001-01-01', null),
('SCH-TC010', 1, 'TC-010 Corporate USD Floor', 'SIMPLE', 'STRAIGHT', 'B', 'FIXED', null, 1, 0, date '2001-01-01', null),
('SCH-TC012', 1, 'TC-012 Method A 30/360', 'SIMPLE', 'STRAIGHT', 'A', 'FIXED', 0.06, 1, 0, date '2001-01-01', null),
('SCH-TC013', 1, 'TC-013 Method C Leap Year', 'SIMPLE', 'STRAIGHT', 'C', 'FIXED', 0.05, 1, 0, date '2001-01-01', null),
('SCH-TC014', 1, 'TC-014 Method E Fixed 365', 'SIMPLE', 'STRAIGHT', 'E', 'FIXED', 0.045, 1, 0, date '2001-01-01', null),
('SCH-TC015', 1, 'TC-015 Weekend Interval', 'SIMPLE', 'STRAIGHT', 'C', 'FIXED', 0.05, 1, 0, date '2001-01-01', null),
('SCH-TC018', 1, 'TC-018 NCI Zero Floor', 'SIMPLE', 'STRAIGHT', 'C', 'FIXED', null, 1, 0, date '2001-01-01', null);

insert into INTEREST_TIER_MATRIX
(SCHEME_ID, VERSION_NO, TIER_INDEX, TRB_LOWER, TRB_UPPER, BAL_LOWER, BAL_UPPER, BASE_RATE, MARGIN_MULTIPLIER, MARGIN_ADDITIVE, PCT_VARIANCE, BASE_SPREAD, BONUS_SPREAD, MIN_RATE, MAX_RATE)
values
('SCH-TC002', 1, 1, 0, 99999999999.99, 0, 99999.99, 0.04, 1, 0, 0, 0, 0, null, null),
('SCH-TC002', 1, 2, 0, 99999999999.99, 100000.00, 299999.99, 0.05, 1, 0, 0, 0, 0, null, null),
('SCH-TC002', 1, 3, 0, 99999999999.99, 300000.00, 499999.99, 0.07, 1, 0, 0, 0, 0, null, null),
('SCH-TC002', 1, 4, 0, 99999999999.99, 500000.00, 99999999999.99, 0.09, 1, 0, 0, 0, 0, null, null),
('SCH-TC003', 1, 1, 0, 99999999999.99, 0, 99999.99, 0.04, 1, 0, 0, 0, 0, null, null),
('SCH-TC003', 1, 2, 0, 99999999999.99, 100000.00, 299999.99, 0.05, 1, 0, 0, 0, 0, null, null),
('SCH-TC003', 1, 3, 0, 99999999999.99, 300000.00, 499999.99, 0.07, 1, 0, 0, 0, 0, null, null),
('SCH-TC003', 1, 4, 0, 99999999999.99, 500000.00, 99999999999.99, 0.09, 1, 0, 0, 0, 0, null, null),
('SCH-TC006', 1, 1, 0, 999999.99, 0, 4999.99, 0.0025, 1, 0, -1, 0, 0, null, null),
('SCH-TC006', 1, 2, 0, 999999.99, 5000.00, 99999999999.99, 0.0025, 1, 0, 0, 0, 0, null, null),
('SCH-TC006', 1, 3, 1000000.00, 99999999999.99, 0, 4999.99, 0.0025, 1, 0, -1, 0, 0.0001, null, null),
('SCH-TC006', 1, 4, 1000000.00, 99999999999.99, 5000.00, 99999999999.99, 0.0025, 1, 0, 0, 0, 0.0001, null, null),
('SCH-TC007', 1, 1, 0, 99999999999.99, 0, 4999999.99, 0.00001, 1, 0, 0, 0.01, 0, null, null),
('SCH-TC007', 1, 2, 0, 99999999999.99, 5000000.00, 99999999999.99, 0.00001, 1, 0, 0, 0, 0, null, null),
('SCH-TC008', 1, 1, 0, 99999999999.99, 0, 499999.99, 0.02575, 1, 0, 0, -0.0275, 0, 0, null),
('SCH-TC008', 1, 2, 0, 99999999999.99, 500000.00, 1499999.99, 0.025034, 1, 0, 0, -0.025, 0, null, null),
('SCH-TC008', 1, 3, 0, 99999999999.99, 1500000.00, 2999999.99, 0.02575, 1, 0, 0, -0.02, 0, null, null),
('SCH-TC008', 1, 4, 0, 99999999999.99, 3000000.00, 99999999999.99, 0.02575, 1, 0, 0, -0.01, 0, null, null),
('SCH-TC009', 1, 1, 0, 99999999999.99, 0, 99999999999.99, 0.000819, 1, 0, 0, -0.0017, 0, 0.00001, 0.001),
('SCH-TC010', 1, 1, 0, 99999999999.99, 0, 19999999.99, 0.00001, 1, 0, 0, 0, 0, null, null),
('SCH-TC010', 1, 2, 0, 99999999999.99, 20000000.00, 49999999.99, 0.0007371, 1, 0, 0, -0.0013, 0, 0.00001, null),
('SCH-TC010', 1, 3, 0, 99999999999.99, 50000000.00, 99999999999.99, 0.00001, 1, 0, 0, 0, 0, null, null),
('SCH-TC012', 1, 1, 0, 99999999999.99, 0, 99999999999.99, 0.06, 1, 0, 0, 0, 0, null, null),
('SCH-TC013', 1, 1, 0, 99999999999.99, 0, 99999999999.99, 0.05, 1, 0, 0, 0, 0, null, null),
('SCH-TC014', 1, 1, 0, 99999999999.99, 0, 99999999999.99, 0.045, 1, 0, 0, 0, 0, null, null),
('SCH-TC015', 1, 1, 0, 99999999999.99, 0, 99999999999.99, 0.05, 1, 0, 0, 0, 0, null, null),
('SCH-TC018', 1, 1, 0, 99999999999.99, 0, 99999999999.99, -0.003, 1, 0, 0, 0, 0, 0, null);

insert into ACCOUNT_INTEREST_PROFILE
(ACCOUNT_ID, CURRENCY, PRODUCT_CODE, CUSTOMER_GROUP, STAFF_IND, NCI_EXEMPT_IND, SCHEME_ID, SCHEME_OVERRIDE_ID, OVERRIDE_FROM_DATE, OVERRIDE_TO_DATE)
values
('ACC-002', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC002', null, null, null),
('ACC-003', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC003', null, null, null),
('ACC-004', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-HKD-STD-01', null, null, null),
('ACC-005', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-HKD-STD-01', null, null, null),
('ACC-006', 'CNY', 'ESSA', 'ESSA', 'N', 'N', 'SCH-TC006', null, null, null),
('ACC-007', 'HKD', 'SALARY', 'STAFF', 'Y', 'N', 'SCH-TC007', null, null, null),
('ACC-008', 'AUD', 'MSA', 'MSA', 'N', 'N', 'SCH-TC008', null, null, null),
('ACC-009', 'USD', 'EMSA', 'EMSA', 'N', 'N', 'SCH-TC009', null, null, null),
('ACC-010', 'USD', 'CORP', 'CORP', 'N', 'N', 'SCH-TC010', null, null, null),
('ACC-012', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC012', null, null, null),
('ACC-013', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC013', null, null, null),
('ACC-014', 'GBP', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC014', null, null, null),
('ACC-015', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC015', null, null, null),
('ACC-018', 'EUR', 'AVA', 'RETAIL', 'N', 'N', 'SCH-TC018', null, null, null),
('ACC-019', 'EUR', 'AVA', 'RETAIL', 'N', 'Y', 'SCH-NCI', null, null, null),
('ACC-020', 'EUR', 'AVA', 'RETAIL', 'N', 'N', 'SCH-NCI', null, null, null),
('ACC-023', 'HKD', 'AVA', 'RETAIL', 'N', 'N', 'SCH-HKD-STD-01', null, null, null);
