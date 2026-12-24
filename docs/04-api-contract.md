# REST API Contract (v1)

Base path `/api/v1`. All endpoints require `Authorization: Bearer <jwt>` except `POST /auth/login`. Errors use `{ "code": "...", "message": "..." }` with proper HTTP status. Dates are `YYYY-MM-DD`. List endpoints accept `page` (0-based) and `size` (default 20) and return `{ content: [...], page, size, totalElements }`.

## Auth
- `POST /auth/login` `{ email, password }` -> `{ token, user: { id, fullName, email, role } }`
- `GET /auth/me` -> same user object
- `GET /auth/users` (ADMIN) -> office users
- `POST /auth/users` (ADMIN) `{ fullName, email, password, role }`
- `PATCH /auth/users/{id}` (ADMIN) `{ active?, role? }`
- `POST /auth/users/{id}/web-access` (ADMIN) reconciles the direct IAP grant with the stored account status. Takes no email or role input.
- Admin user lists, creation, activation and access retries return `webAccess` with GRANTED, REVOKED, PENDING, UNAVAILABLE or MANUAL. The database change commits before IAP synchronization. Retry synchronization on the saved user if necessary.

## Reference data
- `GET /reference` -> `{ caseTypes: [{id,name}], courts: [{id,name,location}], stages: [{id,name}], purposes: [{id,name}], advocates: [{id,fullName}] }`
- `POST /reference/courts` (ADMIN) `{ name, location }`; same pattern `POST /reference/case-types|stages|purposes`.

## Clients
- `GET /clients?q=` list
- `POST /clients` `{ fullName, mobile, email?, address?, notes? }` -> `{ id, ... }`
- `GET /clients/{id}` -> client plus `cases: [{id, internalRef, caseNumber, title, status}]`

## Cases
- `GET /cases?q=&status=&courtId=&caseTypeId=&advocateId=&stageId=&priority=&page=&size=`
  - `q` matches case number, CNR, internal ref, title, client name, opposite party (ILIKE).
- `POST /cases` body:
  `{ caseNumber, caseYear, cnrNumber?, caseTypeId, title, courtId, courtHall?, judgeName?, clientId?, representingParty?, oppositeParty?, oppositeAdvocate?, filingDate?, registrationDate?, stageId?, assignedAdvocateId?, priority?, remarks?, firstHearingDate?, firstHearingPurposeId? }`
  -> `{ id, internalRef, ... }`. `internalRef` is generated server-side. If `firstHearingDate` is present a SCHEDULED hearing is created in the same transaction.
- `GET /cases/{id}` -> `{ self: {...case row...}, hearings: [...], latestProceedings, tasks: [...], documents: [...] }`.
  Case rows (list and `self`) carry both ids and display names so edit forms can prefill without extra calls:
  `{ id, internalRef, caseNumber, caseYear, cnrNumber, caseTypeId, caseTypeName, title, courtId, courtName, courtHall, judgeName, clientId, clientName, clientMobile, representingParty, oppositeParty, oppositeAdvocate, filingDate, registrationDate, stageId, stageName, assignedAdvocateId, assignedAdvocate, priority, remarks, status, nextHearingDate, previousHearingDate, filingDeadline }`.
  `filingDeadline` is the latest deadline recorded on any hearing proceedings, for calendar marks.
- `PUT /cases/{id}` -> same field set as create; partial semantics: omitted/nullable fields keep their stored values (assistants may update only the assistant-permitted subset).
- `PATCH /cases/{id}/status` (ADMIN) `{ status, remarks }` -> ACTIVE, STAYED, RESERVED, DISPOSED, CLOSED; reopening a disposed/closed case sets it back to ACTIVE with audit.

## Diary
- `GET /diary?date=&groupBy=court|advocate|status` -> `{ date, items: [ { hearingId, caseId, internalRef, caseNumber, title, courtName, courtHall, hearingTime, causeListNo, clientName, clientMobile, stageName, purposeName, assignedAdvocate, previousRemarks, hearingStatus, updated: bool } ], groups: [{ key, count }] }`
- `GET /diary/pending-updates` -> items shaped like above (past/today scheduled hearings without proceedings).
- `GET /diary/awaiting-next-date` -> active cases whose last hearing is completed with no future schedule: `{ items: [{ caseId, internalRef, caseNumber, title, courtName, lastHearingDate, lastOutcome, stageName, clientName }] }`
- `GET /summary/day?date=` -> `{ totals: { scheduled, attended, notConducted, updated, adjourned, disposed, nextDatesAssigned, awaitingNextDate, pendingUpdates }, rows: [{ caseNumber, court, client, outcome, nextHearingDate, nextPurpose, remarks }] }`

