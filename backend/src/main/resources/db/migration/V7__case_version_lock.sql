-- Flyway V7: Explicit optimistic concurrency version lock for cases (ERR-014).
-- Strictly additive; V1-V6 remain untouched.

ALTER TABLE cases
  ADD COLUMN version_lock integer NOT NULL DEFAULT 0 CHECK (version_lock >= 0);
