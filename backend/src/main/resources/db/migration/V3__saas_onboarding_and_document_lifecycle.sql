-- Flyway V3: SaaS office signup requests, document lifecycle (soft-delete 1-month retention,
-- approval, SHA-256 hash, extraction/OCR flag, and manual portal import provenance).
-- Strictly additive; does not alter existing V1 or V2 migrations.

CREATE TABLE office_signup_requests (
  id uuid PRIMARY KEY,
  office_name varchar(200) NOT NULL,
  contact_name varchar(200) NOT NULL,
  contact_email varchar(200) NOT NULL,
  phone varchar(30),
  state varchar(100),
  notes varchar(1000),
  status varchar(20) NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
  reviewed_by uuid REFERENCES users(id),
  reviewed_at timestamp,
  rejection_reason varchar(500),
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_signup_requests_status_created ON office_signup_requests (status, created_at);
CREATE UNIQUE INDEX uq_signup_requests_pending_email
  ON office_signup_requests (lower(contact_email))
  WHERE status = 'PENDING';

ALTER TABLE documents
  ADD COLUMN sha256 varchar(64),
  ADD COLUMN extraction_status varchar(30) NOT NULL DEFAULT 'NOT_PROCESSED'
    CHECK (extraction_status IN ('NOT_PROCESSED', 'EXTRACTED', 'OCR_REQUIRED', 'FAILED')),
  ADD COLUMN approved_at timestamp,
  ADD COLUMN approved_by uuid REFERENCES users(id),
  ADD COLUMN deleted_at timestamp,
  ADD COLUMN deleted_by uuid REFERENCES users(id),
  ADD COLUMN purge_after timestamp,
  ADD COLUMN source_url varchar(1000),
  ADD COLUMN retrieved_at timestamp;

CREATE INDEX idx_documents_office_deleted_purge ON documents (office_id, deleted_at, purge_after);
