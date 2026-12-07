-- Initial isolated sync schema; not a migration of production data.
PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS accounts (
  id TEXT PRIMARY KEY NOT NULL,
  created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS device_keys (
  account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  key_id TEXT PRIMARY KEY NOT NULL,
  public_key TEXT NOT NULL,
  revoked_at INTEGER
);
CREATE TABLE IF NOT EXISTS recovery_keys (
  account_id TEXT PRIMARY KEY NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  verifier TEXT NOT NULL,
  rotated_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS snapshots (
  account_id TEXT PRIMARY KEY NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  revision INTEGER NOT NULL CHECK(revision >= 1),
  ciphertext BLOB NOT NULL,
  updated_at INTEGER NOT NULL
);
-- Only the trusted gateway may access this database. No database token in Android.
-- Recovery verifier must be derived from a cryptographically random secret.
-- Snapshot encryption, device challenge verification and revision checks are gateway contracts, not implemented by this schema.

CREATE TABLE IF NOT EXISTS auth_challenges (
 value TEXT PRIMARY KEY NOT NULL,
 account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
 key_id TEXT NOT NULL REFERENCES device_keys(key_id) ON DELETE CASCADE,
 expires_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS auth_sessions (
 hash TEXT PRIMARY KEY NOT NULL,
 account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
 key_id TEXT NOT NULL REFERENCES device_keys(key_id) ON DELETE CASCADE,
 expires_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS auth_sessions_expiry ON auth_sessions(expires_at);
CREATE INDEX IF NOT EXISTS auth_challenges_expiry ON auth_challenges(expires_at);
