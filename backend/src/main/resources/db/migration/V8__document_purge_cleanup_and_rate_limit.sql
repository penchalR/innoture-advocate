-- Flyway V8: Durable storage cleanup outbox for DEF-022/DEF-023 and
-- PostgreSQL-backed distributed login rate limiting for DEF-021.
-- Strictly additive; V1-V7 remain untouched.

CREATE TABLE storage_cleanup_queue (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  storage_key varchar(500) NOT NULL,
  reason varchar(40) NOT NULL,
  attempts integer NOT NULL DEFAULT 0 CHECK (attempts >= 0),
  last_error varchar(500),
  next_attempt_at timestamptz NOT NULL DEFAULT now(),
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_storage_cleanup_due
  ON storage_cleanup_queue (next_attempt_at, created_at);

CREATE INDEX idx_storage_cleanup_office
  ON storage_cleanup_queue (office_id, created_at);

-- Stores SHA-256 hashed (email|ip) bucket keys so no raw email or IP PII is retained.
CREATE TABLE login_rate_limits (
  bucket_key varchar(64) PRIMARY KEY,
  failure_count integer NOT NULL DEFAULT 0 CHECK (failure_count >= 0),
  window_started_at timestamptz NOT NULL,
  locked_until timestamptz,
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_login_rate_limits_window
  ON login_rate_limits (window_started_at);
