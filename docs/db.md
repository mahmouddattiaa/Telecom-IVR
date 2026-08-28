# Database — schema, access, and handling

> Companion to `plan.md` (architecture) and `api-contract.md` (HTTP shape). This doc owns everything DB-related. Read it before changing the schema, the connection config, or the way phone numbers / card data are handled.

---

## 1. Choice

- **DB:** SQLite (file-based, embedded).
- **Driver:** `org.xerial:sqlite-jdbc:3.45.3.0` (self-contained — no native install).
- **Access:** plain `JdbcTemplate`. No JPA, no `NamedParameterJdbcTemplate`, no exotic types. SQL stays visible.
- **Storage location:** `./data/telecom_ivr.db` relative to the working directory (created on first start).
- **In-memory alternative:** `jdbc:sqlite::memory:` via `SPRING_DATASOURCE_URL`. Useful for tests; loses data on restart.

## 2. Connection

Environment-variable driven, with convenient local-development defaults:

| Property | Env var | Default |
|---|---|---|
| `spring.datasource.url` | `SPRING_DATASOURCE_URL` | `jdbc:sqlite:./data/telecom_ivr.db` |
| `spring.datasource.driver-class-name` | — | `org.sqlite.JDBC` |
| Hikari `connection-init-sql` | — | `PRAGMA foreign_keys = ON` |

SQLite ignores `username` / `password` (anyone can connect), so we don't set them.

`PRAGMA foreign_keys = ON` is set on every new connection from the pool. SQLite has FK enforcement **OFF by default**, so without this the foreign keys in our schema would be no-ops.

## 3. Schema

Four tables, defined in `src/main/resources/schema.sql`. Spring Boot runs the file on startup via `spring.sql.init.mode=always`.

```sql
CREATE TABLE IF NOT EXISTS subscribers (
    phone_number TEXT              NOT NULL,
    balance      NUMERIC(10, 2)    NOT NULL,
    created_at   TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (phone_number),
    CHECK (balance >= 0)
);

CREATE TABLE IF NOT EXISTS recharge_records (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    phone_number TEXT              NOT NULL,
    amount       NUMERIC(10, 2)    NOT NULL,
    card_last4   CHAR(4)           NOT NULL,
    status       TEXT              NOT NULL DEFAULT 'SUCCESS',
    created_at   TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (phone_number) REFERENCES subscribers(phone_number),
    CHECK (amount > 0),
    CHECK (status = 'SUCCESS')
);

CREATE TABLE IF NOT EXISTS balance_transfers (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    from_phone  TEXT              NOT NULL,
    to_phone    TEXT              NOT NULL,
    amount      NUMERIC(10, 2)    NOT NULL,
    status      TEXT              NOT NULL DEFAULT 'SUCCESS',
    created_at  TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (from_phone) REFERENCES subscribers(phone_number),
    FOREIGN KEY (to_phone)   REFERENCES subscribers(phone_number),
    CHECK (from_phone <> to_phone),
    CHECK (amount > 0),
    CHECK (status = 'SUCCESS')
);

CREATE TABLE IF NOT EXISTS sms_requests (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    phone_number TEXT              NOT NULL,
    topic        TEXT              NOT NULL,
    status       TEXT              NOT NULL DEFAULT 'ACCEPTED',
    created_at   TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (phone_number) REFERENCES subscribers(phone_number),
    CHECK (status = 'ACCEPTED')
);
```

### Notes

- **No `is_vip` column.** VIP is computed by `VipStatusService` from the phone digits (digit sum is prime → VIP). Adding the column back is a deliberate decision, not a default.
- **No `call_sessions` table.** Call Studio owns call lifecycle; the backend has no session state.
- **`CHECK (balance >= 0)`** is a backstop. The application enforces it via SQLite's single-writer write lock inside the `@Transactional` boundary, so a CHECK violation is a real bug, not a normal failure mode.
- **Recharge and transfer tables store successes only.** A rejected operation rolls back and does not leave an "attempted" row. The `status` checks keep the schema aligned with the v1 API contract.
- **`CHAR(4)` for `card_last4`** is fixed-width for the last 4 digits only — see §7.

## 4. Phone number normalization

All phone numbers in the database and API responses use **normalized E.164 form** (`+201001000002`). Call Studio should send international digits without the leading `+` in URL paths (`201001000002`) to avoid encoding problems.

### Accepted inbound formats

| Input | Normalized | Notes |
|---|---|---|
| `201001000002` | `+201001000002` | Digits only — what Call Studio should send |
| `+201001000002` | `+201001000002` | With leading `+` |
| `01001000002` | `+201001000002` | National format — prepended with country code `20` |

### Rules

This project is **Egypt-only**. Phone numbers are accepted in exactly two lengths:

- **11 digits** (Egyptian national, the format DTMF collection produces). Examples: `01001000002`, `01012345678`.
- **12 digits** (E.164 with the `+20` Egypt country code). Examples: `201001000002`, `+201001000002`.

Normalization:

- Trim outer whitespace only. Do not silently remove internal letters, spaces, dashes, or punctuation.
- `+` followed by 12 digits: keep it as-is.
- 12 digits beginning with a nonzero digit: treat as international digits and prepend `+`.
- Egyptian national form beginning with `0` (i.e. 11 digits total): strip the leading `0`, prepend `+20`. Result is 12 digits.
- `00` prefix: strip it, prepend `+20`. Result is 12 digits.
- Any other length or shape is rejected with `400 VALIDATION_FAILED`.
- Country code `20` is a project assumption based on the fictional Egyptian test numbers; it is not stated by the prompt matrix.
- For the VIP rule, sum the digits of the normalized E.164 number after removing the leading `+`. This keeps the result consistent for all accepted representations of the same number.

