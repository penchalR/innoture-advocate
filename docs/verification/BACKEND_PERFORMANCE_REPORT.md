# Backend Performance Report

## Measured Query Plans (PostgreSQL 17.12, 100 Synthetic Offices / 5,000 Cases / 10,000 Hearings)
Executed via `EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)` on restored disposable cluster after `ANALYZE`.

| Query | Plan / Index Used | Execution Time |
|---|---|---:|
| `cases` search (office-scoped, `archived=false`, limit 20) | `Bitmap Index Scan on idx_cases_office_status` + top-N heapsort (30 kB) | **0.039 ms** |
| `hearings` next eligible hearing (case-scoped, `SCHEDULED`, `>= CURRENT_DATE`) | `Index Scan using idx_hearings_case_status_date` | **0.012 ms** |
| `hearings` diary date lookup (office + date) | `Index Scan using idx_hearings_office_date` | **0.016 ms** |
| `ai_jobs` claimable queue lookup (`status='QUEUED'`) | `Index Scan using idx_ai_jobs_claimable` | **0.004 ms** |

Zero sequential scans occurred on the 4 core hot paths.

## Confirmed Efficiency Repairs
- `HearingService.refreshNextHearingDate`: replaced office-wide hearing scan with single case-scoped index lookup.
- `DiaryService` (`diary` + `pendingUpdates`): batched `findByOfficeIdAndIdIn` for cases, clients, users, and recorded proceedings.
- `CaseController.rows` (`DEF-014` fixed): batch-loaded hearings, proceedings, clients, advocates, and reference bundle once per page. Verified via `BackendAuditVerificationTest.def014CasesListQueryCountIsBoundedAcrossPageSizes` (Hibernate prepared-statement count for `size=12` equals `size=2` and is `<= 15`).
- `CaseRepository.search` & `ClientRepository.search` (`DEF-011` fixed): deterministic `id` tie-breaker sorts verified across multi-page tied datasets.
- `ClientService.search`: added `page >= 0, size 1..500` pagination bounds (`DEF-005`).

## Exploratory 100-Office HTTP Load Test (2026-12-24, Local Loopback)
Real `AdvocateOfficeApplication` (`gcp` profile, Hikari `maximum-pool-size=4`, PostgreSQL `17.12`, **101 offices, 982 cases, 1,961 hearings**) serving 200 HTTP requests per tier across 20 distinct authenticated offices (`/api/v1/cases?size=20`, `/api/v1/diary`, `/api/v1/dashboard`).

| Concurrency | Requests | Errors | Throughput (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | JVM RSS (MB) |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 200 | 0 (0.00%) | 224.8 | 3.92 | 9.37 | 14.62 | 473.8 |
| 10 | 200 | 0 (0.00%) | 1,621.3 | 5.01 | 12.41 | 15.19 | 479.6 |
| 25 | 200 | 0 (0.00%) | 1,859.8 | 9.66 | 29.32 | 33.32 | 528.3 |
| 50 | 200 | 0 (0.00%) | 1,991.2 | 16.82 | 53.66 | 59.97 | 533.8 |

Zero cross-office leakage observed across all responses.

## Realistic Mixed-Workload Read/Write + Auth-Flood Test (2026-12-24, Boot `3.5.16`)
20 concurrent threads across 20 offices executing client create, case create/update (`expectedVersionLock`), hearing create, task create/update, doc upload/approve/download, AI job create, cases/diary/dashboard reads, AND 45 concurrent failed-login flood requests (`0` errors, `580.9 MB` RSS, `1,285.0 rps`, `0.64 s` total):

| Operation | n | Errors | p50 (ms) | p95 (ms) | p99 (ms) |
|---|---:|---:|---:|---:|---:|
| `ai_job_create` | 60 | 0 | 7.1 | 24.8 | 27.8 |
| `auth_flood` (`401`/`429`) | 45 | 0 | 4.2 | 6.8 | 8.0 |
| `case_create` | 60 | 0 | 33.2 | 79.1 | 79.6 |
| `case_update` | 60 | 0 | 21.0 | 29.5 | 29.9 |
| `cases_list` | 60 | 0 | 13.5 | 28.5 | 29.1 |
| `client_create` | 60 | 0 | 8.8 | 32.5 | 33.9 |
| `dashboard` | 60 | 0 | 18.5 | 26.1 | 26.8 |
| `diary` | 60 | 0 | 3.6 | 10.7 | 11.5 |
| `doc_approve` | 60 | 0 | 11.5 | 22.6 | 23.4 |
| `doc_download` | 60 | 0 | 12.4 | 24.4 | 26.5 |
| `doc_upload` | 60 | 0 | 11.2 | 28.1 | 31.0 |
| `hearing_create` | 60 | 0 | 11.3 | 21.6 | 22.4 |
| `task_create` | 60 | 0 | 10.7 | 15.7 | 15.9 |
| `task_update` | 60 | 0 | 9.9 | 13.2 | 14.1 |

DB verified after run: `cases=60, clients=60, docs=60, unapproved_docs=0, ai_jobs=60, rate_limit_buckets=3, locked_buckets=3`.

## Open Performance Items & Caveats
- This benchmark is **exploratory only** (single local macOS loopback instance, read-only mix, 982 cases, no WAN/TLS, no uploads/extractions/AI calls). It is **NOT** an approved production SLO or capacity certification.
- Peak concurrency assumptions, Hikari pool sizing for Cloud SQL, and staging load testing (with writes/uploads/AI jobs) require owner approval.
