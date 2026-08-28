# Telecom IVR — Internship Project (Vodafone-style Flow)

This repo is the **Spring Boot backend** for the Telecom IVR internship task. The
call-flow itself is built in Cisco Call Studio / CVP; the backend only handles the
business transactions and the data.

The project is delivered as **two companion artifacts** that live alongside this repo
in the final submission ZIP:

| File | What it is |
|---|---|
| `Telecom_IVR_Voice_prompts.zip` | The simplified Arabic + English voice prompts (WAV files) for the entire flow — `Welcome.wav`, `LangMenu.wav`, `MainMenu.wav`, `NoInput.wav`, `NoMatch.wav`, `MaxTries.wav`, `PhoneNumber.wav`, `RechargeAmount.wav`, `CreditCardNumber.wav`, `ExpiryDate.wav`, `SecurityCode.wav`, `RechargeSuccess.wav`, `OtherServices.wav`, `BalanceTransferNumber.wav`, `BalanceTransferAmount.wav`, `BalanceTransferSuccess.wav`, `InternetPackagesSMS.wav`, `CallToneSMS.wav`, `PromotionsSMS.wav`, `TransferringToAgent.wav`, `ThankYou.wav`. Recorded and simplified for clarity. |
| `Telecom_IVR.zip` | The Cisco Call Studio project (.cvp / exported flow) that wires the prompts to DTMF input, calls this backend at each business point, and handles the NoInput / NoMatch / max-attempts loops. |

Both ZIPs go in the **project root** (next to this `README.md`) before the final submission.

## Voice-prompt hosting

The prompts are plain WAV files served over HTTP. The Cisco VXML gateway fetches them by URL
when it needs to play a prompt. The IVR config (`audio path` / `media server URL`) points at
wherever the WAVs are hosted.

- **Production host used in this project:** **IIS (Windows)** — the simplest path on
  Windows boxes, especially when the IVR is also on Windows.
- **Anything that serves WAV over HTTP works equally well:** Apache, nginx, S3 + CloudFront,
  GitHub Pages, a Spring Boot `ResourceHandler` on a different port, etc. The prompts are
  static files; there's no server-side logic to host.

So if the deployment team prefers a Linux box or a CDN, drop the `voice-prompts/` folder
there and point the IVR's audio base URL at it. No code change here.

## How the pieces fit together

```
   caller
     │  DTMF
     ▼
┌──────────────────────────────────────────────────────────┐
│  Cisco Call Studio / CVP  (Telecom_IVR.zip)               │
│                                                          │
│  • Owns the call flow: language menu, NoInput/NoMatch,   │
│    max-attempts, transfer-to-agent, hangup                │
│  • Fetches prompts from IIS / HTTP server                 │
│    (Telecom_IVR_Voice_prompts.zip)                        │
│  • Calls the Spring backend at the 4 business points:     │
│      • POST /customer/{phone}/vip-status                  │
│      • POST /recharges                                    │
│      • POST /balance-transfers                            │
│      • POST /sms-requests                                 │
└──────────────────────────┬───────────────────────────────┘
                           │  JSON / HTTPS
                           ▼
┌──────────────────────────────────────────────────────────┐
│  Spring Boot backend  (this repo)                        │
│                                                          │
│  • Plain JdbcTemplate + SQLite, no JPA                    │
│  • Pure-computation VIP, atomic balance transfers,        │
│    PCI-hygienic recharge (cardLast4 only), recorded SMS   │
│  • One source of truth: docs/plan.md, docs/api-contract.md,│
│    docs/db.md                                             │
└──────────────────────────────────────────────────────────┘
```

## Endpoints

| Method | Path | Purpose |
|---|---|---|
| `GET`  | `/api/v1/customer/{phoneNumber}/vip-status` | VIP iff digit sum is prime |
| `POST` | `/api/v1/recharges`                         | Apply a recharge |
| `POST` | `/api/v1/balance-transfers`                 | Atomic balance transfer |
| `POST` | `/api/v1/sms-requests`                      | Record a simulated SMS request (Internet / Call Tone / Promotions) |
| `GET`  | `/api/v1/health`                            | Liveness |

The IVR drives the entire call flow; the backend just answers these 4 + health. Full shape
and rules are in `docs/api-contract.md`.

## Prerequisites

- Java 21
- Maven 3.9+
- **No database to install.** SQLite is embedded; the file `data/telecom_ivr.db` is
  created on first start.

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
the major error paths (400 invalid phone, 400 same-number transfer, 409 insufficient
balance, 400 invalid SMS topic).

## Tests

```powershell
mvn test
```

19 unit tests across `Primes`, `PhoneNumberNormalizer`, and `VipStatusService`. They
don't need any database. The phone-number validator is locked to 11 or 12 digits
(Egypt-only — see `docs/api-contract.md` §1).

## Test identities

| `testCallerNumber` (Call Studio) | `phoneNumber` (DB, normalized) | Digit sum | VIP? |
|---:|---:|---:|---|
| `201001000001` | `+201001000001` | 5 | yes |
| `201001000002` | `+201001000002` | 6 | no |
| `201001000003` | `+201001000003` | 7 | yes |
| `201001000004` | `+201001000004` | 8 | no |

The default debug number should be `201001000002` (composite digit sum, exercises the full
Main Menu). Change to `201001000001` to test the VIP fast path.

## Project layout (final)

```
Telecom-IVR/
├── README.md                           ← you are here
├── pom.xml
├── .gitignore
│
├── Telecom_IVR_Voice_prompts.zip       ← deliverable: the simplified WAV prompts
├── Telecom_IVR.zip                     ← deliverable: the Cisco Call Studio project
│
├── docs/                               (design — read first)
│   ├── plan.md                         architecture, layer responsibilities
│   ├── api-contract.md                 the 4 endpoints, the 11/12-digit phone rule, error envelope
│   └── db.md                           schema, phone normalization, PCI hygiene, concurrency
│
├── requests/ivr-samples.http           (manual REST harness)
│
├── src/
│   ├── main/
│   │   ├── java/com/ist/telecom/ivr/
│   │   │   ├── IvrApplication.java
│   │   │   ├── controller/             (5 controllers, one per endpoint group)
│   │   │   ├── dto/                    (Java records, all request/response bodies)
│   │   │   ├── exception/              (ApiException + 4 subtypes + GlobalExceptionHandler)
│   │   │   ├── model/                  (Subscriber, RechargeRecord, BalanceTransfer, SmsRequest, SmsTopic)
│   │   │   ├── repository/             (4 JdbcTemplate-backed repositories)
│   │   │   └── service/                (PhoneNumberNormalizer, Primes, VipStatusService, RechargeService, BalanceTransferService, SmsRequestService)
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── schema.sql
│   │       └── data.sql
│   └── test/
│       └── java/com/ist/telecom/ivr/service/   (19 unit tests, no DB)
```

## Submitting this project

1. Drop the two ZIPs (`Telecom_IVR_Voice_prompts.zip` and `Telecom_IVR.zip`) into this directory.
2. Zip the whole `Telecom-IVR/` directory into one archive and submit.

That's it — the backend has no DB to install, no Docker to configure, no secrets to
provision. `mvn spring-boot:run` is the whole deploy story.
