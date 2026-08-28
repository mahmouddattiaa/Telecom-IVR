# Telecom IVR — Revised API Contract (v1)

> Cisco Call Studio integration · Java 21 · Spring Boot 3 · JSON

This contract exposes telecom business operations. It does not reproduce the Cisco call flow or keep an API-side call session.

---

**Base URL:** `/api/v1`  
**Request/response media type:** `application/json; charset=UTF-8`

## 1. Caller identity contract

The caller phone number comes from Cisco call data (ANI), not from this API.

- Production Call Studio source: `CallData.ANI` (or the CVP-provided `_ani` session value, depending on deployment).
- Debug source: fixed deterministic `testCallerNumber`, because a local debug run may have `ANI = NA`.
- This project is **Egypt-only**. Phone numbers are always 11 or 12 digits:
  - **11 digits** = Egyptian national (e.g. `01001000002`). This is the format Cisco collects via DTMF, so it's what the balance-transfer request body will carry.
  - **12 digits** = E.164 international with the `+20` Egypt country code (e.g. `201001000002` or `+201001000002`).
- Any other length is rejected with `400 VALIDATION_FAILED`. The backend stores the canonical 12-digit E.164 form (`+201001000002`).
- Recommended value sent by Call Studio: digits only, without the leading `+`, for example `201001000002`.

The `Phone Number Inquiry` branch does not call an endpoint to discover the caller number. It speaks the resolved Call Studio session value. The first API call calculates VIP status from that number's digit sum.

## 2. Enums

| Field | Values |
|---|---|
| `smsTopic` | `INTERNET_PACKAGES`, `CALL_TONE`, `PROMOTIONS` |
| `transactionStatus` | `SUCCESS` |
| `smsStatus` | `ACCEPTED` |
| `errorCode` | `VALIDATION_FAILED`, `SUBSCRIBER_NOT_FOUND`, `INSUFFICIENT_BALANCE`, `INTERNAL_ERROR` |

## 3. Endpoints

### 3.1 `GET /api/v1/customer/{phoneNumber}/vip-status`

Calculate whether the customer is VIP from the caller phone number.

Path parameter:

- `phoneNumber` (required; send digits only from Call Studio, for example `201001000001`)

Call Studio example:

```http
GET /api/v1/customer/201001000001/vip-status
Accept: application/json
```

Response `200 OK`:

```json
{
  "phoneNumber": "201001000001",
  "digitSum": 5,
  "vip": true
}
```

Calculation:

```text
2 + 0 + 1 + 0 + 0 + 1 + 0 + 0 + 0 + 0 + 0 + 1 = 5
5 is prime
vip = true
```

Rules:

- Ignore an optional leading `+` during normalization, but Call Studio should send digits only in the path.
- Sum all digits in the normalized phone number.
- A digit sum below `2` is not prime.
- For a sum of `2` or greater, the customer is VIP only when the sum has no divisor other than `1` and itself.
- This endpoint is computed and does not query the subscriber table.

Call Studio JSONPath mappings:

| JSONPath | Suggested destination |
|---|---|
| `$.phoneNumber` | element data for logging/debugging |
| `$.digitSum` | element data for logging/debugging |
| `$.vip` | session data `isVip` |

Errors: `400` for an empty value, non-digit characters after normalization, or an unsupported phone-number length.

### 3.2 `POST /api/v1/recharges`

Apply a fictional/test recharge to the calling subscriber.

Request:

```json
{
  "phoneNumber": "201001000002",
  "amount": 100.00,
  "cardNumber": "4111111111111111",
  "expiry": "1227",
  "cvv": "123"
}
```

Rules:

- `amount` must be greater than zero and have at most two decimal places.
- Payment fields are fictional test values only.
- The server must never log or persist the full `cardNumber` or `cvv`; it stores `cardLast4` only.
- `expiry` uses `MMYY` because it is easy to collect as four DTMF digits.

Response `201 Created`:

```json
{
  "transactionId": 101,
  "phoneNumber": "+201001000002",
  "amount": 100.00,
  "newBalance": 150.00,
  "status": "SUCCESS"
}
```

The backend generates `transactionId`; Call Studio does not generate a subscriber number or transaction number.

Errors: `400` invalid input; `404` subscriber not found; `500` unexpected failure.

### 3.3 `POST /api/v1/balance-transfers`

Transfer balance from the caller's ANI subscriber to another subscriber.

Request:

```json
{
  "fromPhoneNumber": "201001000002",
  "toPhoneNumber": "201001000003",
  "amount": 25.00
}
```

Rules:

