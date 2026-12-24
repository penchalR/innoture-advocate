# Backend Concurrency Report

Executed real multithreaded races (`ExecutorService`, 6 threads synchronized with `CountDownLatch`) against disposable PostgreSQL 17.12 in `AdversarialBackendAuditTest`, `DocumentExtractionAndAiJobTest`, and `WorkspaceDraftAndSummaryTest`.

| Scenario | Threads | Pre-Fix Result | Repair Applied | Post-Fix Result |
|---|---:|---|---|---|
| Concurrent `POST /api/v1/cases` (`nextInternalRef`) | 6 | **FAIL (`DEF-007`)**: `[200, 409, 409, 200, 200, 200]` | PostgreSQL `pg_advisory_xact_lock` per `(office, year)` | **PASS**: `6× 200 OK`, distinct refs |
| Concurrent idempotent `POST /api/v1/ai/jobs` | 6 | **FAIL (`DEF-012`)**: aborted PG tx / NPE | `INSERT ... ON CONFLICT DO NOTHING` + `SELECT` | **PASS**: 1 unique job ID across all 6 responses |
| Concurrent `AiJobService.claimNext` | 6 | — | `FOR UPDATE SKIP LOCKED` atomic `UPDATE ... RETURNING` | **PASS**: exactly 1 winner |
| Concurrent `PATCH /drafts/{id}/sections/facts` (same `versionLock`) | 6 | — | Atomic `WHERE version_lock = ?` | **PASS**: `1× 200 OK`, `5× 409 Conflict` |
| Concurrent `POST /admin/signup-requests/{id}/review` | 6 | **FAIL (`DEF-013`)**: `3× 200 OK` | Atomic `UPDATE ... WHERE id = ? AND status = 'PENDING'` | **PASS**: `1× 200 OK`, `5× 409 Conflict` |
| Expired-lease recovery + stale/cancelled late write | 2 | — | Conditional `WHERE status='RUNNING' AND lease_owner=?` | **PASS**: stale & cancelled `complete()` return `false` |
| Concurrent `AiUsage.reserve` (earlier checkpoint) | — | — | Atomic PostgreSQL row reservation | **PASS** (`AiUsageTest`) |
| Concurrent document `DELETE` + `approve` (6 docs) | 2 | **FAIL (`DEF-022`)**: lost update resurrected soft-deleted doc (`trashed=0`) | Atomic conditional JPQL `@Modifying` (`approveIfActive`, `softDeleteIfActive`) | **PASS**: all 6 remain soft-deleted & hidden from active list |
| Concurrent document `extract` + `DELETE` (4 docs) | 2 | Unlocked `save()` risk | Atomic `updateExtractionStatusIfActive` (`DEF-022`) | **PASS**: all 4 end soft-deleted, zero 500s |
| Concurrent expired-trash `restore` + `purgeExpiredTrash` | 2 | — | `FOR UPDATE SKIP LOCKED` + atomic `restoreIfEligible` + durable `storage_cleanup_queue` (`DEF-023`) | **PASS**: `restore` returns `404`/`409`, `purged=1`, `0` rows left |
| Concurrent login failures across 2 simulated instances | 6 | Process-local `ConcurrentHashMap` (`DEF-021`) | PostgreSQL atomic `INSERT ... ON CONFLICT DO UPDATE` (`V8`) | **PASS**: exact count `12`, `429` across restarted 3rd instance |

## Remaining Concurrency Limitations
- `PUT /api/v1/cases/{id}` enforces optimistic locking only when `expectedVersionLock` is provided (optional to stay backwards-compatible with existing clients).
