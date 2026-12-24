# Backend State Transition Matrices

## 1. Case Status (`cases.status`, owner-confirmed `REQ-09-024`)

| From \ To | `ACTIVE` | `STAYED` | `RESERVED` | `DISPOSED` | `CLOSED` |
|---|---|---|---|---|---|
| `ACTIVE` | ALLOW | ALLOW | ALLOW | ALLOW (`nextHearingDate=null`) | ALLOW (`archived=true, nextHearingDate=null`) |
| `STAYED` | ALLOW | ALLOW | ALLOW | ALLOW | ALLOW |
| `RESERVED` | ALLOW | ALLOW | ALLOW | ALLOW | ALLOW |
| `DISPOSED` | ALLOW (recalc next hearing) | **400** | **400** | **400** | **400** |
| `CLOSED` | ALLOW (`archived=false`, recalc) | **400** | **400** | **400** | **400** |

Unknown status → `400`. Verified in `HearingFlowTest.caseStatusTransitionMatrixAndDisposedNextHearingRulesAreEnforced`.

## 2. Hearing Status (`hearings.status`)

- `SCHEDULED` → `COMPLETED` (via `recordProceedings`, non-`NOT_CONDUCTED` outcome)
- `SCHEDULED` → `NOT_CONDUCTED` (via `recordProceedings`, `outcome=NOT_CONDUCTED`)
- `SCHEDULED` → `SCHEDULED` (new date via `reschedule`; rejects collision on same case/date with `409`)
- Duplicate proceedings on same hearing → `409`. Rescheduling non-`SCHEDULED` → `409`.
- Scheduling on `DISPOSED`/`CLOSED`/`archived` case → `409`.

## 3. Document Lifecycle (`documents`)

- Upload → active (`deleted_at IS NULL`, `extraction_status='OCR_REQUIRED'` for images else `NOT_PROCESSED`).
- Active → `approved` (`approved_at`, `approved_by`; `ADMIN`/assigned `ADVOCATE`).
- Active → `soft-deleted` (`deleted_at`, `deleted_by`, `purge_after = now + 1 month`; blocks lists, `download-link`, `export-link`, and existing signed `/file` links).
- Soft-deleted → Active (`restore`, allowed while `now <= purge_after`; `409` after expiry).
- Soft-deleted past `purge_after` → Permanently deleted (`DocumentService.purgeExpiredTrash`; scheduled runner disabled by default until enabled).

## 4. AI Job Lifecycle (`ai_jobs.status`)

- `QUEUED` → `RUNNING` (`claimNext`, `FOR UPDATE SKIP LOCKED`, `attempt_count++`, sets lease)
- `RUNNING` (expired lease `lease_until < now()`) → `RUNNING` (reclaimed by new `lease_owner`; stale owner writes rejected)
- `RUNNING` → `SUCCEEDED` (requires matching `status='RUNNING' AND lease_owner=?`)
- `RUNNING` → `RETRY_WAIT` (if `retryable && attempt_count < max_attempts`)
- `RUNNING` → `FAILED` (if `!retryable || attempt_count >= max_attempts`)
- `RETRY_WAIT` (when `next_retry_at <= now()`) → `RUNNING`
- `QUEUED` / `RUNNING` / `RETRY_WAIT` → `CANCELLED` (`complete()` after cancel returns `false`)
- Terminal (`SUCCEEDED`, `FAILED`, `CANCELLED`) → any transition rejected (`409` on cancel).

## 5. Office Signup Request (`office_signup_requests.status`)

- (none) → `PENDING` (partial unique index prevents duplicate `PENDING` email)
- `PENDING` → `APPROVED` | `REJECTED` (atomic `WHERE status='PENDING'`, `409` on re-review/race)

## 6. Drafts & Summaries (`ai_drafts`, `ai_summaries`)

- `DRAFT` → `DRAFT` (new immutable version row, `version_lock++`, requires matching `expectedVersionLock` or `409`)
- `DRAFT` → `APPROVED` (`ADMIN`/assigned `ADVOCATE`; `ASSISTANT` → `403`)
- `APPROVED` → `DRAFT` (any subsequent edit resets approval and appends new version)
