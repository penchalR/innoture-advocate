-- Advocate Office & Legal Case Management, Flyway V1.
--
-- Portability notes (PostgreSQL production / H2 PostgreSQL-compat mode for tests):
-- 1. Enum types from docs/03-data-model.md are enforced as CHECK constraints on
--    varchar columns instead of native PostgreSQL CREATE TYPE ... AS ENUM, so the
--    single migration runs identically on PostgreSQL and H2. Allowed values match
--    the documented enums exactly.
-- 2. The documented partial unique index "hearings(case_id, hearing_date) where
--    status <> 'CANCELLED'" is implemented as a plain UNIQUE constraint over all
--    rows: PostgreSQL partial indexes are not portable to H2. No endpoint in the
--    API contract creates CANCELLED hearings, so the plain constraint is strictly
--    stronger and still makes duplicate next-date schedules structurally
--    impossible.
-- 3. audit_log.details is text (JSON string) instead of jsonb for the same
--    portability reason; content is JSON produced by the audit service.

CREATE TABLE offices (
  id uuid PRIMARY KEY,
  name varchar(200) NOT NULL,
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE users (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  full_name varchar(200) NOT NULL,
  email varchar(200) NOT NULL,
  password_hash varchar(200) NOT NULL,
  role varchar(20) NOT NULL CHECK (role IN ('ADMIN', 'ADVOCATE', 'ASSISTANT')),
  active boolean NOT NULL DEFAULT TRUE,
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_office_email UNIQUE (office_id, email)
);

CREATE TABLE case_types (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  name varchar(200) NOT NULL
);

CREATE TABLE courts (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  name varchar(200) NOT NULL,
  location varchar(200)
);

CREATE TABLE case_stages (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  name varchar(200) NOT NULL,
  sort_order integer NOT NULL DEFAULT 0
);

CREATE TABLE hearing_purposes (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  name varchar(200) NOT NULL
);

CREATE TABLE clients (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  full_name varchar(200) NOT NULL,
  mobile varchar(30),
  email varchar(200),
  address varchar(400),
  notes varchar(1000),
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE case_clients (
  case_id uuid NOT NULL,
  client_id uuid NOT NULL,
  link_role varchar(20) NOT NULL CHECK (link_role IN ('PRIMARY', 'CO_CLIENT')),
  PRIMARY KEY (case_id, client_id)
);

CREATE TABLE cases (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  internal_ref varchar(40) NOT NULL,
  case_number varchar(120) NOT NULL,
  case_year integer,
  cnr_no varchar(60),
  case_type_id uuid REFERENCES case_types(id),
  title varchar(400) NOT NULL,
  court_id uuid REFERENCES courts(id),
  court_hall varchar(80),
  judge_name varchar(200),
  client_id uuid REFERENCES clients(id),
  representing_party varchar(200),
  opposite_party varchar(200),
  opposite_advocate varchar(200),
  filing_date date,
  registration_date date,
  stage_id uuid REFERENCES case_stages(id),
  assigned_advocate_id uuid REFERENCES users(id),
  previous_hearing_date date,
  next_hearing_date date,
  status varchar(20) NOT NULL CHECK (status IN ('ACTIVE', 'STAYED', 'RESERVED', 'DISPOSED', 'CLOSED')),
  priority varchar(10) NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('NORMAL', 'HIGH', 'URGENT')),
  remarks varchar(2000),
  archived boolean NOT NULL DEFAULT FALSE,
  created_by uuid REFERENCES users(id),
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_by uuid REFERENCES users(id),
  updated_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_cases_office_internal_ref UNIQUE (office_id, internal_ref)
);

CREATE INDEX idx_cases_office_next_hearing ON cases (office_id, next_hearing_date);
CREATE INDEX idx_cases_office_case_number ON cases (office_id, case_number);
CREATE INDEX idx_cases_office_cnr ON cases (office_id, cnr_no);
CREATE INDEX idx_cases_office_status ON cases (office_id, status);
CREATE INDEX idx_cases_office_advocate ON cases (office_id, assigned_advocate_id);

CREATE TABLE hearings (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  case_id uuid NOT NULL REFERENCES cases(id),
  hearing_date date NOT NULL,
  hearing_time varchar(20),
  hearing_purpose_id uuid REFERENCES hearing_purposes(id),
  court_hall varchar(80),
  cause_list_no varchar(80),
  status varchar(20) NOT NULL CHECK (status IN ('SCHEDULED', 'COMPLETED', 'NOT_CONDUCTED', 'CANCELLED')),
  created_by uuid REFERENCES users(id),
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  -- Plain unique constraint replaces the PostgreSQL-only partial index; see header.
  CONSTRAINT uq_hearings_case_date UNIQUE (case_id, hearing_date)
);

CREATE INDEX idx_hearings_office_date ON hearings (office_id, hearing_date);
CREATE INDEX idx_hearings_office_case ON hearings (office_id, case_id);
CREATE INDEX idx_hearings_case_status_date ON hearings (case_id, status, hearing_date);

CREATE TABLE hearing_proceedings (
  id uuid PRIMARY KEY,
  hearing_id uuid NOT NULL UNIQUE REFERENCES hearings(id),
  office_id uuid NOT NULL REFERENCES offices(id),
  attended_advocate_id uuid REFERENCES users(id),
  proceedings varchar(4000) NOT NULL,
  court_directions varchar(2000),
  outcome varchar(40) NOT NULL CHECK (outcome IN (
    'ADJOURNED', 'EVIDENCE_RECORDED', 'ARGUMENTS_HEARD', 'NOTICE_ISSUED',
    'COUNTER_TO_BE_FILED', 'ORDERS_RESERVED', 'JUDGMENT_PRONOUNCED', 'DISPOSED',
    'NEXT_DATE_AWAITED', 'NOT_CONDUCTED')),
  stage_id uuid REFERENCES case_stages(id),
  next_hearing_date date,
  next_purpose_id uuid REFERENCES hearing_purposes(id),
  documents_required varchar(2000),
  filing_deadline date,
  follow_up_actions varchar(2000),
  remarks varchar(2000),
  recorded_by uuid REFERENCES users(id),
  recorded_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_proceedings_office_recorded ON hearing_proceedings (office_id, recorded_at);
CREATE INDEX idx_proceedings_filing_deadline ON hearing_proceedings (office_id, filing_deadline);

CREATE TABLE case_notes (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  case_id uuid NOT NULL REFERENCES cases(id),
  note varchar(2000) NOT NULL,
  author_id uuid REFERENCES users(id),
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE tasks (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  case_id uuid REFERENCES cases(id),
  title varchar(300) NOT NULL,
  assigned_to_id uuid REFERENCES users(id),
  due_date date,
  priority varchar(10) NOT NULL DEFAULT 'NORMAL' CHECK (priority IN ('NORMAL', 'HIGH', 'URGENT')),
  status varchar(20) NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'DONE', 'CANCELLED')),
  completion_remarks varchar(2000),
  created_by uuid REFERENCES users(id),
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_tasks_office_status_due ON tasks (office_id, status, due_date);
CREATE INDEX idx_tasks_office_case ON tasks (office_id, case_id);

CREATE TABLE documents (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  case_id uuid NOT NULL REFERENCES cases(id),
  doc_type varchar(80),
  file_name varchar(300) NOT NULL,
  storage_key varchar(400) NOT NULL,
  content_type varchar(150),
  size_bytes bigint,
  uploaded_by uuid REFERENCES users(id),
  uploaded_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_documents_office_case ON documents (office_id, case_id);

CREATE TABLE audit_log (
  id uuid PRIMARY KEY,
  office_id uuid NOT NULL REFERENCES offices(id),
  entity varchar(60) NOT NULL,
  entity_id varchar(60),
  action varchar(60) NOT NULL,
  actor_id uuid REFERENCES users(id),
  details text,
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_office_entity ON audit_log (office_id, entity, entity_id);
CREATE INDEX idx_audit_office_created ON audit_log (office_id, created_at);

-- Seed: one demo office, its admin, and reference data for that office.
INSERT INTO offices (id, name) VALUES ('11111111-1111-1111-1111-111111111111', 'Advocate Demo Office');

-- password_hash is a bootstrap placeholder; the AdminBootstrapper runner replaces
-- it with a BCrypt hash of admin123 on every startup (also under tests).
INSERT INTO users (id, office_id, full_name, email, password_hash, role, active)
VALUES ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111',
        'Office Admin', 'admin@demo.in', 'BOOTSTRAP', 'ADMIN', TRUE);

INSERT INTO case_types (id, office_id, name) VALUES
 ('a0000000-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'Civil'),
 ('a0000000-0000-0000-0000-000000000002', '11111111-1111-1111-1111-111111111111', 'Criminal'),
 ('a0000000-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111', 'Family'),
 ('a0000000-0000-0000-0000-000000000004', '11111111-1111-1111-1111-111111111111', 'Consumer'),
 ('a0000000-0000-0000-0000-000000000005', '11111111-1111-1111-1111-111111111111', 'Rent'),
 ('a0000000-0000-0000-0000-000000000006', '11111111-1111-1111-1111-111111111111', 'Writ');

INSERT INTO case_stages (id, office_id, name, sort_order) VALUES
 ('b0000000-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'Filing', 1),
 ('b0000000-0000-0000-0000-000000000002', '11111111-1111-1111-1111-111111111111', 'Notice', 2),
 ('b0000000-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111', 'Evidence', 3),
 ('b0000000-0000-0000-0000-000000000004', '11111111-1111-1111-1111-111111111111', 'Arguments', 4),
 ('b0000000-0000-0000-0000-000000000005', '11111111-1111-1111-1111-111111111111', 'Judgment', 5),
 ('b0000000-0000-0000-0000-000000000006', '11111111-1111-1111-1111-111111111111', 'Disposed', 6);

INSERT INTO hearing_purposes (id, office_id, name) VALUES
 ('c0000000-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'Appearance'),
 ('c0000000-0000-0000-0000-000000000002', '11111111-1111-1111-1111-111111111111', 'Evidence'),
 ('c0000000-0000-0000-0000-000000000003', '11111111-1111-1111-1111-111111111111', 'Arguments'),
 ('c0000000-0000-0000-0000-000000000004', '11111111-1111-1111-1111-111111111111', 'Orders'),
 ('c0000000-0000-0000-0000-000000000005', '11111111-1111-1111-1111-111111111111', 'Judgment'),
 ('c0000000-0000-0000-0000-000000000006', '11111111-1111-1111-1111-111111111111', 'Filing');
