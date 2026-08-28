# Telecom IVR — Revised Implementation Plan

> Personal internship project · Cisco Unified Call Studio/CVP · Java 21 · Spring Boot 3 · Maven · JDBC · MySQL 8

> The team lead's `README.md` is the requirements source. Anything added here is an implementation decision or an assumption to confirm, not a new team-lead requirement.

---

## 1. Architecture decision

The Cisco application and the Spring application must not both implement the call-flow state machine.

| Responsibility | Owner |
|---|---|
| Play prompts and collect DTMF | Cisco Call Studio |
| Language, NoInput, NoMatch, max retries | Cisco Call Studio |
| Current page/node and per-call temporary values | Cisco session/element data |
| Obtain the real caller identity | Telephony/CVP as ANI |
| Calculate VIP status from phone-number digit sum | Spring API |
| Recharge and balance-transfer business transactions | Spring API + MySQL |
| Record simulated SMS requests | Spring API + MySQL/logging |
| Transfer or hang up | Cisco Call Studio |

Therefore the backend does **not** expose `/calls/start`, `/calls/{id}/continue`, `/calls/{id}/input`, or `/calls/{id}`. Those endpoints would duplicate Call Studio and make two state machines that can disagree.

```mermaid
flowchart LR
    Caller --> CVP["Cisco Call Studio / CVP"]
    CVP -->|"ANI + REST requests"| API["Spring Boot API"]
    API --> DB[(MySQL)]
    API -->|"small JSON results"| CVP
```

## 2. Caller number (ANI) and debug mode

### Production behavior

The caller's phone number is ANI (Automatic Number Identification). It is supplied by the telephony environment; the API must not generate it. Call Studio can read it as `CallData.ANI`. In a CVP comprehensive deployment, Cisco also documents `_ani` as session data passed into the VXML application.

At the beginning of the flow, copy the chosen source into one application-owned session variable:

```text
session.callerNumber
```

Every later prompt and REST Client element uses `session.callerNumber`; this prevents the rest of the application from depending directly on environment-specific call data.

### Debug behavior

The local Call Studio debugger has no real incoming carrier call. When ANI is not supplied, Cisco represents it as `NA`. Use a deliberate test number so the digit sum and expected VIP result are known before the test.

Use this resolver at the start of the flow:

```text
raw ANI = CallData.ANI (or _ani in the deployed CVP integration)

if raw ANI is null, blank, or "NA":
    session.callerNumber = session.testCallerNumber if supplied
    otherwise session.callerNumber = "201001000002"
else:
    session.callerNumber = raw ANI
```

Recommended deterministic debug identities:

| Value sent to API | Digit sum | Prime? | Expected branch |
|---|---:|---:|---|
| `201001000001` | `5` | Yes | VIP → transfer |
| `201001000002` | `6` | No | Non-VIP → Main Menu |
| `201001000003` | `7` | Yes | VIP → transfer |
| `201001000004` | `8` | No | Non-VIP → Main Menu |

The E.164 digits-only form avoids URL encoding problems with `+` in a query string. The API accepts common Egyptian formats and returns normalized E.164 with the leading `+`.