## Hearings
- `POST /cases/{caseId}/hearings` (ADMIN/ADVOCATE) `{ hearingDate, hearingPurposeId?, hearingTime?, courtHall?, causeListNo? }` -> schedules a hearing; 409 if a non-cancelled hearing already exists that date or the case is disposed.
- `POST /hearings/{id}/reschedule` (ADMIN/ADVOCATE) `{ hearingDate, reason }` -> moves a SCHEDULED hearing, keeps audit trail; 409 on collision.
- `POST /hearings/{id}/proceedings` (all roles) body:
  `{ attendedAdvocateId?, proceedings, courtDirections?, outcome, stageId?, nextHearingDate?, nextHearingPurposeId?, documentsRequired?, filingDeadline?, followUpActions?, remarks? }`
  Behavior (single transaction): hearing -> COMPLETED (or NOT_CONDUCTED when outcome = NOT_CONDUCTED), proceedings row created (409 if one exists), case stage updated when `stageId` present, case disposed when outcome = DISPOSED, and when `nextHearingDate` is present a new SCHEDULED hearing is created for that date and `cases.next_hearing_date` is set. Idempotency: if an identical future hearing already exists, no duplicate is created.
- `GET /cases/{id}/history` -> chronological proceedings with hearing dates, outcomes, stage snapshots, next-date decisions.

## Tasks
- `GET /tasks?status=&overdue=true&caseId=`
- `POST /tasks` `{ caseId?, title, assignedToId?, dueDate, priority? }`
- `PATCH /tasks/{id}` `{ status?, completionRemarks? }`