The same `PhoneNumberNormalizer` is used by:
- The VIP endpoint (path param)
- The recharge request body
- The balance-transfer request body
- The SMS request body
- The `subscribers` table lookups

A single source of truth means `+201001000002`, `201001000002`, and `01001000002` all map to the same row and produce the same VIP result. Input such as `abc201001000002xyz` is rejected rather than silently cleaned.

## 5. Seed data

`src/main/resources/data.sql` — idempotent (`INSERT OR IGNORE`). Four subscribers chosen so the digit sums cover both branches of the VIP rule. **These are the same `testCallerNumber` values Call Studio's debug launcher uses** (see `api-contract.md` §7).

```sql
INSERT OR IGNORE INTO subscribers (phone_number, balance) VALUES
    ('+201001000001', 250.00),
    ('+201001000002',  50.00),
    ('+201001000003', 100.00),
    ('+201001000004',  10.00);
```

| `phone_number` (in DB) | `testCallerNumber` (Call Studio) | Digit sum | Prime? | Branch |
|---|---|---:|---:|---|
| `+201001000001` | `201001000001` | 5 | yes | VIP → transfer |
| `+201001000002` | `201001000002` | 6 | no | non-VIP → Main Menu (debug default) |
| `+201001000003` | `201001000003` | 7 | yes | VIP → transfer |
| `+201001000004` | `201001000004` | 8 | no | non-VIP → Main Menu |

The VIP endpoint works for **any** phone number, not just seeded ones. The four seeded subscribers are needed only for recharge and balance-transfer testing.

`INSERT OR IGNORE` seeds missing rows but deliberately does not reset an existing subscriber's changed balance on every application restart. Automated tests must insert their own known fixtures and must not rely on startup seed balances.

## 6. Concurrency & transactions

All balance-changing operations are wrapped in `@Transactional` (Spring's default propagation). SQLite is a single-writer database — the whole transaction is serialized against any other write transaction. Readers do not block readers.

This is structurally different from MySQL's row-level locking. We do **not** need `SELECT ... FOR UPDATE` (SQLite has no such clause), and the existing `existsForUpdate` / `balanceForUpdate` methods on `SubscriberRepository` are now just existence/balance checks inside the transaction. The transaction's write lock is what makes the read-then-update atomic.

Because the write lock is whole-database (not per-row), the "lock in deterministic order" rule from the original design (lock lower-numbered phone first) is unnecessary on SQLite. The service still calls them in deterministic order, but it's for symmetry with the original code, not deadlock avoidance.

Every business exception thrown from these methods (`SubscriberNotFoundException`, `InsufficientBalanceException`, and validation exceptions) extends `RuntimeException` so Spring rolls back by default.

## 7. PCI hygiene

The recharge endpoint accepts fictional payment fields. We treat them as if they were real:

| Field | On the wire | In the DB | In logs |
|---|---|---|---|
| `cardNumber` | accepted (16–19 digits, validated) | **never stored** | **never logged** |
| `expiry` | accepted as four DTMF-friendly digits (`MMYY`) | **never stored** | **never logged** |
| `cvv` | accepted (3–4 digits) | **never stored** | **never logged** |
| `cardLast4` | derived from `cardNumber` | stored as `CHAR(4)` | log only as `****XXXX` (last 4) |

Implementation rule: the request DTO accepts the full card fields, but the only field that survives the trip into the repository is `cardLast4`. The service layer is responsible for extracting it and discarding the rest before any SQL is issued. A unit test (`RechargeServiceTest`) asserts that no field named `cardNumber` or `cvv` appears in any SQL parameter or log output.

## 8. Lifecycle

`schema.sql` and `data.sql` are loaded by Spring Boot on startup:

```yaml
spring:
  sql:
    init:
      mode: always                       # run on every boot
      schema-locations: classpath:schema.sql
      data-locations: classpath:data.sql
      continue-on-error: false           # any SQL error fails startup
```

- `mode: always` is fine for dev. The `data.sql` `INSERT OR IGNORE` is idempotent so re-seeds don't duplicate rows.
- `continue-on-error: false` means a broken schema halts the app — fail loudly, not silently.

## 9. Testing the DB

### Unit tests
- Pure-logic unit tests (`VipStatusServiceTest`, `PhoneNumberNormalizerTest`, `PrimesTest`) don't touch the DB.
- The SQLite file `./data/telecom_ivr.db` is created on first start and is safe to delete between test runs (Spring will recreate the schema on next start).

### Integration tests
- `@SpringBootTest` + `MockMvc`, with a separate test DB file (default: `jdbc:sqlite::memory:`) so tests are isolated and ephemeral.
- The connection-init SQL (`PRAGMA foreign_keys = ON`) is applied automatically by Hikari on each test connection.

### Manual smoke
- `requests/ivr-samples.http` is the manual end-to-end harness. It exercises VIP, recharge, balance transfer, and SMS against the local SQLite file.

## 10. Out of scope (explicit)

- Migrations (Flyway / Liquibase) — `schema.sql` is enough for one DB file. If the schema changes incompatibly, delete the file and let the app recreate it.
- Encryption at rest (TDE / column-level encryption). SQLite has SEE / SQLCipher if you need it; out of scope here.
- Backup / restore / PITR.
- Schema migration history. If we add Flyway later, the first migration will be the contents of the current `schema.sql`.

---

## Cross-references

- Architecture and stack: `plan.md` §1, §3, §5
- HTTP contract (where the DB is read/written): `api-contract.md` §3
- Original schema source: `plan.md` §6 (now trimmed to a pointer)
