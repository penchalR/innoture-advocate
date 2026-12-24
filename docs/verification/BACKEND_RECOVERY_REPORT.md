# Backend Recovery Report

## Verified PostgreSQL 17.12 Backup & Restore Drill (2026-12-23)
Executed against two fresh, isolated disposable PostgreSQL 17.12 clusters:
1. Initialized cluster A (`initdb`), applied Flyway migrations `V1`–`V7` in order (`MIGRATIONS_APPLIED=7`).
2. Seeded **101 offices, 5,000 cases, 10,000 hearings, 1 document record (`sha256 = 64*'a'`), 2 starter templates**.
3. Created binary backup via `pg_dump -Fc`.
4. Initialized fresh cluster B (`initdb`) and restored via `pg_restore --no-owner`.
5. **Measured end-to-end backup + fresh-cluster init + restore duration: `1,408 ms`.**
6. Verified row counts & integrity after restore:
   - Before: `offices=101 cases=5000 hearings=10000 docs=1 templates=2`
   - After: `offices=101 cases=5000 hearings=10000 docs=1 doc_sha=aaa...aaa templates=2` (exact match).
7. Both temporary clusters deleted cleanly on exit.

## Verified Full DB + Actual Document File Bytes Restore Drill (2026-12-24)
Executed against two fresh disposable PostgreSQL 17.12 clusters (`V1`–`V7`) plus two isolated storage directories:
- Seeded 3 real synthetic files (`doc1.txt` 24 B, multilingual Telugu/Hindi `doc2.txt` 66 B, `doc3.pdf` 26 B) with computed SHA-256 hashes stored in `documents`.
- Measured separate durations: `db_backup=80 ms`, `file_backup=29 ms`, `db_restore=91 ms`, `file_restore=23 ms`, `total_restore=114 ms` (note: excludes `initdb` cluster creation and does not represent production TB-scale RTO).
- Verified every restored file existed on disk and matched exact `documents.size_bytes` and `documents.sha256`.
- Simulated inconsistent backup (deleted `doc2.txt`, added unreferenced `orphan.bin`): reconciliation detected `missing=1` (`doc2.txt`) and `orphan=1` (`orphan.bin`).
- Temporary clusters and storage directories removed cleanly on exit.

## Verified Complete App Recovery Drill (2026-12-24, `gcp` profile)
Restored `pg_dump -Fc` + `tar.gz` (real Telugu/Hindi document + soft-deleted doc + `QUEUED` AI job across 101 offices) into a fresh PG17 cluster + fresh storage directory, then booted the **real `AdvocateOfficeApplication`** (`gcp` profile, CSPRNG `JWT_SECRET`):
- Measured timings: `db_backup=0.05 s`, `file_backup=<0.01 s`, `data_restore=0.57 s`, `app_boot=2.86 s`, **`total_recovery_to_ready=3.43 s`** (small synthetic dataset; excludes production TB-scale RTO).
- Verified over live HTTP: `/api/v1/health/live` & `/ready` (`200`), Office A login & case/hearing history, actual downloaded document SHA-256 exact match, Office B `404` on Office A case/doc, `ASSISTANT` `403` on export/delete, trashed document `404` on `/download-link`, restored `QUEUED` AI job visible on `/api/v1/ai/jobs`.

## Verified Application-Level Recovery Controls
- Upload DB failure triggers `storage.delete(storageKey)` orphan cleanup (`DocumentUploadSafetyTest`).
- `DocumentService.purgeExpiredTrash` (`DEF-022`/`DEF-023`) deletes `document_segments` → `document_extractions` → `documents` transactionally (`FOR UPDATE SKIP LOCKED`), writes a durable `storage_cleanup_queue` row in the same DB transaction, and deletes file bytes via `deleteStrict()` after `STATUS_COMMITTED`. Failed/crashed deletions retry with exponential backoff (5–60 min) on `TrashPurgeJob`.
- Expired AI job lease (`lease_until < now()`) automatically reclaimed; stale/cancelled worker `complete()` rejected (`DocumentExtractionAndAiJobTest`).
- `AiUsage` retains `UNKNOWN` and token reservation on lost provider response (`AiGenerationTest`).
- `LocalDatabase` fails closed if `LOCAL_DB_URL` is missing or points off loopback (`LocalDatabaseTest`).

## Not Yet Verified (Production Recovery Gaps)
- Cloud storage bucket backup/restore alongside PostgreSQL snapshot (point-in-time alignment in staging/prod).
- Scheduled automated backups, cross-region replication, and agreed RPO/RTO targets.
- Real Cloud Run instance restart/redeploy recovery and multi-instance failover drill.
- Database-unavailable runtime interruption drill during active HTTP traffic.
