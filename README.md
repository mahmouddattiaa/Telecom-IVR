# Telecom IVR — Backend

Spring Boot 3 / Java 21 / SQLite backend for the Vodafone IVR internship project. This is the
business API that Cisco Call Studio calls during the call flow. The call flow itself lives
in Call Studio; this backend only does the data and transactions.

> See `docs/plan.md`, `docs/api-contract.md`, and `docs/db.md` for the design.

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| `GET`  | `/api/v1/customer/{phoneNumber}/vip-status` | VIP iff digit sum is prime |
| `POST` | `/api/v1/recharges`                         | Apply a recharge |
| `POST` | `/api/v1/balance-transfers`                 | Atomic balance transfer |
| `POST` | `/api/v1/sms-requests`                      | Record a simulated SMS request |
| `GET`  | `/api/v1/health`                            | Liveness |

## Prerequisites

- Java 21
- Maven 3.9+
- **No database to install.** SQLite is embedded; the file `data/telecom_ivr.db` is created on first start.

## Run

```powershell
# from the project root
mvn spring-boot:run
```

The app binds to `:8080` by default. Override:

```powershell
$env:SERVER_PORT = 8081
mvn spring-boot:run
```

Use an in-memory DB instead of the default file (data is lost on restart, useful for tests):

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:sqlite::memory:"
mvn spring-boot:run
```

The schema (`schema.sql`) and seed data (`data.sql`) run automatically on startup. To reset,
stop the app and delete `data/telecom_ivr.db`.

## Manual smoke

`requests/ivr-samples.http` is the manual end-to-end harness — open it in VS Code or
IntelliJ and step through the calls. It covers VIP, recharge, balance transfer, SMS, and
the four major error paths (400 invalid phone, 400 same-number transfer, 409 insufficient
balance, 400 invalid SMS topic).

## Tests

```powershell
mvn test
```

Unit tests cover the pure logic — `Primes`, `PhoneNumberNormalizer`, and `VipStatusService`.
They don't need any database.

## Project layout

```
Telecom-IVR/
├── pom.xml
├── README.md
├── docs/                          (design — read first)
│   ├── plan.md
│   ├── api-contract.md
│   └── db.md
├── requests/ivr-samples.http      (manual REST harness)
└── src/
    ├── main/
    │   ├── java/com/ist/telecom/ivr/
    │   │   ├── IvrApplication.java
    │   │   ├── controller/        (5 controllers, one per endpoint group)
    │   │   ├── dto/               (Java records, all request/response bodies)
    │   │   ├── exception/         (ApiException + 4 subtypes + GlobalExceptionHandler)
    │   │   ├── model/             (Subscriber, RechargeRecord, BalanceTransfer, SmsRequest, SmsTopic)
    │   │   ├── repository/        (4 JdbcTemplate-backed repositories)
    │   │   └── service/           (PhoneNumberNormalizer, Primes, VipStatusService, RechargeService, BalanceTransferService, SmsRequestService)
    │   └── resources/
    │       ├── application.yml
    │       ├── schema.sql
    │       └── data.sql
    └── test/                       (unit tests for pure logic)
```

## Test identities

| `testCallerNumber` (Call Studio) | `phoneNumber` (DB, normalized) | Digit sum | VIP? |
|---:|---:|---:|---|
| `201001000001` | `+201001000001` | 5 | yes |
| `201001000002` | `+201001000002` | 6 | no |
| `201001000003` | `+201001000003` | 7 | yes |
| `201001000004` | `+201001000004` | 8 | no |

The default debug number should be `201001000002` (composite digit sum, exercises the full
Main Menu). Change to `201001000001` to test the VIP fast path.
