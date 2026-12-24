# Backend Test Execution Log

## Environment
- Commit: `8ea16d0999a1517259f6e015c5826c3543940390` (branch `codex/specification-compliance`, uncommitted audit repairs)
- Java: OpenJDK `17.0.21.1` (Homebrew, aarch64 macOS 26.6)
- Maven: Apache Maven `3.9.9` (`tools/maven`)
- PostgreSQL: `17.12` (Homebrew, disposable loopback clusters per test run)
- Command: `cd backend && JAVA_HOME=/opt/homebrew/opt/openjdk@17 PATH=/opt/homebrew/opt/postgresql@17/bin:/opt/homebrew/bin:/usr/bin:/bin:/usr/sbin:/sbin ../tools/maven/bin/mvn -B -o -Dmaven.repo.local=/private/tmp/advocate-maven-repository test`

## Verification Passes (Logical Separation Note)
Separate AI agents were **not** launched; three sequential passes were executed directly in this session:
1. **Requirements & adversarial test authoring**: wrote `AdversarialBackendAuditTest` without assuming existing code correctness.
2. **Failure reproduction run (pre-repair)**: **4 of 5** adversarial tests failed, reproducing `DEF-001` (`403` vs `200`), `DEF-004` (`2027-01-02` vs `2026-12-21`), `DEF-005` (`size=501` → `200`), and `DEF-007` (`[200,409,409,200,200,200]`). Subsequent runs reproduced `DEF-012` (aborted PG tx on duplicate `Idempotency-Key`) and `DEF-013` (`3× 200` on concurrent signup review).
3. **Deterministic post-repair execution (pass 4 — Boot `3.5.16` / PDFBox `3.0.8` / PGJDBC `42.7.15`, 2026-12-24)**:
   - Reconciled from raw Surefire XMLs: **23 suites, 88 tests discovered, 84 passed, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in; **not** counted as passed). Duration: `43.59 s` (including Maven Central dependency downloads).
   - `DEF-017` resolved: `Flyway upgrade recommended` warning absent (Flyway `11.7.2` supports PostgreSQL `17.12`).
   - `DEF-018` resolved: real PDFBox `3.0.8` tests passing (`multi-page`, `mixed scanned+text`, `scanned`, `encrypted`, `empty`, `>200 pages`, `corrupted`).
   - **6/6 isolated negative/mutation checks KILLED** (including `pdf-page-limit` on `SafeDocumentExtractor`).
   - **Realistic mixed-workload + auth-flood HTTP test (`gcp` profile, 20 offices, 20 threads)**: **825 ops in `0.64 s` (`1,285.0 rps`), `0` errors, `580.9 MB` RSS**; DB verified `cases=60, clients=60, docs=60, unapproved_docs=0, ai_jobs=60, locked_buckets=3`.

## Per-Suite Breakdown (Latest Run — 2026-12-24, Flyway V1–V8)
| Suite | Tests | Failures | Errors | Skipped | Time |
|---|---:|---:|---:|---:|---:|
| `AdversarialBackendAuditTest` | 5 | 0 | 0 | 0 | 3.60 s |
| `AuthAndRoleMatrixTest` | 10 | 0 | 0 | 0 | 0.83 s |
| `BackendAuditVerificationTest` | 5 | 0 | 0 | 0 | 2.03 s |
| `DocumentAuthorizationTest` | 4 | 0 | 0 | 0 | 4.84 s |
| `DocumentExtractionAndAiJobTest` | 2 | 0 | 0 | 0 | 0.49 s |
| `HearingFlowTest` | 8 | 0 | 0 | 0 | 0.62 s |
| `OfficeSignupRequestTest` | 1 | 0 | 0 | 0 | 0.44 s |
| `PaginationValidationTest` | 1 | 0 | 0 | 0 | 0.31 s |
| `ReleaseBlockerResolutionTest` | 3 | 0 | 0 | 0 | 0.82 s |
| `TenantIsolationTest` | 1 | 0 | 0 | 0 | 0.43 s |
| `WorkspaceDraftAndSummaryTest` | 2 | 0 | 0 | 0 | 0.50 s |
| `SafeOutboundUrlValidatorTest` | 2 | 0 | 0 | 0 | 0.00 s |
| `JwtServiceTest` | 7 | 0 | 0 | 0 | 0.01 s |
| `LocalDatabaseTest` | 3 | 0 | 0 | 0 | 0.00 s |
| `AiEvaluationApiTest` | 1 | 0 | 0 | 0 | 1.02 s |
| `AiGenerationTest` | 8 | 0 | 0 | 0 | 0.15 s |
| `AiJobWorkerTest` | 3 | 0 | 0 | 0 | 0.08 s |
| `AiUsageTest` | 1 | 0 | 0 | 0 | 0.38 s |
| `ChatCompletionsProviderTest` | 6 | 0 | 0 | 0 | 0.07 s |
| `WebAccessTest` | 4 | 0 | 0 | 0 | 0.13 s |
| `DocumentUploadSafetyTest` | 3 | 0 | 0 | 0 | 0.22 s |
| `SafeDocumentExtractorTest` | 4 | 0 | 0 | 0 | 0.03 s |
| `LiveOllamaTest` (opt-in local Ollama) | 4 | 0 | 0 | 4 | 0.00 s |
| **TOTAL** | **88** | **0** | **0** | **4** | **20.45 s** |

## Additional Executed Infrastructure Evidence
- **Flyway V1–V8**: validated and applied from empty schema on PostgreSQL 17.12 (both Spring Boot tests and standalone `psql`).
- **Complete App Backup & Restore Drill (2026-12-24, `gcp` profile)**: booted real `AdvocateOfficeApplication` with CSPRNG `JWT_SECRET` against restored PG17 cluster + restored storage dir; `db_backup=0.05 s`, `file_backup=<0.01 s`, `data_restore=0.57 s`, `app_boot=2.86 s`, `total_recovery_to_ready=3.43 s`; verified `/health/live`, `/health/ready`, SHA-256 download match, tenant `404`, `ASSISTANT` `403`, trash `404`, restored `QUEUED` AI job.
- **Exploratory 100-office HTTP Load Test (2026-12-24, local loopback)**: 101 offices, 982 cases, 1,961 hearings, Hikari pool=4 — `conc=1`: 224.8 rps (p95 9.37 ms); `conc=10`: 1,621.3 rps (p95 12.41 ms); `conc=25`: 1,859.8 rps (p95 29.32 ms); `conc=50`: 1,991.2 rps (p95 53.66 ms); **0% error rate, zero cross-office leakage**. (Exploratory local benchmark only — not an approved production SLO.)
- **5/5 Isolated Negative / Mutation Checks KILLED** (all in temp copies, repo unchanged):
  1. `advocate-assignment-guard` (`CaseService.getAccessible`) → KILLED (`expected:<403> but was:<200>`).
  2. `doc-deleted-download` (`DocumentService.openVerified`) → KILLED (`expected:<401> but was:<200>`).
  3. `hearing-stale-next-date` (`CaseController.rows`) → initially survived; test strengthened with actual past `SCHEDULED` row → **KILLED** (`expected: 2027-01-03`).
  4. `rate-limiter-noop` (`LoginRateLimiter.checkAllowed`) → KILLED (`AssertionError`).
  5. `ai-job-cancel-guard` (`AiJobService`) → KILLED.
- **Mutation testing (PIT)**: **NOT_TESTED** (PIT Maven plugin not present in offline cache).
