# Error catalogue

All 100 specified scenarios are retained below. Required behavior is copied from the specification. No scenario is VERIFIED at initialization. Proposed causes are hypotheses until reproduced. Each item must gain concrete source mapping, prevention, handling, recovery and test evidence before closure.


## ERR-001 — Node/npm command not found.

- Status — NOT STARTED
- Potential cause — Node/npm command not found arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Diagnose installation and PATH. Verify supported runtime and package-manager versions.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Node/npm command not found.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-002 — Java/Maven command not found.

- Status — NOT STARTED
- Potential cause — Java/Maven command not found arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Verify Java version, JAVA_HOME, PATH and wrapper files.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Java/Maven command not found.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-003 — Missing package.json or pom.xml.

- Status — NOT STARTED
- Potential cause — Missing package.json or pom.xml arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Identify the correct module directory.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Missing package.json or pom.xml.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-004 — Dependency/version incompatibility.

- Status — NOT STARTED
- Potential cause — Dependency/version incompatibility arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Inspect dependency resolution and installed SDK versions. Avoid arbitrary upgrades.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Dependency/version incompatibility.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-005 — Missing gcloud executable.

- Status — NOT STARTED
- Potential cause — Missing gcloud executable arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Inspect existing local credential/configuration code. Use the approved configuration path. Do not hardcode cloud secrets.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Missing gcloud executable.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-006 — Missing configuration.

- Status — NOT STARTED
- Potential cause — Missing configuration arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Fail early with the names of required variables, without revealing secret values.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Missing configuration.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-007 — Port already in use.

- Status — NOT STARTED
- Potential cause — Port already in use arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Identify the conflicting process and configure the intended port safely.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Port already in use.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-008 — CORS or API base URL failure.

- Status — NOT STARTED
- Potential cause — CORS or API base URL failure arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Verify actual origins and endpoint paths. Do not use unrestricted production CORS as a fix. 
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “CORS or API base URL failure.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-009 — Database connection refused.

- Status — NOT STARTED
- Potential cause — Database connection refused arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Verify network access, host, port and service availability. Return an actionable startup or service-health error.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Database connection refused.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-010 — Invalid database credentials.

- Status — NOT STARTED
- Potential cause — Invalid database credentials arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Check secret configuration and database roles. Do not expose credentials in logs.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Invalid database credentials.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-011 — Flyway checksum mismatch.

- Status — NOT STARTED
- Potential cause — Flyway checksum mismatch arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Inspect migration history and original migration content. Restore the expected migration or create a corrective migration after analysis. Do not blindly use repair or clean.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Flyway checksum mismatch.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-012 — Duplicate or invalid records.

- Status — NOT STARTED
- Potential cause — Duplicate or invalid records arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Enforce business uniqueness and database constraints. Return a meaningful conflict or validation response.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Duplicate or invalid records.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-013 — Foreign-key failure.

- Status — NOT STARTED
- Potential cause — Foreign-key failure arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Validate related record existence and tenant ownership.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Foreign-key failure.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-014 — Concurrent edits.

- Status — IN PROGRESS
- Potential cause — Two users update the same draft, summary, or case record simultaneously.
- Required prevention, handling and recovery — Use version checks or appropriate transactional locking. Return a conflict instead of silently losing changes.
- Implemented prevention — `ai_drafts`, `ai_summaries`, and `cases` (`V7__case_version_lock.sql`) enforce `expectedVersionLock` checks and increment `version_lock`.
- Implemented error handling — Stale writes return HTTP 409 (`conflict`) without overwriting newer versions.
- Implemented recovery — Caller reloads the latest version and merges edits.
- Source files — `V5__drafts_summaries_and_templates.sql`, `V7__case_version_lock.sql`, `DraftAndSummaryService.java`, `CaseService.java`, `WorkspaceDraftAndSummaryTest.java`, `AuthAndRoleMatrixTest.java`.
- Verification method — `WorkspaceDraftAndSummaryTest` and `AuthAndRoleMatrixTest` on PostgreSQL 17.
- Test result — PARTIAL (2026-12-23): drafts, summaries, and cases reject stale `expectedVersionLock` with 409. Client/hearing-edit optimistic locking and frontend merge UI remain pending.
- Blockers — Client records and frontend conflict-merge UX remain pending.

## ERR-015 — Database connection pool exhausted.

- Status — NOT STARTED
- Potential cause — Database connection pool exhausted arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Investigate connection leaks, query duration and limits. Align connection pool sizing with deployment scaling.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Database connection pool exhausted.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-016 — Deadlocks or serialization failures.

- Status — NOT STARTED
- Potential cause — Deadlocks or serialization failures arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Keep transactions short. Retry only suitable transactions in a bounded manner.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Deadlocks or serialization failures.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-017 — Slow queries.

- Status — NOT STARTED
- Potential cause — Slow queries arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Measure execution plans and query counts. Add justified indexes and pagination. 
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Slow queries.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-018 — Expired or invalid token.

- Status — VERIFIED
- Potential cause — Expired, malformed, or wrongly signed bearer token, including tokens from before a local backend restart.
- Required prevention, handling and recovery — Return authentication failure and follow the established reauthentication flow.
- Implemented prevention — Local launcher persists a private signing key; signed token expiry and server account verification remain enforced. Anonymous authentication endpoints do not attach a stale bearer.
- Implemented error handling — Backend returns 401; the common frontend request path invalidates the current session, clears token and private cache, and protects all authenticated screens. Old-epoch responses are cancelled.
- Implemented recovery — Sign-in displays an expiration message and allows normal office selection and access.
- Source files — tools/local-setup.sh, application-local.yml, JwtService.java, app/src/lib/api.ts, session.ts, token-store.ts, app/src/app/_layout.tsx and login.tsx.
- Verification method — JwtServiceTest and isolated Chromium against the local backend. Place an invalid value in local storage and reload a protected route; also replace the bearer on a live protected GET using DevTools request interception, leaving the in-memory session otherwise valid. Verify sign-in, storage removal, successful reauthentication and protected reads.
- Test result — PASS: seven JWT tests (including expiration), server rejected invalid JWT with 401, both browser recovery scenarios passed, and a previously issued valid JWT returned 200 after a subsequent launcher restart.
- Blockers — None for verified API and browser recovery. Native device verification and unsaved draft preservation remain tracked separately.

## ERR-019 — User deactivated during an operation.

- Status — IN PROGRESS
- Potential cause — Account is deactivated while a JWT or queued AI job still exists.
- Required prevention, handling and recovery — Prevent unauthorized result access and further processing according to the agreed revocation semantics.
- Implemented prevention — `JwtAuthFilter` blocks deactivated accounts on every API call (401); `AiJobWorker` re-checks persisted `active` and `role` before invoking `AiGeneration` and fails revoked jobs permanently with `account_revoked`.
- Implemented error handling — API returns 401; worker records permanent `FAILED`/`account_revoked` without calling the provider.
- Implemented recovery — Only an office `ADMIN` can reactivate the account.
- Source files — `JwtAuthFilter.java`, `AiJobWorker.java`, `AuthAndRoleMatrixTest.java`, `AiJobWorkerTest.java`.
- Verification method — `AuthAndRoleMatrixTest.accessSyncIsAdminOnlyAndDeactivationInvalidatesTokens` and `AiJobWorkerTest.failsJobWhenAccountIsDeactivatedBeforeExecution`.
- Test result — PARTIAL (2026-12-23): deactivated JWT returns 401 and deactivated queued AI job fails without provider call. Already-issued 600-second download links remain bearer capabilities per owner decision `REQ-04-013`.
- Blockers — Full in-flight provider-cancellation semantics remain unverified against live providers.

