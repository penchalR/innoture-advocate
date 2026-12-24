-- Flyway V10: Database-level invariants preventing impossible AI job states (DEF-032).
-- Strictly additive; V1-V9 remain untouched.

ALTER TABLE ai_jobs
  ADD CONSTRAINT chk_ai_jobs_attempts_le_max
    CHECK (attempt_count <= max_attempts),
  ADD CONSTRAINT chk_ai_jobs_succeeded_has_result
    CHECK (status <> 'SUCCEEDED' OR (result_type IS NOT NULL AND result_ref IS NOT NULL));
