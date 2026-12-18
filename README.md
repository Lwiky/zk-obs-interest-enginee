# HSBC OBS Credit Interest Web System

A local reference implementation of the Open Banking System (OBS) credit-interest design, built with:

- React 19, TypeScript, Vite, Vitest and Testing Library
- Java 21, Spring Boot 3.5, Spring Web/Validation/JPA
- Flyway-managed H2 database
- Playwright live browser E2E tests

The implementation follows SDD (Software Design Document + specification-driven development) and TDD. The source specifications are:

- `OBS_Credit_Interest_Functional_Spec_and_Test_Cases.docx`
- `OBS_Credit_Interest_Design_and_Test_Cases.pptx`

Implementation specifications are in [`docs/`](docs):

- [`docs/SDD.md`](docs/SDD.md)
- [`docs/acceptance-spec.md`](docs/acceptance-spec.md)
- [`docs/decisions.md`](docs/decisions.md)
- [`docs/traceability.md`](docs/traceability.md)
- [`openapi.yaml`](openapi.yaml)

## Prerequisites

### Java and Maven

This environment has Homebrew OpenJDK installed but `java` is not linked onto PATH. Use:

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

On other machines, any Java 21+ runtime with Maven 3.9+ should work. The project compiles with `--release 21`.

### Node

Node 22.12+ or 24+ is recommended. Node 25 also runs the current dependency set with an engine warning. Install frontend dependencies with:

```bash
cd frontend
npm install
```

### Playwright

```bash
cd e2e
npm install
npx playwright install chromium
```

## Run the system

### 1. Backend

```bash
cd backend
export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
mvn -s .mvn/settings.xml spring-boot:run
```

The service starts on [http://localhost:8090](http://localhost:8090).

- Health: [GET /api/v1/interest/health](http://localhost:8090/api/v1/interest/health)
- H2 console: [http://localhost:8090/h2-console](http://localhost:8090/h2-console)
- JDBC URL: `jdbc:h2:file:./data/obs-interest;AUTO_SERVER=TRUE`
- User: `sa`, password: blank

The included `.mvn/settings.xml` only selects a public Maven mirror for faster dependency downloads; it does not change dependency versions.

### 2. Frontend

```bash
cd frontend
VITE_API_BASE=http://localhost:8090 npm run dev
```

Open [http://localhost:5173](http://localhost:5173).

### 3. E2E

With both services running:

```bash
cd e2e
API_BASE_URL=http://localhost:8090 UI_BASE_URL=http://localhost:5173 npm test
```

### Port collision override

If other local projects already occupy the default ports, run the same workspace services on explicit alternatives:

```bash
cd backend
mvn -s .mvn/settings.xml spring-boot:run \
  -Dspring-boot.run.arguments="--server.port=8092"

cd ../frontend
VITE_API_BASE=http://localhost:8092 npm run dev -- --host 127.0.0.1 --port 5176

cd ../e2e
API_BASE_URL=http://localhost:8092 UI_BASE_URL=http://127.0.0.1:5176 npm test
```

## Demo scenarios

| Account | Scenario |
|---|---|
| `ACC-001` | TC-001 straight HKD simple interest: `172.60273` stored, `172.60` display |
| `ACC-016` | Weekend rate split: `10.95890 + 27.39726 = 38.35616` |
| `ACC-017` | NCI: signed `-1.36986`, separate `1.37` fee |
| `ACC-021` | Negative balance routing with zero credit accrual |
| `ACC-022` | Backdated adjustment delta `20.54794` |
| `ACC-024` | Capitalization proof: `1000 + 100 + 20 − 1120 = 0.00000` |
| `ACC-025` | Missing USDTD2 fixing with configured USDTDR fallback |
| `ACC-026` | Rate cap enforcement at 6% |

## Sample TC-001 request

```bash
curl -X POST http://localhost:8090/api/v1/interest/calculations \
  -H 'Content-Type: application/json' \
  -d '{
    "accountId": "ACC-001",
    "currency": "HKD",
    "calculationDate": "2001-02-03",
    "nextProcessingDate": "2001-02-05",
    "dayEndLedgerBalance": "450000.00",
    "totalRelationshipBalance": "450000.00",
    "openingAccruedInterest": "1000.00000",
    "isStaff": false,
    "nciExemption": false,
    "idempotencyKey": "README-TC-001"
  }'
```

Expected response fields include:

```json
{
  "resolvedSchemeId": "SCH-HKD-STD-01",
  "dailyRateFactor": "0.00019178082191",
  "dailyAccrualStored": "172.60273",
  "displayAmount": "172.60",
  "interestType": "CREDIT",
  "reconciliationStatus": "BALANCED"
}
```

## Test commands

### Backend

```bash
cd backend
export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
mvn -s .mvn/settings.xml test
```

Current coverage:

- 26 golden OBS scenarios (TC-001–TC-026)
- REST/H2 integration tests for health, TC-001, adjustment replay, capitalization replay, fallback, NCI and API errors

### Frontend

```bash
cd frontend
npm test
npm run build
```

Current coverage: calculator payload/result/error/NCI rendering, ledger/reconciliation rendering, adjustment duplicate replay, and capitalization proof.

### All verification

```bash
cd backend && mvn -s .mvn/settings.xml test
cd ../frontend && npm test && npm run build
cd ../e2e && npm install && npm test
```

## Financial precision rules

- Annual rates are decimal fractions: `0.07` = 7%.
- All financial arithmetic uses Java `BigDecimal`.
- Daily and compound factors truncate toward zero at 14 decimals.
- Stored accruals truncate toward zero at 5 decimals.
- Display/payout uses half-up cents.
- Method A full 30-day month uses the analytical 30/360 contractual amount.
- NCI remains a separate signed accrual and positive customer fee; no netting occurs.

## Local reference boundaries

- External CIF, IPS, market feeds and GL posting execution are represented by deterministic local fixtures and persisted posting instructions.
- H2 file persistence is for local development; tests use an isolated in-memory database.
- Audit metadata is append-only, but this is not a substitute for enterprise SSO, authorization or maker-checker workflow.
- Production NFR targets from the OBS specification are documented but not certified on this local H2 implementation.