## ERR-020 — Role changed while token remains valid.

- Status — VERIFIED
- Potential cause — A JWT issued before a role change could remain valid until expiration if the backend trusted role claims without checking persisted account state.
- Required prevention, handling and recovery — Check current permissions or session validity.
- Implemented prevention — `JwtAuthFilter` loads the persisted user by `(officeId, id)` on every request and verifies `active == true` and `user.role == account.role`.
- Implemented error handling — Rejects mismatched role with HTTP 401 JSON (`{"code":"unauthorized","message":"Invalid or expired token"}`) and sets `Cache-Control: no-store` on `/auth/me`.
- Implemented recovery — User must sign in again to obtain a token carrying the updated role.
- Source files — `backend/src/main/java/com/advocate/office/config/JwtAuthFilter.java`, `backend/src/test/java/com/advocate/office/AuthAndRoleMatrixTest.java`.
- Verification method — `AuthAndRoleMatrixTest.roleChangeInvalidatesExistingJwtAndProtectedResponsesDisableCaching` against isolated PostgreSQL 17.
- Test result — PASS (2026-12-23): demoting `ADVOCATE` to `ASSISTANT` immediately caused the old JWT to return 401; fresh login issued `ASSISTANT` role.
- Blockers — None for API rejection. In-flight AI/async operation revocation semantics remain separate under REQ-09-007 and ERR-019.

## ERR-021 — Cross-office resource identifier submitted.

- Status — NOT STARTED
- Potential cause — Cross-office resource identifier submitted arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Deny access without exposing another tenant's data.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Cross-office resource identifier submitted.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-022 — Previous-account data remains visible.

- Status — IN PROGRESS
- Potential cause — Logout cleared TanStack Query cache after awaiting storage deletion without aborting in-flight requests, guarding session-epoch races across `hydrate()`/`login()`/`logout()`, or scoping query keys by user ID.
- Required prevention, handling and recovery — Cancel, isolate and clear private caches and stores.
- Implemented prevention — `api.ts` maintains a per-session `AbortController` and `sessionEpoch`; `session.ts` aborts requests, cancels and clears `queryClient`, and clears Zustand state synchronously before awaiting token removal; `token-store.ts` guards async reads with a monotonic `version`; `queries.ts` scopes query keys by `user.id` and forwards `signal`.
- Implemented error handling — Aborted or cross-epoch API responses throw `ApiError('SESSION_CHANGED', ..., 0)` and cannot repopulate the new user's cache or session state.
- Implemented recovery — Clean sign-in starts a fresh session epoch and empty cache.
- Source files — `app/src/lib/api.ts`, `app/src/lib/session.ts`, `app/src/lib/queries.ts`, `app/src/lib/token-store.ts`.
- Verification method — `npx tsc --noEmit`, Expo lint, invalid-bearer recovery in a real browser, and account-switch/cache checks.
- Test result — PARTIAL (2026-12-29): typecheck and lint PASS. Browser verified storage removal, sign-in redirection and subsequent reauthentication after an active authenticated request received 401. Switched from Cedar Legal to Maple Legal and verified Cedar-only reference data was absent from Maple's matter form.
- Blockers — Delayed-response race, back-navigation and native-device verification pending.

## ERR-023 — Leaked document download link.

- Status — NOT STARTED
- Potential cause — Leaked document download link arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Use short-lived scoped links or authorized downloads. Document revocation limitations of the chosen method.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Leaked document download link.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-024 — Secret accidentally committed.

- Status — NOT STARTED
- Potential cause — Secret accidentally committed arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Remove it from active use, rotate or revoke it through the authorized process, and investigate exposure. Removing it from the latest commit alone is insufficient. 
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Secret accidentally committed.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-025 — Wrong file extension or forged MIME type.

- Status — IN PROGRESS
- Potential cause — Client uploads a disallowed extension or renames arbitrary bytes to `.pdf`/`.docx` with a forged `Content-Type`.
- Required prevention, handling and recovery — Validate file signatures and parser compatibility.
- Implemented prevention — `DocumentService.upload` enforces an allowlist (`pdf`, `docx`, `txt`, `png`, `jpg`/`jpeg`), validates magic bytes / strict UTF-8 without NUL bytes, and stores the server-detected MIME type instead of the client header.
- Implemented error handling — Rejects mismatched signatures or disallowed extensions with HTTP 415 (`unsupported_media_type`).
- Implemented recovery — User uploads a valid supported document format.
- Source files — `backend/src/main/java/com/advocate/office/domain/document/DocumentService.java`, `DocumentAuthorizationTest.java`.
- Verification method — `DocumentAuthorizationTest.uploadValidatesSignaturesRejectsBadFilesAndSetsSafeRequestIdAndFilename` on disposable PostgreSQL 17.
- Test result — PARTIAL (2026-12-23): forged PDF and `.exe` return 415; valid PDF/DOCX magic bytes return 200 with server-detected content type. Deep parser validation (Stage 4) remains pending.
- Blockers — Full PDF/DOCX structure parsing and zip-bomb limits tracked in Stage 4 (`ERR-027`, `ERR-032`).

## ERR-026 — Empty document.

- Status — VERIFIED
- Potential cause — User uploads a zero-byte file.
- Required prevention, handling and recovery — Reject or explain that no usable content was found.
- Implemented prevention — `DocumentService.upload` checks both `file.isEmpty()` and `bytes.length == 0` before writing to storage or DB.
- Implemented error handling — Returns HTTP 400 (`validation_error`) with `requestId` and `retryable: false`.
- Implemented recovery — User selects a non-empty supported document and uploads again.
- Source files — `backend/src/main/java/com/advocate/office/domain/document/DocumentService.java`, `DocumentAuthorizationTest.java`.
- Verification method — `DocumentAuthorizationTest.uploadValidatesSignaturesRejectsBadFilesAndSetsSafeRequestIdAndFilename` on disposable PostgreSQL 17.
- Test result — PASS (2026-12-23): zero-byte upload returns 400 with `requestId` and `retryable: false`.
- Blockers — None for empty file uploads. Whitespace-only/unextractable text detection remains for Stage 4 extraction.

## ERR-027 — Corrupted PDF or DOCX.

