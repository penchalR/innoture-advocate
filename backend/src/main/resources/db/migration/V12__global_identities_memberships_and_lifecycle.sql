-- Flyway V12: VakeelDesk Final Architecture
-- 1. Global user identities (user_identities) + office-specific memberships (office_memberships)
--    with non-destructive legacy conflict preservation (zero automatic account merging!).
-- 2. Single-use hashed password reset tokens with global token_version revocation.
-- 3. Onboarding signup-request provisioning idempotency + invitation delivery tracking.
-- 4. Document lifecycle versioning/replacement/archival/retention columns.
-- Strictly additive; V1-V11 remain completely untouched.

CREATE TABLE user_identities (
  id uuid PRIMARY KEY,
  email varchar(255) NOT NULL,
  full_name varchar(200) NOT NULL,
  password_hash varchar(255) NOT NULL,
  active boolean NOT NULL DEFAULT true,
  is_platform_admin boolean NOT NULL DEFAULT false,
  token_version integer NOT NULL DEFAULT 0,
  legacy_conflict boolean NOT NULL DEFAULT false,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

-- Globally unique emails for all non-conflicting identities.
-- Legacy accounts that shared an email across offices keep legacy_conflict=true and remain
-- strictly isolated until ownership is verified and explicitly linked.
CREATE UNIQUE INDEX uq_user_identities_email_non_conflict
  ON user_identities (lower(email))
  WHERE legacy_conflict = false;

CREATE INDEX idx_user_identities_email_lower
  ON user_identities (lower(email));

CREATE TABLE office_memberships (
  id uuid PRIMARY KEY,
  identity_id uuid NOT NULL REFERENCES user_identities(id),
  office_id uuid NOT NULL REFERENCES offices(id),
  legacy_user_id uuid NOT NULL UNIQUE REFERENCES users(id),
  role varchar(20) NOT NULL CHECK (role IN ('ADMIN', 'ADVOCATE', 'ASSISTANT')),
  active boolean NOT NULL DEFAULT true,
  token_version integer NOT NULL DEFAULT 0,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (identity_id, office_id)
);

CREATE INDEX idx_office_memberships_identity
  ON office_memberships (identity_id, active);

CREATE INDEX idx_office_memberships_office
  ON office_memberships (office_id, active);

CREATE TABLE legacy_identity_conflicts (
  id uuid PRIMARY KEY,
  email varchar(255) NOT NULL,
  legacy_user_id uuid NOT NULL UNIQUE REFERENCES users(id),
  office_id uuid NOT NULL REFERENCES offices(id),
  hash_matches_peer boolean NOT NULL DEFAULT false,
  status varchar(20) NOT NULL DEFAULT 'OPEN'
    CHECK (status IN ('OPEN', 'VERIFIED', 'RESOLVED')),
  detected_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE password_reset_tokens (
  id uuid PRIMARY KEY,
  identity_id uuid NOT NULL REFERENCES user_identities(id),
  token_hash varchar(64) NOT NULL UNIQUE,
  expires_at timestamptz NOT NULL,
  used_at timestamptz,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_password_reset_identity
  ON password_reset_tokens (identity_id, created_at DESC);

-- Non-destructive backfill of existing users into user_identities + office_memberships.
WITH dup_emails AS (
  SELECT lower(email) AS lemail, count(*) AS cnt,
         count(DISTINCT password_hash) AS distinct_hashes
    FROM users
   GROUP BY lower(email)
)
INSERT INTO user_identities (
  id, email, full_name, password_hash, active, is_platform_admin,
  token_version, legacy_conflict, created_at, updated_at
)
SELECT u.id,
       lower(u.email),
       u.full_name,
       u.password_hash,
       u.active,
       u.is_platform_admin,
       0,
       (d.cnt > 1),
       u.created_at,
       u.updated_at
  FROM users u
  JOIN dup_emails d ON d.lemail = lower(u.email);

INSERT INTO office_memberships (
  id, identity_id, office_id, legacy_user_id, role, active, token_version, created_at, updated_at
)
SELECT u.id, u.id, u.office_id, u.id, u.role, u.active, 0, u.created_at, u.updated_at
  FROM users u;

WITH dup_emails AS (
  SELECT lower(email) AS lemail, count(*) AS cnt,
         count(DISTINCT password_hash) AS distinct_hashes
    FROM users
   GROUP BY lower(email)
  HAVING count(*) > 1
)
INSERT INTO legacy_identity_conflicts (
  id, email, legacy_user_id, office_id, hash_matches_peer, status
)
SELECT u.id, lower(u.email), u.id, u.office_id, (d.distinct_hashes = 1), 'OPEN'
  FROM users u
  JOIN dup_emails d ON d.lemail = lower(u.email);

-- Onboarding provisioning idempotency & invitation delivery tracking.
ALTER TABLE office_signup_requests
  ADD COLUMN provisioned_office_id uuid REFERENCES offices(id);

ALTER TABLE office_invitations
  ADD COLUMN signup_request_id uuid REFERENCES office_signup_requests(id),
  ADD COLUMN delivery_status varchar(30) NOT NULL DEFAULT 'PENDING'
    CHECK (delivery_status IN ('PENDING', 'SENT', 'DEV_ONLY', 'FAILED', 'NOT_CONFIGURED')),
  ADD COLUMN delivery_error varchar(500),
  ADD COLUMN sent_at timestamptz,
  ADD COLUMN resent_count integer NOT NULL DEFAULT 0;

-- Document lifecycle versioning, replacement, archival & retention policy.
ALTER TABLE documents
  ADD COLUMN version_number integer NOT NULL DEFAULT 1,
  ADD COLUMN replaces_document_id uuid,
  ADD COLUMN superseded_by_document_id uuid,
  ADD COLUMN archived_at timestamptz,
  ADD COLUMN archived_by uuid,
  ADD COLUMN retention_policy_days integer NOT NULL DEFAULT 30;

ALTER TABLE documents
  ADD CONSTRAINT fk_documents_replaces_same_office
    FOREIGN KEY (office_id, replaces_document_id) REFERENCES documents(office_id, id),
  ADD CONSTRAINT fk_documents_superseded_same_office
    FOREIGN KEY (office_id, superseded_by_document_id) REFERENCES documents(office_id, id);

CREATE INDEX idx_documents_office_archived
  ON documents (office_id, archived_at)
  WHERE archived_at IS NOT NULL;