- Both `phoneNumber` fields **must be exactly 11 (Egyptian national) or 12 (E.164 `+20…`) digits** — see §1. The `toPhoneNumber` is what the caller enters via DTMF (11-digit national form like `01001000003`). The `fromPhoneNumber` is the caller's own number and is normally sent in the same 11-digit form by Call Studio.
- Both subscribers must exist.
- Source and target must be different.
- Amount must be positive and no greater than the source balance.
- Debit, credit, and transaction insert occur atomically.

Response `201 Created`:

```json
{
  "transactionId": 201,
  "fromPhoneNumber": "+201001000002",
  "toPhoneNumber": "+201001000003",
  "amount": 25.00,
  "sourceNewBalance": 25.00,
  "status": "SUCCESS"
}
```

Errors: `400` invalid input/same number; `404` subscriber not found; `409 INSUFFICIENT_BALANCE`; `500` unexpected failure.

### 3.4 `POST /api/v1/sms-requests`

Record a simulated request for the SMS branches in the README.

Request:

```json
{
  "phoneNumber": "201001000002",
  "topic": "INTERNET_PACKAGES"
}
```

Response `202 Accepted`:

```json
{
  "smsRequestId": 301,
  "phoneNumber": "+201001000002",
  "topic": "INTERNET_PACKAGES",
  "status": "ACCEPTED"
}
```

This endpoint records/logs the request only. It does not claim that a real provider delivered an SMS.

Errors: `400` invalid input/topic; `404` subscriber not found; `500` unexpected failure.

### 3.5 `GET /api/v1/health`

Response `200 OK`:

```json
{
  "status": "UP"
}
```

This is an application liveness check, not a count of active calls; the backend does not own call sessions.

## 4. Error response

All non-2xx business/API responses use one flat envelope:

```json
{
  "errorCode": "SUBSCRIBER_NOT_FOUND",
  "message": "Subscriber was not found",
  "traceId": "9df886f1b3f84a8e",
  "timestamp": "2026-08-26T03:50:00Z"
}
```

| HTTP status | Meaning |
|---|---|
| `400 Bad Request` | Invalid/missing field, non-Egyptian phone number, or phone number not 11/12 digits |
| `404 Not Found` | Source/target subscriber does not exist |
| `409 Conflict` | Insufficient balance |
| `500 Internal Server Error` | Unexpected backend failure |

Messages must not contain card data, CVV, SQL text, stack traces, or internal secrets.

## 5. Cisco REST Client handling

Cisco REST Client provides `status_code` and `response_body` element data. After every REST call:

1. Check `status_code` with a Decision element.
2. Parse/move JSON fields only for the expected 2xx status.
3. Route `400`, `404`, and `409` to the appropriate business fallback.
4. Route `500`, unexpected codes, malformed responses, and Java/network exceptions to the integration-failure fallback.

Do not send NoInput or NoMatch to the API. Cisco input elements own those events and their retry counters.

## 6. End-to-end mappings

| README branch | Call Studio input/source | API call | Success behavior |
|---|---|---|---|
| VIP check | `session.callerNumber` | `GET /customer/{phoneNumber}/vip-status` | `vip=true` → transfer; otherwise Main Menu |
| Phone number inquiry | `session.callerNumber` | None | Speak caller number, then Thank You |
| Recharge | Amount + card DTMF + caller number | `POST /recharges` | Play `RechargeSuccess.wav` |
| Balance transfer | Target + amount DTMF + caller number | `POST /balance-transfers` | Play `BalanceTransferSuccess.wav` |
| Internet packages | Caller number + fixed topic | `POST /sms-requests` | Play `InternetPackagesSMS.wav` |
| Call tone | Caller number + fixed topic | `POST /sms-requests` | Play `CallToneSMS.wav` |
| Promotions | Caller number + fixed topic | `POST /sms-requests` | Play `PromotionsSMS.wav` |

## 7. Call Studio test identities

| `testCallerNumber` | Digit sum | Expected result |
|---|---:|---|
| `201001000001` | `5` | VIP = `true` |
| `201001000002` | `6` | VIP = `false` |
| `201001000003` | `7` | VIP = `true` |
| `201001000004` | `8` | VIP = `false` |

The default debug value should be `201001000002`, because its composite digit sum permits testing the full Main Menu. Change it deliberately to `201001000001` to test the VIP transfer path. Do not generate a random number because the expected branch should be known before each test.

---

## Contract assumptions requiring mentor confirmation

1. Recharge, balance transfer, and SMS are simulated, not integrations with real Vodafone/payment/SMS systems.
2. API/server-failure paths transfer to an agent when no dedicated error prompt exists.
3. The backend may use Java 21, Spring Boot 3, and MySQL 8.
4. No authentication/TLS is used for localhost testing only.
