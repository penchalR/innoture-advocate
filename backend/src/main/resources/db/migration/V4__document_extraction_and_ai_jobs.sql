-- Flyway V4: Tenant-safe composite FKs, document text extraction metadata/segments,
-- and durable AI job state machine with idempotency and lease recovery.
-- Strictly additive; does not alter V1, V2, or V3.

ALTER TABLE cases ADD CONSTRAINT uq_cases_office_id UNIQUE (office_id, id);
ALTER TABLE documents ADD CONSTRAINT uq_documents_office_id UNIQUE (office_id, id);

CREATE TABLE document_extractions (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  document_id uuid NOT NULL,
  document_sha256 varchar(64),
  status varchar(30) NOT NULL
    CHECK (status IN ('EXTRACTED', 'OCR_REQUIRED', 'FAILED', 'PARSER_UNAVAILABLE')),
  segment_count integer NOT NULL DEFAULT 0,
  char_count integer NOT NULL DEFAULT 0,
  warning_code varchar(60),
  warning_message varchar(500),
  extracted_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, document_id) REFERENCES documents(office_id, id),
  CONSTRAINT uq_document_extractions_office_id UNIQUE (office_id, id)
);

CREATE UNIQUE INDEX uq_doc_extraction_latest_hash
  ON document_extractions (office_id, document_id, document_sha256)
  WHERE document_sha256 IS NOT NULL;

CREATE TABLE document_segments (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  extraction_id uuid NOT NULL,
  location_type varchar(20) NOT NULL CHECK (location_type IN ('PAGE', 'PARAGRAPH')),
  location_index integer NOT NULL CHECK (location_index >= 1),
  text_content text NOT NULL,
  FOREIGN KEY (office_id, extraction_id) REFERENCES document_extractions(office_id, id)
);

CREATE INDEX idx_doc_segments_extraction_order
  ON document_segments (office_id, extraction_id, location_index);

CREATE TABLE ai_jobs (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  requested_by uuid NOT NULL,
  case_id uuid,
  operation_type varchar(40) NOT NULL,
  idempotency_key varchar(120),
  status varchar(20) NOT NULL DEFAULT 'QUEUED'
    CHECK (status IN ('QUEUED', 'RUNNING', 'RETRY_WAIT', 'SUCCEEDED', 'FAILED', 'CANCELLED')),
  attempt_count integer NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
  max_attempts integer NOT NULL DEFAULT 3 CHECK (max_attempts >= 1),
  lease_owner varchar(120),
  lease_until timestamptz,
  next_retry_at timestamptz,
  prompt_version varchar(40),
  provider varchar(40),
  model text,
  error_code varchar(60),
  error_message varchar(500),
  result_ref varchar(200),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  completed_at timestamptz,
  FOREIGN KEY (office_id, requested_by) REFERENCES users(office_id, id),
  FOREIGN KEY (office_id, case_id) REFERENCES cases(office_id, id)
);

CREATE UNIQUE INDEX uq_ai_jobs_idempotency
  ON ai_jobs (office_id, requested_by, idempotency_key)
  WHERE idempotency_key IS NOT NULL;

CREATE INDEX idx_ai_jobs_claimable
  ON ai_jobs (status, next_retry_at, lease_until, created_at);

CREATE INDEX idx_ai_jobs_office_created
  ON ai_jobs (office_id, created_at DESC);
