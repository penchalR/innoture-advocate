-- Flyway V5: Starter legal templates (explicitly UNAPPROVED_STARTER),
-- versioned AI drafts & summaries with optimistic locking, and tenant-safe composite FKs.
-- Strictly additive; V1-V4 remain untouched.

CREATE TABLE legal_templates (
  id uuid PRIMARY KEY,
  office_id uuid REFERENCES offices(id),
  doc_type varchar(40) NOT NULL CHECK (doc_type IN ('AFFIDAVIT', 'LEGAL_NOTICE')),
  jurisdiction varchar(120) NOT NULL,
  language varchar(10) NOT NULL CHECK (language IN ('en', 'te', 'hi')),
  template_version varchar(32) NOT NULL,
  approval_status varchar(32) NOT NULL
    CHECK (approval_status IN ('UNAPPROVED_STARTER', 'ADVOCATE_APPROVED')),
  title varchar(200) NOT NULL,
  required_fields_json text NOT NULL,
  sections_json text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE ai_drafts (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  case_id uuid,
  template_id uuid REFERENCES legal_templates(id),
  doc_type varchar(40) NOT NULL CHECK (doc_type IN ('AFFIDAVIT', 'LEGAL_NOTICE')),
  language varchar(10) NOT NULL CHECK (language IN ('en', 'te', 'hi')),
  title varchar(300) NOT NULL,
  status varchar(20) NOT NULL DEFAULT 'DRAFT'
    CHECK (status IN ('DRAFT', 'REVIEWED', 'APPROVED')),
  current_version integer NOT NULL DEFAULT 1 CHECK (current_version >= 1),
  version_lock integer NOT NULL DEFAULT 0 CHECK (version_lock >= 0),
  approved_at timestamptz,
  approved_by uuid,
  created_by uuid NOT NULL,
  updated_by uuid NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, case_id) REFERENCES cases(office_id, id),
  FOREIGN KEY (office_id, created_by) REFERENCES users(office_id, id),
  FOREIGN KEY (office_id, updated_by) REFERENCES users(office_id, id),
  FOREIGN KEY (office_id, approved_by) REFERENCES users(office_id, id),
  CONSTRAINT uq_ai_drafts_office_id UNIQUE (office_id, id)
);

CREATE TABLE ai_draft_versions (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  draft_id uuid NOT NULL,
  version_number integer NOT NULL CHECK (version_number >= 1),
  title varchar(300) NOT NULL,
  sections_json text NOT NULL,
  source_refs_json text NOT NULL DEFAULT '[]',
  missing_info_json text NOT NULL DEFAULT '[]',
  review_notes text,
  created_by uuid NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, draft_id) REFERENCES ai_drafts(office_id, id),
  FOREIGN KEY (office_id, created_by) REFERENCES users(office_id, id),
  CONSTRAINT uq_ai_draft_versions_num UNIQUE (office_id, draft_id, version_number)
);

CREATE INDEX idx_ai_drafts_office_case ON ai_drafts (office_id, case_id, updated_at DESC);

CREATE TABLE ai_summaries (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  case_id uuid,
  summary_type varchar(30) NOT NULL
    CHECK (summary_type IN ('BRIEF', 'DETAILED', 'TIMELINE', 'CASE_PREP')),
  language varchar(10) NOT NULL DEFAULT 'en' CHECK (language IN ('en', 'te', 'hi')),
  title varchar(300) NOT NULL,
  status varchar(20) NOT NULL DEFAULT 'DRAFT'
    CHECK (status IN ('DRAFT', 'REVIEWED', 'APPROVED')),
  current_version integer NOT NULL DEFAULT 1 CHECK (current_version >= 1),
  version_lock integer NOT NULL DEFAULT 0 CHECK (version_lock >= 0),
  approved_at timestamptz,
  approved_by uuid,
  created_by uuid NOT NULL,
  updated_by uuid NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, case_id) REFERENCES cases(office_id, id),
  FOREIGN KEY (office_id, created_by) REFERENCES users(office_id, id),
  FOREIGN KEY (office_id, updated_by) REFERENCES users(office_id, id),
  FOREIGN KEY (office_id, approved_by) REFERENCES users(office_id, id),
  CONSTRAINT uq_ai_summaries_office_id UNIQUE (office_id, id)
);

CREATE TABLE ai_summary_versions (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  summary_id uuid NOT NULL,
  version_number integer NOT NULL CHECK (version_number >= 1),
  content_json text NOT NULL,
  source_refs_json text NOT NULL DEFAULT '[]',
  coverage_json text NOT NULL DEFAULT '{}',
  warnings_json text NOT NULL DEFAULT '[]',
  created_by uuid NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now(),
  FOREIGN KEY (office_id, summary_id) REFERENCES ai_summaries(office_id, id),
  FOREIGN KEY (office_id, created_by) REFERENCES users(office_id, id),
  CONSTRAINT uq_ai_summary_versions_num UNIQUE (office_id, summary_id, version_number)
);

CREATE INDEX idx_ai_summaries_office_case ON ai_summaries (office_id, case_id, updated_at DESC);

-- Seed clearly labeled UNAPPROVED_STARTER templates for Andhra Pradesh District Courts (REQ-04-006 / REQ-04-007).
-- Practicing advocate review is required before court or client use.
INSERT INTO legal_templates (
  id, office_id, doc_type, jurisdiction, language, template_version, approval_status,
  title, required_fields_json, sections_json
) VALUES
(
  'd0000000-0000-0000-0000-000000000001',
  NULL,
  'AFFIDAVIT',
  'District Courts - Andhra Pradesh',
  'en',
  'starter-v1',
  'UNAPPROVED_STARTER',
  'Affidavit (Starter Draft — Advocate Review Required)',
  '["courtName","caseIdentifier","deponentName","capacity","factualStatements","basisOfKnowledge","verificationPlace","verificationDate"]',
  '[{"key":"heading","heading":"Court & Case Heading"},{"key":"deponent","heading":"Deponent Particulars"},{"key":"facts","heading":"Numbered Factual Statements"},{"key":"verification","heading":"Verification & Execution Placeholders"}]'
),
(
  'd0000000-0000-0000-0000-000000000002',
  NULL,
  'LEGAL_NOTICE',
  'District Courts - Andhra Pradesh',
  'en',
  'starter-v1',
  'UNAPPROVED_STARTER',
  'Legal Notice (Starter Draft — Advocate Review Required)',
  '["senderName","recipientName","factualBackground","disputedConduct","demands","confirmedResponsePeriod"]',
  '[{"key":"parties","heading":"Sender & Recipient"},{"key":"facts","heading":"Relevant Factual Background"},{"key":"demands","heading":"Obligations & Demands"},{"key":"response_period","heading":"User-Confirmed Response Period"}]'
);
