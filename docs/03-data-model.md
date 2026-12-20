# Data Model (PostgreSQL)

All business tables carry `office_id` (tenant) plus `created_at`/`updated_at`. Enums below are Postgres enums created in the first migration.

## offices
id (uuid pk), name, created_at. Seeded: one demo office.

## users
id pk, office_id fk, full_name, email unique per office, password_hash, role enum(USER_ROLE: ADMIN, ADVOCATE, ASSISTANT), active bool. Cloud Run initializes the admin using the configured bootstrap credentials.

## reference tables (per office)
- case_types(id, office_id, name)
- courts(id, office_id, name, location)
- case_stages(id, office_id, name, sort_order)
- hearing_purposes(id, office_id, name)

Seed for every new office: case types (Civil, Criminal, Family, Consumer, Rent, Writ), stages (Filing, Notice, Evidence, Arguments, Judgment, Disposed), purposes (Appearance, Evidence, Arguments, Orders, Judgment, Filing).

## clients
id pk, office_id, full_name, mobile, email, address, notes.

## case_clients
case_id fk, client_id fk, link_role text ('PRIMARY','CO_CLIENT'). Primary client also denormalized on cases.client_id for fast diary joins.

## cases
id pk, office_id, internal_ref text unique(office_id, internal_ref) generated as `CAS-<year>-<seq>`, case_number, case_year int, cnr_no, case_type_id fk, title, court_id fk, court_hall, judge_name, client_id fk nullable, representing_party, opposite_party, opposite_advocate, filing_date date, registration_date date, stage_id fk, assigned_advocate_id fk users nullable, status enum(CASE_STATUS: ACTIVE, STAYED, RESERVED, DISPOSED, CLOSED), priority enum(PRIORITY: NORMAL, HIGH, URGENT), remarks, archived bool default false, audit columns (created_by, created_at, updated_by, updated_at).

Index: (office_id, next_hearing_date), (office_id, case_number), (office_id, cnr_no).

## hearings
id pk, office_id, case_id fk, hearing_date date, hearing_time text nullable, hearing_purpose_id fk, court_hall text nullable, cause_list_no text nullable, status enum(HEARING_STATUS: SCHEDULED, COMPLETED, NOT_CONDUCTED, CANCELLED), created_by, created_at.
Unique: (case_id, hearing_date) where status <> 'CANCELLED' -> duplicate next-date schedules are structurally impossible.

## hearing_proceedings
id pk, hearing_id fk unique references hearings, office_id, attended_advocate_id fk users, proceedings text, court_directions text, outcome enum(OUTCOME: ADJOURNED, EVIDENCE_RECORDED, ARGUMENTS_HEARD, NOTICE_ISSUED, COUNTER_TO_BE_FILED, ORDERS_RESERVED, JUDGMENT_PRONOUNCED, DISPOSED, NEXT_DATE_AWAITED, NOT_CONDUCTED), stage_id fk snapshot, next_hearing_date date nullable, next_purpose_id fk nullable, documents_required text, filing_deadline date nullable, follow_up_actions text, remarks text, recorded_by fk users, recorded_at.
Note: next_hearing_date is kept as the historical record of what was decided at that hearing; the live schedule is the future `hearings` row and `cases.next_hearing_date`.

## case_notes
id pk, office_id, case_id fk, note text, author_id fk users, created_at.

## tasks
id pk, office_id, case_id fk nullable, title, assigned_to_id fk users nullable, due_date date, priority enum(PRIORITY), status enum(TASK_STATUS: OPEN, IN_PROGRESS, DONE, CANCELLED), completion_remarks, created_by, created_at, updated_at.

## documents
id pk, office_id, case_id fk, doc_type enum/text, file_name, storage_key, content_type, size_bytes, uploaded_by fk users, uploaded_at. Downloads go through the backend, which checks office + role before issuing a time-limited URL.

## audit_log
id pk, office_id, entity text, entity_id text, action text, actor_id fk users, details jsonb, created_at. Append-only.

## Derived views/logic (service layer, not tables)

- Diary for date D: hearings where hearing_date = D and status in (SCHEDULED, COMPLETED, NOT_CONDUCTED), joined to case + court + client + previous proceedings remarks.
- Pending hearing updates: hearings with hearing_date <= today, status = SCHEDULED, no proceedings row.
- Awaiting next hearing date: latest hearing per case is COMPLETED with outcome not in (DISPOSED, JUDGMENT_PRONOUNCED, NEXT_DATE_AWAITED handled) and no future SCHEDULED hearing exists and case status = ACTIVE.
- Dashboard counts: direct aggregate queries over the above.