- Status — IN PROGRESS
- Potential cause — Corrupted ZIP/XML inside a `.docx` archive or corrupted PDF bytes.
- Required prevention, handling and recovery — Return document extraction failure. Preserve the user's original record where appropriate.
- Implemented prevention — `SafeDocumentExtractor` validates ZIP structure, `word/document.xml` presence, and XML well-formedness without modifying the stored file.
- Implemented error handling — Returns `FAILED` (`CORRUPTED_DOCX`) while preserving the uploaded original document.
- Implemented recovery — User uploads a repaired or plain-text copy.
- Source files — `SafeDocumentExtractor.java`, `DocumentExtractionService.java`, `SafeDocumentExtractorTest.java`.
- Verification method — `SafeDocumentExtractorTest.extractsDocxParagraphsAndBlocksXxeAndCorruption`.
- Test result — PARTIAL (2026-12-23): corrupted DOCX returns `FAILED`/`CORRUPTED_DOCX`. PDF structural corruption parsing awaits Apache PDFBox approval.
- Blockers — PDF parser dependency pending.

## ERR-028 — Password-protected PDF.

- Status — IN PROGRESS
- Potential cause — Uploaded PDF contains an encryption dictionary (`/Encrypt`).
- Required prevention, handling and recovery — Explain that content cannot be processed.
- Implemented prevention — `SafeDocumentExtractor.detectPdf` detects `/Encrypt` token safely.
- Implemented error handling — Returns `FAILED` (`ENCRYPTED_PDF`, `"Password-protected PDF cannot be extracted"`).
- Implemented recovery — User uploads an unlocked copy or plain-text version.
- Source files — `SafeDocumentExtractor.java`, `SafeDocumentExtractorTest.java`.
- Verification method — `SafeDocumentExtractorTest.flagsImagesAsOcrRequiredAndDetectsEncryptedOrUnconfiguredPdf`.
- Test result — PARTIAL (2026-12-23): `/Encrypt` PDF returns `FAILED`/`ENCRYPTED_PDF`. Full parser-level encryption check awaits Apache PDFBox.
- Blockers — Apache PDFBox dependency pending.

## ERR-029 — Scanned document without searchable text.

- Status — IN PROGRESS
- Potential cause — Uploaded image (`PNG`/`JPEG`) or image-only PDF lacks extractable text.
- Required prevention, handling and recovery — Route to approved OCR or report OCR required.
- Implemented prevention — Per owner decision `REQ-04-008` (flag-only for v1), `DocumentService.upload` marks uploaded PNG/JPEG images with `extraction_status = 'OCR_REQUIRED'`.
- Implemented error handling — Status is persisted in `documents.extraction_status` and exposed on document API views.
- Implemented recovery — User or office provides text-based document until OCR integration is authorized.
- Source files — `V3__saas_onboarding_and_document_lifecycle.sql`, `DocumentService.java`, `DocumentAuthorizationTest.java`.
- Verification method — `DocumentAuthorizationTest.documentLifecycleEnforcesRolesOcrFlagProvenanceAndOneMonthRetention` on disposable PostgreSQL 17.
- Test result — PARTIAL (2026-12-23): PNG upload automatically sets `extractionStatus = OCR_REQUIRED`. Scanned image-only PDF detection remains pending Stage 4 text extraction.
- Blockers — PDF text extraction detection pending Stage 4.

## ERR-030 — OCR misreads names, amounts or dates.

- Status — NOT STARTED
- Potential cause — OCR misreads names, amounts or dates arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Preserve source image references. Flag uncertain extraction and require review.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “OCR misreads names, amounts or dates.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-031 — Very large document.

