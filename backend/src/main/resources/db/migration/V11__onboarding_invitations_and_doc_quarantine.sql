-- Flyway V11: Secure single-use hashed office invitations (GAP-ONBOARD / Phase 3)
-- and document malware-scan quarantine state machine (DEF-019 / Phase 4).
-- Strictly additive; V1-V10 remain untouched.

CREATE TABLE office_invitations (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  email varchar(255) NOT NULL,
  full_name varchar(200) NOT NULL,
  role varchar(20) NOT NULL CHECK (role IN ('ADMIN', 'ADVOCATE', 'ASSISTANT')),
  token_hash varchar(64) NOT NULL UNIQUE,
  status varchar(20) NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED', 'EXPIRED')),
  invited_by uuid NOT NULL,
  expires_at timestamptz NOT NULL,
  accepted_at timestamptz,
  revoked_at timestamptz,
  created_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, invited_by) REFERENCES users(office_id, id)
);

CREATE UNIQUE INDEX uq_office_invitations_pending_email
  ON office_invitations (office_id, lower(email))
  WHERE status = 'PENDING';

CREATE INDEX idx_office_invitations_office_created
  ON office_invitations (office_id, created_at DESC);

-- Existing pre-V11 documents are honestly marked SCAN_PENDING (never falsely marked CLEAN).
ALTER TABLE documents
  ADD COLUMN scan_status varchar(30) NOT NULL DEFAULT 'SCAN_PENDING'
    CHECK (scan_status IN ('SCAN_PENDING', 'SCANNING', 'CLEAN', 'INFECTED', 'SCAN_FAILED', 'SCANNER_UNAVAILABLE')),
  ADD COLUMN scan_engine varchar(60),
  ADD COLUMN scan_reason varchar(500),
  ADD COLUMN scanned_at timestamptz;

CREATE INDEX idx_documents_office_scan_status
  ON documents (office_id, scan_status);
