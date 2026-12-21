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
- `GET /cases/{id}/documents` -> metadata list
- `POST /cases/{id}/documents` multipart `file` + `docType` -> stores via DocumentStorage, records metadata
- `GET /documents/{id}/download` -> 302 to time-limited URL (local disk serves a signed local path in dev)

## Dashboard
- `GET /dashboard` -> `{ activeCases, todaysHearings, tomorrowsHearings, weekHearings, updatedToday, pendingUpdates, awaitingNextDate, upcomingFilingDeadlines, overdueTasks, disposedThisMonth, courtWiseToday: [{court, count}], advocateWorkload: [{advocate, activeCases, upcomingHearings}] }`

## Notes
- `GET /cases/{id}/notes` -> `[{ id, note, createdAt }]`
- `POST /cases/{id}/notes` `{ note }` -> the created note view

## Enum values
- Case status: ACTIVE, STAYED, RESERVED, DISPOSED, CLOSED
- Case/task priority: NORMAL, HIGH, URGENT
- Task status: OPEN, IN_PROGRESS, DONE, CANCELLED
- Hearing outcome: ADJOURNED, EVIDENCE_RECORDED, ARGUMENTS_HEARD, NOTICE_ISSUED, COUNTER_TO_BE_FILED, ORDERS_RESERVED, JUDGMENT_PRONOUNCED, DISPOSED, NEXT_DATE_AWAITED, NOT_CONDUCTED
- Tasks list returns a bare JSON array; all other lists use the page envelope noted at the top.