- Status — IN PROGRESS
- Potential cause — Oversized upload exceeds application limits.
- Required prevention, handling and recovery — Apply bounded parsing, file/page limits and chunking.
- Implemented prevention — `DocumentService.upload` enforces a 20 MiB cap (`MAX_UPLOAD_BYTES`) before writing to storage (below Spring's 25 MB multipart limit).
- Implemented error handling — Returns HTTP 413 (`payload_too_large`).
- Implemented recovery — User compresses or splits the file under 20 MiB and uploads again.
- Source files — `backend/src/main/java/com/advocate/office/domain/document/DocumentService.java`, `DocumentUploadSafetyTest.java`.
- Verification method — `DocumentUploadSafetyTest.rejectsOversizedUploadWith413AndSanitizesPathTraversalFilename` (unit test).
- Test result — PARTIAL (2026-12-23): 20 MiB + 1 byte returns 413. Document page limits and chunked extraction remain for Stage 4.
- Blockers — Bounded document parsing/page limits pending Stage 4.

## ERR-032 — Compressed file expansion or malicious upload.

- Status — IN PROGRESS
- Potential cause — DOCX zip bomb, excessive archive entries, or XML external entity (XXE) payload.
- Required prevention, handling and recovery — Enforce decompression limits, safe parsing and configured malware controls.
- Implemented prevention — `SafeDocumentExtractor` caps ZIP entries (200), total uncompressed bytes (5 MiB), and `word/document.xml` (2 MiB); disables DTDs, XInclude, and external XML entities.
- Implemented error handling — Returns `FAILED` (`ZIP_BOMB_LIMIT` or `CORRUPTED_DOCX`).
- Implemented recovery — Reject malicious archive and preserve application stability.
- Source files — `SafeDocumentExtractor.java`, `SafeDocumentExtractorTest.java`.
- Verification method — `SafeDocumentExtractorTest.extractsDocxParagraphsAndBlocksXxeAndCorruption`.
- Test result — PARTIAL (2026-12-23): XXE DOCX payload blocked with `CORRUPTED_DOCX`. Malware scanning remains unconfigured.
- Blockers — Zip-bomb unit fixture and configured malware scanner remain pending.

## ERR-033 — File upload interrupted.

- Status — NOT STARTED
- Potential cause — File upload interrupted arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Support appropriate retry/resume behavior and cleanup of incomplete uploads.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “File upload interrupted.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-034 — Upload succeeds but database save fails.

- Status — VERIFIED
- Potential cause — Object is persisted to `DocumentStorage` and then `DocumentRepository.save` throws an exception.
- Required prevention, handling and recovery — Reconcile and clean orphaned storage objects. Do not expose unregistered files.
- Implemented prevention — `DocumentService.upload` wraps DB persistence in `try/catch (RuntimeException)` and calls `storage.delete(storageKey)` before rethrowing; transaction rolls back so no partial DB row is exposed.
- Implemented error handling — Original failure propagates to `GlobalExceptionHandler` with safe error response and `requestId`.
- Implemented recovery — Orphaned file is deleted immediately on failure; user can retry upload cleanly.
- Source files — `backend/src/main/java/com/advocate/office/domain/document/DocumentService.java`, `DocumentStorage.java`, `LocalDiskStorage.java`, `DocumentUploadSafetyTest.java`.
- Verification method — `DocumentUploadSafetyTest.deletesStoredObjectWhenDatabaseSaveFails`.
- Test result — PASS (2026-12-23): simulated DB save exception triggers `storage.delete("orphan-key-123")`.
- Blockers — Periodic orphan reconciliation job for cloud storage / process-crash scenarios remains for Stage 8.

## ERR-035 — Unsupported text encoding or language.

- Status — NOT STARTED
- Potential cause — Unsupported text encoding or language arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Detect when possible and return an actionable error. 
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Unsupported text encoding or language.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-036 — HTTP 400.

- Status — NOT STARTED
- Potential cause — HTTP 400 arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Validate the outgoing request and source-specific fields. Do not blindly retry malformed requests.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 400.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-037 — HTTP 401.

- Status — NOT STARTED
- Potential cause — HTTP 401 arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Check expired or incorrect approved source credentials.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 401.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-038 — HTTP 403.

- Status — NOT STARTED
- Potential cause — HTTP 403 arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Check access permissions and source policy. Do not attempt to bypass restrictions.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 403.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-039 — HTTP 404.

- Status — NOT STARTED
- Potential cause — HTTP 404 arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Confirm URL and resource identity. Mark unavailable sources and distinguish missing data from temporary retrieval failure.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 404.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-040 — HTTP 429.

- Status — NOT STARTED
- Potential cause — HTTP 429 arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Respect Retry-After where supplied. Apply bounded backoff with jitter. Check quota, traffic and concurrency.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 429.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-041 — HTTP 500/502/503.

- Status — NOT STARTED
- Potential cause — HTTP 500/502/503 arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Retry only appropriately transient failures. Stop after the configured limit and communicate outage.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 500/502/503.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-042 — HTTP 504 or network timeout.

- Status — NOT STARTED
- Potential cause — HTTP 504 or network timeout arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Bound the waiting time. Preserve operation state and prevent accidental duplicate processing.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “HTTP 504 or network timeout.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-043 — CAPTCHA appears.

- Status — NOT STARTED
- Potential cause — CAPTCHA appears arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Stop automated retrieval. Offer the permitted manual import workflow.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “CAPTCHA appears.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-044 — Website changes its HTML structure.

- Status — NOT STARTED
- Potential cause — Website changes its HTML structure arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Detect missing required elements. Mark the connector incompatible. Update the isolated parser and regression fixtures.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Website changes its HTML structure.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-045 — Website returns HTTP 200 with an error/login page.

- Status — NOT STARTED
- Potential cause — Website returns HTTP 200 with an error/login page arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Validate expected response structure and content.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Website returns HTTP 200 with an error/login page.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-046 — JavaScript-rendered website contains no data in raw HTML.

- Status — NOT STARTED
- Potential cause — JavaScript-rendered website contains no data in raw HTML arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Use an approved API or supported permitted retrieval mechanism. Otherwise switch to manual import.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “JavaScript-rendered website contains no data in raw HTML.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-047 — Search pagination repeats results.

- Status — NOT STARTED
- Potential cause — Search pagination repeats results arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Detect repeated page tokens and duplicate source IDs. Enforce page and result limits.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Search pagination repeats results.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-048 — Duplicate judgments across sources.

- Status — NOT STARTED
- Potential cause — Duplicate judgments across sources arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Deduplicate using reliable identifiers and metadata. Use content hashes where appropriate. Preserve provenance.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Duplicate judgments across sources.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-049 — Same party names in different cases.

- Status — NOT STARTED
- Potential cause — Same party names in different cases arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Confirm court, identifiers and dates. Do not merge records based on names alone.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Same party names in different cases.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-050 — Old or stale court information.

- Status — NOT STARTED
- Potential cause — Old or stale court information arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Display retrieval date and available source timestamps. Do not represent cached results as live information.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Old or stale court information.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-051 — Conflicting information from multiple sources.

- Status — NOT STARTED
- Potential cause — Conflicting information from multiple sources arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Preserve provenance and display the discrepancy. Require review before changing case records.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Conflicting information from multiple sources.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-052 — Source coverage is incomplete.

- Status — NOT STARTED
- Potential cause — Source coverage is incomplete arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Report the actual sources searched and their limitations. Do not infer that no relevant judgment exists.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Source coverage is incomplete.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-053 — TLS, DNS or network failure.

- Status — NOT STARTED
- Potential cause — TLS, DNS or network failure arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Diagnose connectivity and certificate configuration. Do not disable certificate validation.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “TLS, DNS or network failure.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-054 — Website redirects to an unsafe destination.

- Status — IN PROGRESS
- Potential cause — Outbound HTTP client or redirect chain points to HTTP, non-allowlisted host, non-443 port, loopback, RFC1918 private range, link-local/cloud metadata (`169.254.169.254`), CGNAT, or IPv6 ULA (`fc00::/7`).
- Required prevention, handling and recovery — Enforce source and destination validation on each hop. Reject access to internal services.
- Implemented prevention — `SafeOutboundUrlValidator.validate` enforces HTTPS, explicit host allowlist, port 443, no embedded credentials, and blocks internal/metadata IPv4 and IPv6 addresses.
- Implemented error handling — Throws `IllegalArgumentException` before any socket connection is opened.
- Implemented recovery — Caller aborts retrieval and marks the external target unsafe.
- Source files — `SafeOutboundUrlValidator.java`, `SafeOutboundUrlValidatorTest.java`.
- Verification method — `SafeOutboundUrlValidatorTest` (unit tests across all blocked ranges and URL rules).
- Test result — PARTIAL (2026-12-23): validator unit tests PASS (2/2). Per-hop redirect pinning will be wired when an approved outbound connector exists.
- Blockers — Approved external connector and DNS-rebind socket pinning pending Stage 7.

## ERR-055 — Download unexpectedly returns huge content.

- Status — NOT STARTED
- Potential cause — Download unexpectedly returns huge content arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Enforce streaming size limits and safely stop reading.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Download unexpectedly returns huge content.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-056 — Source licensing or access terms change.

- Status — NOT STARTED
- Potential cause — Source licensing or access terms change arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Disable the affected automated integration until permitted usage is established again. 
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Source licensing or access terms change.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-057 — Invalid provider credentials.

- Status — IN PROGRESS
- Potential cause — Invalid or revoked key or missing account permission.
- Prevention and handling — Stop after the first 401 or 403 and return ai_provider_configuration without upstream details.
- Recovery — Correct the server-side credential and confirm the free plan before a new request.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — ChatCompletionsProviderTest.invalidKeyIsAnActionableConfigurationFailure. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-058 — Model unavailable or retired.

- Status — IN PROGRESS
- Potential cause — Unknown model ID or removed deployment.
- Prevention and handling — Report ai_model_unavailable on upstream 404, pin the configured model through the request.
- Recovery — Review available models and evaluate a replacement before explicitly changing backend configuration.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — ChatCompletionsProviderTest.missingModelIsReportedWithoutFallback. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-059 — AI rate limit or quota exceeded.

- Status — IN PROGRESS
- Potential cause — Office allowance exhausted or provider returns 429.
- Prevention and handling — Reserve every attempt atomically, classify explicit temporary limits, stop on quota exhaustion.
- Recovery — Wait for UTC reset or the provider rate-limit interval. No paid upgrade is automatic.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — AiUsageTest, AiGenerationTest, ChatCompletionsProviderTest. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-060 — Input exceeds context capacity.

- Status — IN PROGRESS
- Potential cause — Source exceeds the configured section budget.
- Prevention and handling — Count UTF-8 bytes conservatively, preserve code points and split at whitespace when possible. Oversized operations fail explicitly.
- Recovery — Select a smaller source or configure a validated context budget.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — AiGenerationTest.unicodeChunkCoverageIsExact. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-061 — Output is truncated.

- Status — IN PROGRESS
- Potential cause — Provider stops at its output limit.
- Prevention and handling — Require stop finish reason and nonempty text. Suppress incomplete results.
- Recovery — Review source scope or adjust approved output budget before resubmission.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — ChatCompletionsProviderTest.truncatedContentCannotBecomeASuccessfulGeneration. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-062 — AI returns invalid JSON or schema.

- Status — NOT STARTED
- Potential cause — AI returns invalid JSON or schema arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Validate and attempt a bounded recovery. Do not persist invalid data as a successful result.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “AI returns invalid JSON or schema.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-063 — AI generates nonexistent citations.

- Status — VERIFIED
- Potential cause — Draft or summary payload references a nonexistent, deleted, cross-case, cross-office, or out-of-range document location.
- Required prevention, handling and recovery — Reject unknown source identifiers. Retrieve and verify cited original sources when permitted.
- Implemented prevention — `SourceRefValidator.validate` verifies every `documentId` exists in `actor.officeId()`, is non-deleted, belongs to `caseId` when case-scoped, and keeps `locationIndex` within extracted segment bounds.
- Implemented error handling — Rejects invalid citations with HTTP 400 (`validation_error`).
- Implemented recovery — Caller removes or corrects invalid citations against authorized case documents.
- Source files — `SourceRefValidator.java`, `DraftAndSummaryService.java`, `WorkspaceDraftAndSummaryTest.java`.
- Verification method — `WorkspaceDraftAndSummaryTest` on PostgreSQL 17.
- Test result — PASS (2026-12-23): random UUID, out-of-range paragraph index, cross-case doc ID, and soft-deleted doc ID all return 400.
- Blockers — External legal-authority citation verification awaits Stage 7.

## ERR-064 — AI references a real source for an unsupported statement.

- Status — NOT STARTED
- Potential cause — AI references a real source for an unsupported statement arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Check relevant passages. Distinguish existence of a source from support for a claim. Require qualified review for material legal interpretations.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “AI references a real source for an unsupported statement.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-065 — AI invents facts.

- Status — NOT STARTED
- Potential cause — AI invents facts arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Compare important structured fields with supplied facts. Flag unsupported assertions and require correction.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “AI invents facts.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-066 — AI changes dates or financial amounts.

- Status — IN PROGRESS
- Potential cause — Generated text alters or invents rupee amounts or 4-digit years absent from supplied sources.
- Required prevention, handling and recovery — Apply deterministic comparison where practical. Preserve original values and flag discrepancies.
- Implemented prevention — `SourceRefValidator.findUnmatchedAmountsOrYears` extracts currency/4-digit-year/large numeric tokens from source and generated text and flags unmatched tokens.
- Implemented error handling — Returns unmatched list for human review notes.
- Implemented recovery — Advocate reviews and corrects discrepancies before approval.
- Source files — `SourceRefValidator.java`, `WorkspaceDraftAndSummaryTest.java`.
- Verification method — `WorkspaceDraftAndSummaryTest.starterTemplatesAreExplicitlyMarkedUnapprovedAndAmountCheckerFlagsDiscrepancies`.
- Test result — PARTIAL (2026-12-23): flags invented `25000` and `2026` while preserving matched `12450` and `2025`. Wiring into live AI pipeline pending Stage 5/6 worker integration.
- Blockers — Full date-format parsing (e.g., `4 March 2025` vs `04/03/2025`) and AI pipeline wiring pending.

## ERR-067 — Uploaded document contains malicious instructions.

- Status — NOT STARTED
- Potential cause — Uploaded document contains malicious instructions arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Treat content as untrusted. Separate task instructions from document text. Prevent unauthorized tools and side effects.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Uploaded document contains malicious instructions.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-068 — AI refuses a request or returns filtered content.

- Status — NOT STARTED
- Potential cause — AI refuses a request or returns filtered content arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Display a clear processing limitation. Do not attempt to circumvent provider safety controls.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “AI refuses a request or returns filtered content.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-069 — Different runs produce different wording or conclusions.

- Status — NOT STARTED
- Potential cause — Different runs produce different wording or conclusions arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Version prompts and model settings. Evaluate factual and citation consistency. Do not assume low temperature guarantees determinism.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Different runs produce different wording or conclusions.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-070 — AI generates plausible but legally incorrect analysis.

- Status — NOT STARTED
- Potential cause — AI generates plausible but legally incorrect analysis arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Present as unreviewed assistance. Preserve primary-source evidence. Require advocate review.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “AI generates plausible but legally incorrect analysis.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-071 — Summary misses a key fact near the end of a document.

- Status — NOT STARTED
- Potential cause — Summary misses a key fact near the end of a document arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Track document processing coverage and test facts at different source positions.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Summary misses a key fact near the end of a document.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-072 — AI receives unnecessary confidential information.

- Status — IN PROGRESS
- Potential cause — Caller attempts to send arbitrary source text through an external evaluation.
- Prevention and handling — The server constructs the fictional source. External routes reject the private-source service entry point.
- Recovery — Use the server fixture. Real external data processing requires a separately approved policy and implementation.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — AiEvaluationApiTest, AiGenerationTest.externalRouteRefusesPrivateSourcesBeforeTransportOrReservation. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-073 — User clicks Generate twice.

- Status — IN PROGRESS
- Potential cause — Repeated identical job submission requests from double-click or client retry.
- Required prevention, handling and recovery — Use operation-level idempotency. Disable accidental repeated submission appropriately.
- Implemented prevention — `ai_jobs` enforces partial unique index `uq_ai_jobs_idempotency (office_id, requested_by, idempotency_key)` and `AiJobService.submit` returns the existing job row on duplicate key.
- Implemented error handling — Handles both lookup hit and `DuplicateKeyException` race cleanly.
- Implemented recovery — Returns the existing job ID and status without creating duplicate work.
- Source files — `V4__document_extraction_and_ai_jobs.sql`, `AiJobService.java`, `AiJobController.java`, `DocumentExtractionAndAiJobTest.java`.
- Verification method — `DocumentExtractionAndAiJobTest.aiJobsEnforceIdempotencyPermissionsClaimingLeaseRecoveryAndCancellation` on PostgreSQL 17.
- Test result — PARTIAL (2026-12-23): backend idempotency returns same job ID. Frontend button-disable UX deferred (backend-only phase).
- Blockers — Frontend UI integration pending.

## ERR-074 — Client loses connection after request submission.

- Status — NOT STARTED
- Potential cause — Client loses connection after request submission arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Recover the existing operation using its identifier.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Client loses connection after request submission.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-075 — Worker receives the same task twice.

- Status — VERIFIED
- Potential cause — Concurrent workers poll for the same `QUEUED` or due `RETRY_WAIT` AI job.
- Required prevention, handling and recovery — Use atomic job claiming and idempotent state/result writes.
- Implemented prevention — `AiJobService.claimNext` uses PostgreSQL `FOR UPDATE SKIP LOCKED` inside an atomic `UPDATE ... RETURNING *`; `complete`/`fail` require matching `status = 'RUNNING' AND lease_owner = ?`.
- Implemented error handling — Second worker receives empty result rather than claiming the active job.
- Implemented recovery — Job executes under a single active lease owner.
- Source files — `V4__document_extraction_and_ai_jobs.sql`, `AiJobService.java`, `DocumentExtractionAndAiJobTest.java`.
- Verification method — `DocumentExtractionAndAiJobTest.aiJobsEnforceIdempotencyPermissionsClaimingLeaseRecoveryAndCancellation` on PostgreSQL 17.
- Test result — PASS (2026-12-23): `worker-1` claims job; `worker-2` immediately receives `Optional.empty()`.
- Blockers — Multi-threaded contention benchmark and worker runner wiring remain for Stage 5/6.

## ERR-076 — Worker crashes while processing.

- Status — VERIFIED
- Potential cause — Worker terminates while a job is in `RUNNING` state, leaving a stale lease.
- Required prevention, handling and recovery — Detect expired work leases and recover from persisted progress.
- Implemented prevention — `AiJobService.claimNext` reclaims rows where `status = 'RUNNING' AND lease_until < now()`, assigns a new `lease_owner`, and rejects late writes from the old owner.
- Implemented error handling — Stale `complete(jobId, oldOwner, ...)` returns `false`.
- Implemented recovery — Next healthy worker resumes processing from PostgreSQL state.
- Source files — `V4__document_extraction_and_ai_jobs.sql`, `AiJobService.java`, `DocumentExtractionAndAiJobTest.java`.
- Verification method — `DocumentExtractionAndAiJobTest.aiJobsEnforceIdempotencyPermissionsClaimingLeaseRecoveryAndCancellation` on PostgreSQL 17.
- Test result — PASS (2026-12-23): after expiring `lease_until`, `worker-3` reclaims the job and `worker-2`'s stale `complete()` returns `false`.
- Blockers — Per-chunk checkpoint recovery awaits Stage 5 worker wiring.

## ERR-077 — Cancelled job produces a late response.

- Status — VERIFIED
- Potential cause — In-flight worker attempts to write a completed result after user cancelled the job.
- Required prevention, handling and recovery — Reject obsolete result writes. Explain that provider-side execution may already have incurred usage.
- Implemented prevention — `AiJobService.cancel` clears `lease_owner`/`lease_until` and transitions atomically to `CANCELLED`; `complete` requires `status = 'RUNNING' AND lease_owner = ?`.
- Implemented error handling — Late `complete()` returns `false` and does not overwrite `CANCELLED` or set `result_ref`; cancelling an already terminal job returns `409 Conflict`.
- Implemented recovery — Cancelled state remains authoritative; provider-side billing caveats are documented in `docs/AI_PROVIDERS.md`.
- Source files — `V4__document_extraction_and_ai_jobs.sql`, `AiJobService.java`, `AiJobController.java`, `DocumentExtractionAndAiJobTest.java`.
- Verification method — `DocumentExtractionAndAiJobTest.aiJobsEnforceIdempotencyPermissionsClaimingLeaseRecoveryAndCancellation` on PostgreSQL 17.
- Test result — PASS (2026-12-23): late `complete()` after cancel returns `false`, `resultRef` remains empty, and repeat cancel returns `409`.
- Blockers — None for job state machine; UI cancellation notice pending frontend integration.

## ERR-078 — Provider request succeeds but response is lost.

- Status — IN PROGRESS
- Potential cause — Provider generates an answer but the response times out or the connection drops.
- Prevention and handling — Persist UNKNOWN and the token reservation before sending. Uncertain failures stop without automatic retry.
- Recovery — Inspect the attempt ledger and provider metadata before resubmission.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — AiGenerationTest.permanentQuotaAndUncertainExecutionStopAfterOneAttempt. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-079 — Database save fails after AI generation.

- Status — NOT STARTED
- Potential cause — Database save fails after AI generation arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Retry persistence safely where possible. Avoid unnecessary repeated provider calls.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Database save fails after AI generation.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-080 — Users modify the same draft simultaneously.

- Status — VERIFIED
- Potential cause — Two users submit edits or section updates against the same draft `version_lock`.
- Required prevention, handling and recovery — Detect version conflicts and preserve recoverable edits.
- Implemented prevention — Atomic `UPDATE ai_drafts ... WHERE office_id = ? AND id = ? AND version_lock = ?` increments `version_lock` and appends an immutable `ai_draft_versions` row.
- Implemented error handling — Stale `expectedVersionLock` returns HTTP 409 (`conflict`) without overwriting the committed version.
- Implemented recovery — Client reloads latest version and merges edits while prior versions remain intact.
- Source files — `V5__drafts_summaries_and_templates.sql`, `DraftAndSummaryService.java`, `WorkspaceDraftAndSummaryTest.java`.
- Verification method — `WorkspaceDraftAndSummaryTest` on PostgreSQL 17.
- Test result — PASS (2026-12-23): stale `expectedVersionLock=0` after section update returns 409; both v1 and v2 preserved.
- Blockers — Frontend merge-UI deferred (backend-only phase).

## ERR-081 — Session expires while editing a draft.

- Status — IN PROGRESS
- Potential cause — Session expires while editing a draft arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Handle reauthentication and preserve permitted unsaved work without exposing it to the next user.
- Implemented prevention — Not yet audited.
- Implemented error handling — Current-session 401 ends the session and clears the private query state.
- Implemented recovery — Signs the user out and displays a reauthentication message outside the workspace.
- Source files — app/src/lib/api.ts, app/src/lib/session.ts, app/src/app/_layout.tsx.
- Verification method — Browser active-session rejection and subsequent sign-in; separately reproduce with unsaved draft content.
- Test result — PARTIAL: generic reauthentication passes; draft-specific recovery not yet verified.
- Blockers — Preserving permitted unsaved draft work while maintaining identity and tenant isolation requires separate implementation and verification.

## ERR-082 — Application refreshed during processing.

- Status — NOT STARTED
- Potential cause — Application refreshed during processing arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Restore the operation state from the backend.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Application refreshed during processing.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-083 — Backend temporarily unavailable.

- Status — NOT STARTED
- Potential cause — Backend temporarily unavailable arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Display an explicit service error and retry option.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Backend temporarily unavailable.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-084 — User submits invalid form fields.

- Status — IN PROGRESS
- Potential cause — User submits invalid form fields, malformed JSON, invalid UUID path parameters, or invalid multipart payloads; previously `GlobalExceptionHandler` echoed raw parser exception text that could expose internal class names.
- Required prevention, handling and recovery — Display field-specific errors and enforce validation again on the backend.
- Implemented prevention — `GlobalExceptionHandler` now returns sanitized `400 validation_error` messages for `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MultipartException`, and `IllegalArgumentException` without leaking internal package/class names.
- Implemented error handling — Existing `MethodArgumentNotValidException` returns field-specific messages.
- Implemented recovery — User corrects the indicated field and resubmits.
- Source files — `backend/src/main/java/com/advocate/office/common/GlobalExceptionHandler.java`, `backend/src/test/java/com/advocate/office/AuthAndRoleMatrixTest.java`.
- Verification method — `AuthAndRoleMatrixTest.malformedJsonAndInvalidUuidDoNotLeakInternalClassNames` plus full frontend form-validation audit (pending).
- Test result — PARTIAL (2026-12-29): backend malformed JSON and invalid UUID checks PASS against isolated PostgreSQL 17. Task and hearing date/selection validation regression and actual dated browser creation passed. Invalid dates are rejected in the interface with correction guidance, and direct malformed date or selection requests return sanitized field-specific messages.
- Blockers — Complete validation audit of other frontend forms and multipart error test pending.

## ERR-085 — Document export differs from the edited draft.

- Status — NOT STARTED
- Potential cause — Document export differs from the edited draft arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Generate from the selected saved version. Test content and formatting.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Document export differs from the edited draft.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-086 — PDF fonts or characters fail to render.

- Status — NOT STARTED
- Potential cause — PDF fonts or characters fail to render arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Use supported embedded fonts and test intended languages.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “PDF fonts or characters fail to render.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-087 — Mobile download behaves differently from web.

- Status — NOT STARTED
- Potential cause — Mobile download behaves differently from web arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Implement appropriate platform-specific file handling.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Mobile download behaves differently from web.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-088 — Browser back navigation reveals private content.

- Status — NOT STARTED
- Potential cause — Browser back navigation reveals private content arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Clear session-private state and configure appropriate caching behavior. 
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Browser back navigation reveals private content.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-089 — Cloud Run request deadline exceeded.

- Status — NOT STARTED
- Potential cause — Cloud Run request deadline exceeded arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Use bounded synchronous operations or durable jobs.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Cloud Run request deadline exceeded.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-090 — Cloud instance restarts.

- Status — NOT STARTED
- Potential cause — Cloud instance restarts arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Keep authoritative state outside process memory.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Cloud instance restarts.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-091 — Container runs out of memory.

- Status — NOT STARTED
- Potential cause — Container runs out of memory arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Bound document processing and concurrency. Profile representative workloads.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Container runs out of memory.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-092 — Storage access denied.

- Status — NOT STARTED
- Potential cause — Storage access denied arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Verify service identity and least-privilege permissions.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Storage access denied.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-093 — Production database migration fails.

- Status — NOT STARTED
- Potential cause — Production database migration fails arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Stop the rollout. Inspect actual database state and follow the tested recovery plan.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Production database migration fails.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-094 — New release breaks an existing workflow.

- Status — NOT STARTED
- Potential cause — New release breaks an existing workflow arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Roll back application revision where compatible. Use a separately planned database migration recovery strategy.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “New release breaks an existing workflow.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-095 — Traffic increases unexpectedly.

- Status — NOT STARTED
- Potential cause — Traffic increases unexpectedly arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Measure capacity and adjust concurrency, scaling and database limits together.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Traffic increases unexpectedly.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-096 — AI spending increases unexpectedly.

- Status — IN PROGRESS
- Potential cause — Paid credentials configured inadvertently or repeated attempts exhaust allowance.
- Prevention and handling — ₹0 policy, explicit free-account confirmation and office reservations for every attempt.
- Recovery — Disable the route, review account billing and attempt metadata, obtain owner approval for any paid service.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — AiGenerationTest.unconfirmedExternalAccountCannotBeUsed, AiUsageTest. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-097 — Backup exists but restoration fails.

- Status — NOT STARTED
- Potential cause — Backup exists but restoration fails arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Perform isolated restore drills and verify recovered data.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Backup exists but restoration fails.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-098 — Sensitive data appears in logs.

- Status — NOT STARTED
- Potential cause — Sensitive data appears in logs arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Stop unnecessary logging, restrict access and investigate the exposure.
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Sensitive data appears in logs.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-099 — External AI service becomes unavailable.

- Status — IN PROGRESS
- Potential cause — Provider unavailable at call time.
- Prevention and handling — AI is optional at startup. Return safe provider errors and bound transient retries.
- Recovery — Use ordinary case functions during outage and retry AI after recovery.
- Sources — backend domain/ai and V2__ai_usage.sql.
- Verification — Existing case regression suite, AiGenerationTest. Controlled tests exercise the stated behavior. See VERIFICATION_LOG.md for the scope and additional live checks.
- Outstanding — Complete provider/account and production-workflow checks.

## ERR-100 — Research connector becomes unavailable.

- Status — NOT STARTED
- Potential cause — Research connector becomes unavailable arising from invalid input, configuration, dependency behavior, concurrency or an unavailable external system. Diagnose the scenario before implementation.
- Required prevention, handling and recovery — Preserve previously saved references with their retrieval dates and offer manual import. This list is a minimum failure catalogue. Add additional cases identified during implementation. ============================================================
- Implemented prevention — Not yet audited.
- Implemented error handling — Not yet audited.
- Implemented recovery — Not yet audited.
- Source files — Pending mapping.
- Verification method — Controlled isolated reproduction of “Research connector becomes unavailable.”, assert the required behavior above, retained state and recovery. Scenario-specific fixtures and commands remain to be implemented.
- Test result — NOT RUN.
- Blockers — Implementation and scenario-specific verification pending.

## ERR-101 — Anonymous issuance of document download links

- Status — VERIFIED
- Potential cause — Earlier patch permits /documents/*/download and resolves documents by global ID.
- Prevention — Require authentication and office-scoped resolution before issuing links.
- Error handling — 401 for anonymous requests, 404 for foreign-office IDs.
- Recovery — Sign in using an authorized account and request a fresh link.
- Sources — SecurityConfig.java, DocumentController.java, DocumentService.java.
- Verification — Regression tests for anonymous, foreign-office and authorized issuance.
- Test result — PASS in DocumentAuthorizationTest using isolated PostgreSQL, see VERIFICATION_LOG.md. Anonymous issuance returns 401 and foreign-office issuance returns 404.
- Blockers — None for issuance authorization. Browser/mobile behavior and broader role policy remain separate unverified obligations.

## ERR-102 — Local startup silently reads shared cloud credentials

- Status — VERIFIED
- Potential cause — LocalDatabase hardcodes deployed Neon endpoint and invokes gcloud.
- Prevention — Explicit loopback-only local database configuration, fail closed before connecting.
- Error handling — Actionable missing/unsafe configuration error without secret values.
- Recovery — Configure an isolated local database with fictional fixtures.
- Sources — LocalDatabase.java and local setup documentation.
- Verification — Unit tests for missing, remote and valid local configuration, isolated startup test.
- Test result — LocalDatabaseTest passes its configuration checks. On 2026-12-24, the local profile migrated an empty advocate_local schema to V12, provisioned two fictional offices and repeated startup without inserting additional records. Actual browser login and office switching succeeded. See VERIFICATION_LOG.md.
- Blockers — None for the local bootstrap workflow. Other deployment profiles have separate verification requirements.

## ERR-103 — Missing-renderer tests assume LibreOffice is absent

- Status — VERIFIED
- Potential cause — Existing Phase11FeatureTest and V12IntegrationTest assert HTTP 503 for Indic PDF export but the installed LibreOffice renderer makes the application return HTTP 200.
- Prevention — `Phase11FeatureTest` and `V12IntegrationTest` explicitly configure the unavailable-renderer condition using a test-only property. Production renderer detection remains active.
- Recovery — Run ordinary backend or deployment packaging tests on hosts with or without an installed renderer.
- Sources — LibreOfficePdfRenderer.java, Phase11FeatureTest.java, V12IntegrationTest.java.
- Verification — Earlier default suite reproduced two assertion failures. Final `deploy/gcp.sh --check` passed on the LibreOffice-equipped Mac without a renderer shell override, including 114 backend tests (110 passed, four skipped) and production static web export.
- Outstanding — Actual Indic shaping in the installed-renderer environment remains a separate verification requirement.

## ERR-104 — Invitation transport is configured through the wrong property name

- Status — IMPLEMENTED
- Cause — Documented SMTP_* configuration was not bound to the app.email.smtp.* condition. Public signup requests also require platform approval before invitation issuance.
- Prevention and recovery — Explicit transport selection accepts documented env variables, requires TLS for remote/authenticated mail, reports failure honestly and permits platform-admin resend of the approved signup's initial invitation. Existing account passwords remain intact.
- Sources — EmailDeliveryConfiguration, SmtpEmailDeliveryService, OfficeSignupService, OfficeInvitationService and invitations.tsx.
- Test result — Local capture transport and isolated platform resend/accept tests passed. Real SMTP account configuration and mailbox receipt remain pending.

## ERR-105 — Auth screens overview link points to the authenticated dashboard

- Status — IMPLEMENTED
- Cause — AuthShell linked to /?landing=1, which opened the app's protected dashboard, and the landing bundle was omitted from deployment.
- Prevention and recovery — Build the existing landing app under /overview/index.html during web startup and deployment; expose the overview and new auth routes through the application route allowlist.
- Sources — AuthShell, landing/vite.config.ts, deploy/gcp.sh and WebRoutes.
- Test result — HTTP 200 from local Expo for the generated overview HTML, JS and hero image. Frontend typecheck and lint passed. Browser click and Cloud Run deployment verification pending.

## ERR-106 — Restarting the local backend rejects previously valid sessions

- Status — VERIFIED
- Cause — Default random signing key changed with process startup.
- Prevention — Local launcher creates a high-entropy Git-ignored key once with mode 600 and passes it to the local profile. Explicit local key override is supported.
- Recovery — Sign in once after changing keys. Keep using the same local key for later restarts.
- Sources — tools/local-setup.sh, application-local.yml and LOCAL_SETUP.md.
- Verification — Obtain a real browser-issued token, restart on port 8080 with the launcher, then call /api/v1/auth/me using that same token. Confirm an invalid bearer still receives 401.
- Test result — PASS: valid existing JWT returned 200 after restart; invalid JWT returned 401; signing file mode 600.

## ERR-107 — Optional case year incorrectly prevents case registration

- Status — VERIFIED
- Cause — The form defaulted to an empty string, and numeric coercion turned it into zero before applying year validation.
- Prevention and recovery — Treat blank year as absent and retain numeric range validation for provided values. Display the error on the affected field.
- Sources — app/src/lib/schemas.ts and app/src/components/case-form.tsx.
- Verification — Register a fictional linked matter in Chromium leaving case year blank and selecting office reference values; retrieve the resulting record and linked first hearing.
- Test result — PASS: original failure reproduced in browser; corrected form created the matter and first hearing with no year supplied.

## ERR-108 — Invalid or day-first hearing and task dates produce malformed request errors

- Status — VERIFIED
- Cause — Task date strings were submitted verbatim, while the scheduling and rescheduling regex accepted impossible ISO dates. Jackson returned a generic malformed request response for invalid LocalDate data.
- Prevention — Normalize valid day-first or ISO dates and reject impossible dates before submission. Optional blank dates remain absent. Backend retains its ISO API contract and returns sanitized messages containing the affected known date or selection field.
- Recovery — Correct the date using DD/MM/YYYY or YYYY-MM-DD and submit again. No malformed request inserts a record.
- Sources — app/src/lib/date.ts, schemas.ts, tasks.tsx, case/[id].tsx, hearing/[id].tsx, backend GlobalExceptionHandler.java and AuthAndRoleMatrixTest.java.
- Verification method — Test leap years, valid ISO/day-first input and impossible dates; exercise direct invalid and valid API requests; in the browser attempt 31/02/2027, then schedule a hearing and create a linked task using 28/02/2027.
- Test result — PASS: ten normalization cases, eleven AuthAndRoleMatrixTest tests, and real browser rejection and successful creation/retrieval of both dated records. Local direct API rejects invalid dates with field-specific errors.

## ERR-109 — AI drafts remain queued when the worker and provider are disabled

- Status — VERIFIED
- Cause — The local launcher unconditionally disabled the worker and provider although the API accepted generation requests. One saved job was QUEUED with no attempts.
- Prevention — Explicit local model and cloud-disabled confirmation enable the worker only after verifying installed model availability. New job admission rejects unavailable worker/provider configuration and unapproved external case processing. Valid idempotent retries still retrieve the existing job.
- Recovery — Configure and start the approved local model and worker; the durable worker claims outstanding work. Successful jobs persist their result and actual provider/model.
- Sources — tools/local-setup.sh, AiRoute.java, AiGeneration.java, AiJobService.java, AiJobWorker.java, ChatCompletionsProvider.java, AiGenerationTest.java.
- Verification and result — PASS: existing draft moved QUEUED → RUNNING → SUCCEEDED on its first attempt. Actual fictional sample draft and summary also succeeded. Disabled-worker and unsafe-provider unit regressions passed. Test profile supports manual worker execution explicitly.

## ERR-110 — Fictional platform administrator is inactive during local registration testing

- Status — VERIFIED
- Cause — A prior explicit role/deactivation change to the local fixture prevents authentication and office signup review, as intended.
- Prevention — Default local bootstrap respects account changes. Only explicit owner-authorized restoration of the verified deterministic fictional platform identity can activate that account.
- Recovery — Start the isolated local launcher with LOCAL_RESTORE_PLATFORM_ADMIN=1 once. The existing password is retained and membership tokens are invalidated on role/active change.
- Sources — tools/local-setup.sh, LocalDevelopmentBootstrap.java, LocalDevelopmentBootstrapTest.java.
- Verification and result — PASS: isolated test verifies unflagged bootstrap preserves deactivation, flagged restoration synchronizes active ADMIN role and preserves password, repeat restoration is idempotent; actual local restored login and review access return 200, ordinary office admin review returns 403.

## ERR-111 — Public integration placeholders, missing tablet navigation and delayed content visibility

- Status — IN PROGRESS
- Cause — Unconfigured policy/help destinations displayed development environment instructions; header breakpoints hide navigation between mobile and desktop; scroll reveal effects can delay visible content.
- Prevention — The earlier broader visual fix was superseded on the owner's explicit typography-only instruction. The original public content, controls and animation code were restored. A separate product-approved review is needed for the remaining public copy and responsive behavior.
- Recovery — Original public demo, login, carousel and information dialog actions remain available. Approved policy route overrides remain configurable.
- Sources — landing/src/App.tsx, components/SiteHeader.tsx, SiteFooter.tsx, HeroSection.tsx, core/fixtures.ts, web/InfoDialog.tsx, index.css, app/src/components/auth-shell.tsx.
- Verification and result — PARTIAL: after restoration, actual Chromium desktop carousel loads all five photos and permits scene selection, demo form focus and original privacy dialog dismissal succeed, local login and office selection work, mobile drawer opens and closes, tablet/mobile viewport widths show no horizontal overflow. Public copy and tablet navigation requirements remain open.

