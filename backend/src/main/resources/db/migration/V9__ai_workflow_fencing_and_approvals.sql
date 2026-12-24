-- Flyway V9: AI job fencing tokens, durable request context, exact-version approval history,
-- and idempotent source_job_id linkage on drafts/summaries.
-- Strictly additive; V1-V8 remain untouched.

ALTER TABLE ai_jobs
  ADD COLUMN lease_token uuid,
  ADD COLUMN request_payload_json text,
  ADD COLUMN result_type varchar(20) CHECK (result_type IS NULL OR result_type IN ('DRAFT', 'SUMMARY')),
  ADD COLUMN execution_uncertain boolean NOT NULL DEFAULT FALSE;

ALTER TABLE ai_drafts
  ADD COLUMN source_job_id uuid;

CREATE UNIQUE INDEX uq_ai_drafts_office_source_job
  ON ai_drafts (office_id, source_job_id)
  WHERE source_job_id IS NOT NULL;

ALTER TABLE ai_summaries
  ADD COLUMN source_job_id uuid;

CREATE UNIQUE INDEX uq_ai_summaries_office_source_job
  ON ai_summaries (office_id, source_job_id)
  WHERE source_job_id IS NOT NULL;

CREATE TABLE workspace_approval_history (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  resource_type varchar(20) NOT NULL CHECK (resource_type IN ('DRAFT', 'SUMMARY')),
  resource_id uuid NOT NULL,
  approved_version integer NOT NULL CHECK (approved_version >= 1),
  version_lock integer NOT NULL CHECK (version_lock >= 0),
  approved_by uuid NOT NULL,
  approved_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, approved_by) REFERENCES users(office_id, id)
);

CREATE INDEX idx_workspace_approvals_resource
  ON workspace_approval_history (office_id, resource_type, resource_id, approved_at DESC);