If the debugger/runtime launch can pass an HTTP argument, use `testCallerNumber=201001000002`; Cisco creates matching session data from incoming HTTP name/value arguments. Otherwise create the same value with a small debug-only action (or the debugger's variable override if your installed version exposes it). Keep this override debug-only and never replace a valid production ANI.

### Phone-number inquiry branch

Option `1` does not need a REST call just to discover the number. Play `PhoneNumber.wav`, then speak `session.callerNumber` using the appropriate Say It Smart/phone-number configuration, then play `ThankYou.wav`.

The first REST call is the specified VIP calculation endpoint: `GET /api/v1/customer/{phoneNumber}/vip-status`.

## 3. Stack and dependencies

- Java 21 and Spring Boot 3.x (confirm the exact versions accepted by the mentor/environment).
- Maven.
- `spring-boot-starter-web`.
- `spring-boot-starter-validation`.
- `spring-boot-starter-jdbc` and MySQL Connector/J.
- `spring-boot-starter-test`.
- No Lombok is needed if DTOs are Java records.
- MySQL 8 for persistent demo data.

Keep the project small. The Spring backend is a business API, not a call orchestrator.

## 4. Project layout

```text
Telecom-IVR/
├── pom.xml
├── docs/
│   ├── plan.md
│   ├── api-contract.md
│   └── db.md
├── requests/
│   └── ivr-samples.http
└── src/
    ├── main/
    │   ├── java/com/ist/telecom/ivr/
    │   │   ├── IvrApplication.java
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── exception/
    │   │   ├── model/
    │   │   ├── repository/
    │   │   └── service/
    │   └── resources/
    │       ├── application.yml
    │       ├── schema.sql
    │       └── data.sql
    └── test/
        └── java/com/ist/telecom/ivr/
```

No backend `statemachine`, `NodeHandler`, prompt catalog, in-memory call-session store, or call-lifecycle controller is required.

## 5. Backend responsibilities

### VipStatusService

- Validate and normalize the phone number to digits only.
- Sum every digit in the normalized number.
- Return `vip = true` when that sum is prime; otherwise return `false`.
- This calculation does not query MySQL and does not require the phone number to be seeded.

Prime-number rules: values below `2` are not prime. For values `2` or greater, test divisors only up to the square root of the digit sum.

### RechargeService

- Validate that the subscriber exists and the amount is positive.
- Treat all payment values as fictional test data.
- Never log or persist the full card number or CVV.
- Update balance and insert the recharge record in one transaction.

### BalanceTransferService

- Validate source and target subscribers.
- Reject transfer to the same number, non-positive amounts, and insufficient balance.
- Debit source, credit target, and save the transfer record in one transaction.
- Lock or conditionally update balances so concurrent requests cannot overspend.

### SmsRequestService

- Save/log a simulated request for `INTERNET_PACKAGES`, `CALL_TONE`, or `PROMOTIONS`.
- No external SMS provider is required unless the mentor explicitly adds it.

## 6. Persistence

Persist only business data: `subscribers`, `recharge_records`, `balance_transfers`, `sms_requests`. There is no `call_sessions` table — Call Studio session data lives for the call and is discarded when the call ends. The `subscribers` table has no `is_vip` column; VIP is computed by `VipStatusService` from the phone digits.

We use **SQLite** (file-based, embedded) — no external DB server to install or run. The schema is loaded from `schema.sql` on startup; the seed data from `data.sql` is idempotent (`INSERT OR IGNORE`). All balance-changing operations are `@Transactional`; SQLite's single-writer model makes the read-then-update atomic without explicit row locks. The connection is environment-variable driven; credentials are not used (SQLite has no auth).

**All DB details — full SQL, phone-number normalization, seed data, concurrency, PCI hygiene, lifecycle, and testing — are in `docs/db.md`.**

## 7. Call Studio implementation order

1. Build the static README flow and prompts first.
2. Create session variable `callerNumber` using the ANI resolver.
3. After language selection, call `GET /api/v1/customer/{phoneNumber}/vip-status` using `session.callerNumber` in the path.
4. Store the response field `vip` as element/session data `isVip`.
5. Use a Decision element on `status_code` before reading response fields.
6. If the response is `200`, branch on `vip`.
7. Use the API only at the recharge, balance-transfer, and SMS business points.
8. Keep NoInput/NoMatch/max-tries behavior in the Cisco input elements.
9. Route Java/network exceptions and non-2xx HTTP results to a safe fallback.

Cisco's REST Client exposes `response_body` and `status_code` as element data and documents only a `done` exit state. Therefore an HTTP `400`, `404`, or `409` must be evaluated through `status_code`; a network/Java exception must be handled through an element event. Do not design the flow as if every HTTP error automatically follows an `error` connector.

Recommended REST Client defaults for the lab:

- `Accept: application/json`
- `Content-Type: application/json` on requests with a body
- Connect timeout: 3000 ms
- Read timeout: 5000 ms
- Flat JSON response fields and simple JSONPath mappings

## 8. Error/fallback policy

The README does not define backend-failure prompts. Confirm the expected behavior with the mentor. Until then, use this safe project default:

| Failure | Call Studio behavior |
|---|---|
| ANI absent in debugger | Use a deterministic test number |
| ANI absent in production | Transfer to agent |
| Invalid/missing caller number | Transfer to agent |
| Validation/business rejection | Replay a suitable prompt if one exists; otherwise transfer to agent |
| API timeout, network error, or 5xx | Transfer to agent |

Do not claim these fallback rules came from the README; they are assumptions awaiting confirmation.

## 9. Testing

### Backend tests

- VIP returns true when the digit sum is prime.
- VIP returns false when the digit sum is composite, `0`, or `1`.
- Optional leading `+` normalization and invalid phone input.
- Successful recharge and database update.
- Invalid amount/card test data.
- Successful balance transfer.
- Same-number, unknown target, and insufficient-funds transfer.
- SMS topic validation.
- No storage/logging of full card number or CVV.
- Concurrency or conditional-update test preventing negative balance.

Use repository unit tests and focused MockMvc integration tests. Prefer Testcontainers or a dedicated test database if available; never truncate the developer database.

### Call Studio tests

- Debug number with composite digit sum reaches Main Menu.
- Debug VIP number reaches transfer immediately.
- Phone inquiry speaks the session caller number.
- Arabic and English paths.
- Every valid menu choice.
- NoInput, NoMatch, and max attempts for every input element.
- API `400`, `404`, `409`, `500`, timeout, and malformed JSON.
- Every branch reaches transfer, thank-you/hang-up, or another defined safe end.

## 10. Security and scope

- Fictional numbers and payment values only.
- Never log card number or CVV; store only `card_last4`.
- No real Vodafone branding/data should be published externally without permission.
- No authentication/TLS may be acceptable for localhost internship testing only. They are not production-ready defaults.
- Do not deploy to or restart shared IST systems without approval.
- Real payment processing, real SMS, agent-routing infrastructure, PCI compliance, HA, Redis, and production hardening are out of scope.

## 11. Questions to confirm with the mentor

1. Exact Cisco CVP/Call Studio version and deployment model (standalone or comprehensive).
2. Whether the application will be tested only in Call Studio debug mode or on an actual dialed number.
3. Expected fallback when ANI is hidden/missing or the VIP-status API fails.
4. Whether recharge and SMS must be real or simulated.
5. Required Java/Spring versions, database, submission artifacts, and allowed Vodafone branding.

---

## Final implementation rule

Use one source of truth for flow state: **Cisco Call Studio**. Use Spring only for business data and transactions. Use real ANI in deployed calls and a fixed seeded test ANI in debug mode.
