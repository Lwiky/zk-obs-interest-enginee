create table ACCOUNT_INTEREST_PROFILE (
  ACCOUNT_ID varchar(20) primary key,
  CURRENCY varchar(3) not null,
  PRODUCT_CODE varchar(10) not null,
  CUSTOMER_GROUP varchar(10) not null,
  STAFF_IND varchar(1) not null,
  NCI_EXEMPT_IND varchar(1) not null,
  SCHEME_ID varchar(20) not null,
  SCHEME_OVERRIDE_ID varchar(20),
  OVERRIDE_FROM_DATE date,
  OVERRIDE_TO_DATE date
);

create table INTEREST_SCHEME_DEF (
  SCHEME_ID varchar(20) not null,
  VERSION_NO integer not null,
  SCHEME_NAME varchar(50) not null,
  CALC_MODE varchar(10) not null,
  TIER_METHOD varchar(10) not null,
  DAY_OPTION varchar(1) not null,
  BASE_RATE_CODE varchar(20) not null,
  FIXED_RATE numeric(19,9),
  MARGIN_MULTIPLIER numeric(19,9) not null,
  MARGIN_ADDITIVE numeric(19,9) not null,
  EFFECTIVE_FROM date not null,
  EFFECTIVE_TO date,
  primary key (SCHEME_ID, VERSION_NO)
);

create table INTEREST_TIER_MATRIX (
  TIER_ID uuid default random_uuid() primary key,
  SCHEME_ID varchar(20) not null,
  VERSION_NO integer not null,
  TIER_INDEX integer not null,
  TRB_LOWER numeric(18,2) not null,
  TRB_UPPER numeric(18,2) not null,
  BAL_LOWER numeric(18,2) not null,
  BAL_UPPER numeric(18,2) not null,
  BASE_RATE numeric(19,9) not null,
  MARGIN_MULTIPLIER numeric(19,9) not null,
  MARGIN_ADDITIVE numeric(19,9) not null,
  PCT_VARIANCE numeric(19,9) not null,
  BASE_SPREAD numeric(19,9) not null,
  BONUS_SPREAD numeric(19,9) not null,
  MIN_RATE numeric(19,9),
  MAX_RATE numeric(19,9)
);

create table MARKET_RATE_FIXING (
  RATE_CODE varchar(20) not null,
  FIXING_DATE date not null,
  TENOR varchar(10) not null,
  APPLIED_RATE numeric(19,9),
  STATUS varchar(10) not null,
  FALLBACK_RATE_CODE varchar(20),
  primary key (RATE_CODE, FIXING_DATE)
);

create table DAILY_ACCRUAL_LEDGER (
  ACCRUAL_ID uuid primary key,
  ACCOUNT_ID varchar(20) not null,
  ACCRUAL_DATE date not null,
  DAY_END_BALANCE numeric(18,2) not null,
  APPLIED_RATE numeric(19,9) not null,
  DAILY_FACTOR numeric(19,14) not null,
  RAW_AMOUNT numeric(38,14) not null,
  ACCRUED_AMOUNT numeric(18,5) not null,
  DISPLAY_AMOUNT numeric(18,2) not null,
  INTEREST_TYPE varchar(10) not null,
  DAY_OPTION varchar(1) not null,
  TIER_METHOD varchar(10) not null,
  CALC_MODE varchar(10) not null,
  SCHEME_ID varchar(20) not null,
  DAYS_IN_YEAR integer not null,
  ELAPSED_DAYS integer not null,
  RECONCILIATION_STATUS varchar(15) not null,
  ROUTING_CODE varchar(40),
  IDEMPOTENCY_KEY varchar(64) not null unique,
  TIER_SLICES_JSON clob not null,
  INTERVAL_JSON clob not null
);

create table INTEREST_ADJUSTMENT_LOG (
  ADJUSTMENT_ID uuid primary key,
  ACCOUNT_ID varchar(20) not null,
  VALUE_DATE date not null,
  POSTING_DATE date not null,
  ORIGINAL_ACCRUAL numeric(18,5) not null,
  REVISED_ACCRUAL numeric(18,5) not null,
  DELTA_AMOUNT numeric(18,5) not null,
  IDEMPOTENCY_KEY varchar(64) not null unique,
  REASON_CODE varchar(20) not null
);

create table INTEREST_POSTING_INSTRUCTION (
  INSTRUCTION_ID uuid primary key,
  ACCOUNT_ID varchar(20) not null,
  PERIOD_START date not null,
  PERIOD_END date not null,
  TOTAL_INTEREST numeric(18,2) not null,
  POSTING_TYPE varchar(15) not null,
  IDEMPOTENCY_KEY varchar(64) not null unique,
  STATUS varchar(15) not null
);

create table RECONCILIATION_BALANCE (
  ACCOUNT_ID varchar(20) primary key,
  OPENING_ACCRUAL numeric(18,5) not null,
  DAILY_ACCRUALS numeric(18,5) not null,
  ADJUSTMENTS numeric(18,5) not null,
  CAPITALIZED_AMOUNT numeric(18,5) not null,
  CLOSING_ACCRUAL numeric(18,5) not null,
  RECONCILIATION_STATUS varchar(15) not null
);

create table AUDIT_EVENT (
  EVENT_ID uuid primary key,
  ACTION varchar(50) not null,
  ACTOR varchar(50) not null,
  ENTITY_KEY varchar(100) not null,
  DETAILS clob not null,
  EVENT_TIMESTAMP timestamp not null
);