## Documents
- `GET /cases/{id}/documents` -> active (non-deleted) metadata list including `sha256`, `extractionStatus`, `approvedAt`, `approvedBy`, `sourceUrl`, `retrievedAt`. `ADVOCATE` restricted to assigned cases (`403`).
- `POST /cases/{id}/documents` multipart `file` + optional `docType` + optional `sourceUrl` (`https://` provenance only, never fetched) -> enforces 20 MiB cap (`413`), allowed extension + signature check (`415`), computes `sha256`, flags images as `OCR_REQUIRED`, deletes orphan object on DB failure.
- `GET /documents/{id}/download` -> 302 to time-limited URL (10-minute / 600 s TTL).
- `GET /documents/{id}/download-link` requires a valid account, office ownership, and assigned-case access for `ADVOCATE`. Returns `{ "url": "/api/v1/documents/.../file?exp=...&sig=..." }` with `Cache-Control: no-store`. Anonymous requests return 401, unassigned `ADVOCATE` returns 403, foreign-office/missing/soft-deleted IDs return 404.
- `GET /documents/{id}/export-link` -> same signed URL, restricted to `ADMIN` and assigned `ADVOCATE` (`ASSISTANT` returns 403 per `REQ-04-012`).
- `POST /documents/{id}/approve` -> records `approvedAt`/`approvedBy`; `ASSISTANT` and unassigned `ADVOCATE` return 403.
- `DELETE /documents/{id}` -> soft-delete with `purgeAfter = now + 1 month` (`REQ-04-013`), hides from active lists and blocks downloads/existing signed URLs; `ASSISTANT` and unassigned `ADVOCATE` return 403.
- `GET /documents/trash` -> lists soft-deleted documents (`ADMIN` sees office trash, `ADVOCATE` sees assigned cases, `ASSISTANT` returns 403).
- `POST /documents/{id}/restore` -> restores soft-deleted document before `purgeAfter` (`409` after expiry); `ASSISTANT` and unassigned `ADVOCATE` return 403.
- `GET /documents/{id}/file` accepts the generated capability URL for up to 600 seconds on active (non-deleted) documents, returning `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, and sanitized `Content-Disposition`.
- Case pagination accepts nonnegative `page` and `size` from 1 through 500, preserving existing clients. Invalid bounds return 400.

## Office signup requests (onboarding)
- `POST /public/signup-requests` (unauthenticated) `{ officeName, contactName, contactEmail, phone?, state?, notes? }` -> `202` `{ id, status: "PENDING", createdAt }`. Duplicate pending email returns `409`. Does not create an office or user account.
- `GET /admin/signup-requests?status=` (requires `ADMIN` role AND `users.is_platform_admin = true`; regular tenant admins return `403`).
- `POST /admin/signup-requests/{id}/review` (requires `ADMIN` role AND `users.is_platform_admin = true`) `{ decision: "APPROVE" | "REJECT", reason? }` -> transitions `PENDING` request once (`409` on re-review).

## Health probes (public, decoupled from AI outages)
- `GET /health/live` -> `200 { "status": "UP" }` (no DB/AI call).
- `GET /health/ready` -> `200 { "status": "READY", "database": "UP" }` or `503 { "status": "NOT_READY", "database": "DOWN" }` (no secret or connection details exposed; unaffected by AI outages).

## Error format
Errors return `{ code, message, requestId?, retryable }` and echo a validated `X-Request-Id` response header. Repeated failed logins (`POST /auth/login`) return `429 rate_limited` (`retryable: true`) per single-instance limiter; pair with shared edge rate limiting (e.g., Cloud Armor) on multi-instance deployments. `PUT /cases/{id}` accepts optional `expectedVersionLock` and returns `409 Conflict` on stale edits; responses include `versionLock`.

## Dashboard
- `GET /dashboard` -> `{ activeCases, todaysHearings, tomorrowsHearings, weekHearings, updatedToday, pendingUpdates, awaitingNextDate, upcomingFilingDeadlines, overdueTasks, disposedThisMonth, courtWiseToday: [{court, count}], advocateWorkload: [{advocate, activeCases, upcomingHearings}] }`

## Notes

### Document extraction
- `POST /documents/{id}/extract` -> runs `DocumentExtractor` (UTF-8 plain text and safe DOCX paragraph extraction; images flag `OCR_REQUIRED`; encrypted PDFs return `FAILED`/`ENCRYPTED_PDF`; unencrypted PDFs return `PARSER_UNAVAILABLE` until Apache PDFBox is added). Persists and caches by `(office_id, document_id, sha256)`.
- `GET /documents/{id}/extraction` -> returns latest persisted extraction metadata and ordered segments (`PARAGRAPH` / `PAGE`).

### AI jobs (durable state machine)
- `POST /ai/jobs` (`ADMIN`, assigned `ADVOCATE`; `ASSISTANT` returns `403`) `{ caseId?, operationType: "DRAFT"|"SUMMARY"|"EXTRACTION", idempotencyKey?, promptVersion?, maxAttempts? }` (also reads `Idempotency-Key` header) -> `202` job view (`QUEUED`). Repeating the same `(office, user, idempotencyKey)` returns the existing job without duplication.
- `GET /ai/jobs?caseId=` -> lists up to 100 recent jobs scoped to office / requester / assigned case.
- `GET /ai/jobs/{id}` -> returns job state (`QUEUED`, `RUNNING`, `RETRY_WAIT`, `SUCCEEDED`, `FAILED`, `CANCELLED`).
- `POST /ai/jobs/{id}/cancel` -> transitions active job to `CANCELLED` (`409` if already terminal); late worker writes are rejected atomically.

### Drafts, summaries & templates (V5)
- `GET /templates?docType=&language=` -> lists shared/office starter templates (seeded AP District Court `AFFIDAVIT` and `LEGAL_NOTICE` templates carry `approvalStatus: "UNAPPROVED_STARTER"`).
- `POST /drafts`, `GET /drafts/{id}`, `GET /drafts/{id}/versions`, `PUT /drafts/{id}`, `PATCH /drafts/{id}/sections/{sectionKey}`, `POST /drafts/{id}/approve`.
- `POST /summaries`, `GET /summaries/{id}`, `PUT /summaries/{id}`, `POST /summaries/{id}/approve`.
- Updates require `expectedVersionLock` and fail with `409 Conflict` on concurrent edits. Every `sourceRefs` entry is validated against active (non-deleted) office/case documents and extracted segment bounds (`400` on unknown/foreign/deleted/out-of-range references). `ASSISTANT` can view/create/edit versions but receives `403` on approve; `ADVOCATE` is restricted to assigned cases; foreign offices receive `404`.
- Note: DOCX/PDF export with embedded Telugu/Hindi fonts awaits font assets and Apache PDFBox approval.

### AI evaluation

`POST /ai/evaluations/{task}` accepts DRAFT or SUMMARY and an empty body. ADMIN and ADVOCATE may run the server-owned fictional fixture. Each POST creates a new operation. The response contains operation UUID, provider, model and an ordered array of sections. No client field selects source text or a provider. Configuration failure returns 503, a quota failure returns 429, an incomplete or uncertain upstream response returns 502. See [AI provider setup](AI_PROVIDERS.md).

### Case notes
- `GET /cases/{id}/notes` -> `[{ id, note, createdAt }]`
- `POST /cases/{id}/notes` `{ note }` -> the created note view

## Enum values
- Case status: ACTIVE, STAYED, RESERVED, DISPOSED, CLOSED
- Case/task priority: NORMAL, HIGH, URGENT
- Task status: OPEN, IN_PROGRESS, DONE, CANCELLED
- Hearing outcome: ADJOURNED, EVIDENCE_RECORDED, ARGUMENTS_HEARD, NOTICE_ISSUED, COUNTER_TO_BE_FILED, ORDERS_RESERVED, JUDGMENT_PRONOUNCED, DISPOSED, NEXT_DATE_AWAITED, NOT_CONDUCTED
- Tasks list returns a bare JSON array; all other lists use the page envelope noted at the top.
