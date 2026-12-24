# Backend Logical Invariants

1. **Tenant Isolation**: Every row in business tables carries `office_id`; queries filter by server-derived `CurrentUser.officeId()`. V4/V5 child tables enforce composite FKs `(office_id, parent_id)`. Foreign IDs yield `404`.
2. **Next Hearing Date (`REQ-09-011`, `REQ-09-020`, `DEF-004`)**: For `DISPOSED`/`CLOSED`/`archived` cases, `nextHearingDate == null`. Otherwise, `nextHearingDate` equals the minimum `hearing_date >= BusinessClock.today()` (`Asia/Kolkata`) among `status='SCHEDULED'` hearings for that case, computed dynamically on reads (`CaseService.effectiveNextHearingDate`) so midnight rollover never serves stale past dates.
3. **Same-Day & Catch-Up Proceedings (`REQ-09-022`)**: Recording today's hearing is permitted; setting `nextHearingDate` to the same date does not duplicate the slot; past `nextHearingDate` creates a historical slot without setting `cases.nextHearingDate` to a past date.
4. **Role & Assignment Integrity (`REQ-04-012`, `DEF-001`, `DEF-008`)**: `ADVOCATE` access to cases, hearings, notes, documents, tasks, drafts, summaries, and AI jobs requires `case.assigned_advocate_id == actor.id`. Assigned advocates must be active `ADMIN` or `ADVOCATE`. `ASSISTANT` cannot delete, export, approve, manage users, manage reference data, schedule/reschedule hearings, or run AI jobs.
5. **Single Winner Concurrency**:
   - Case internal refs (`CAS-<year>-<n>`): serialized via `pg_advisory_xact_lock` per `(office_id, year)`.
   - Idempotent AI jobs: `INSERT ... ON CONFLICT DO NOTHING` guarantees 1 row with no aborted transaction.
   - Worker claiming: `FOR UPDATE SKIP LOCKED` ensures 1 active lease owner per job.
   - Draft/summary/case optimistic locking: conditional `WHERE version_lock = ?` yields `409` on conflict.
   - Signup reviews: atomic `WHERE status = 'PENDING'` yields `1× 200` and `(n-1)× 409`.
6. **Citation & Upload Integrity**:
   - `sourceRefs` only accept active (non-deleted), office-owned, case-matching document IDs within extracted segment bounds.
   - Uploaded documents store SHA-256 and server-detected MIME type; DB save failure triggers `storage.delete(storageKey)`.
7. **Token & Link Security**:
   - `JwtAuthFilter` validates persisted `active` and `role` on every request.
   - Signed download links use HMAC-SHA256 (`HmacSHA256`), expire after `600s`, and fail on soft-deleted documents.
   - Known limitation: non-deleted links remain bearer capabilities until expiry per owner decision `REQ-04-013`.
