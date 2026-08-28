-- Idempotent seed data. Loaded after schema.sql.
-- SQLite: INSERT OR IGNORE is the equivalent of MySQL's INSERT IGNORE.
-- Source of truth: docs/db.md.

INSERT OR IGNORE INTO subscribers (phone_number, balance) VALUES
    ('+201001000001', 250.00),
    ('+201001000002',  50.00),
    ('+201001000003', 100.00),
    ('+201001000004',  10.00);
