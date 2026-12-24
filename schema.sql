CREATE TABLE IF NOT EXISTS keys (
  code TEXT PRIMARY KEY, plan TEXT NOT NULL, hwid TEXT,
  used_at INTEGER, expires_at INTEGER, created_at INTEGER NOT NULL, note TEXT
);
