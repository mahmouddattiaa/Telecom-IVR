-- Telecom IVR schema (SQLite). Loaded by Spring Boot on startup.
-- Source of truth: docs/db.md. Keep both in sync.

-- Note: SQLite has no storage engines, no charset clauses, no FOR UPDATE.
-- FK enforcement is enabled per-connection via PRAGMA in application.yml.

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
