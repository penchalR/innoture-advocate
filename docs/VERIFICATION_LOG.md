# Verification checkpoint

## Owner-directed typography-only correction (2026-12-30)

- Restored the original public background photography, five-scene hero reel, section order, content, forms, action handlers, animation code and styling. Restored the original authentication split composition, photo, wordmark and registration/invitation actions. Earlier overview-route repair, asset packaging, session notice and unrelated changes were preserved.
- Source comparison against HEAD verified exactly 17 landing presentation files changed only in typography class tokens; App, API/configuration, fixtures, main CSS, animation code and HTML are byte-identical. The original login photo and five hero photos loaded in Chromium. The hero heading measured 60 CSS px at 1440, 41 at 820 and 40 at 390. Privacy title measured 24 and original chambers caption 29 CSS px.
- Actual browser checks passed for pause and scene selection, Request Demo form and first field focus, original privacy dialog open/dismiss, public Login link, fictional credential login, office selection, and mobile menu open/close. At 820 and 390 there was no horizontal overflow. Desktop screenshots were visually reviewed.
- Landing TypeScript and Vite build, Expo lint and TypeScript, Expo static web export with seven original overview image assets, and Git diff whitespace checks passed. No deployment or production database access occurred.
- Original policy copy and tablet navigation behavior returned at owner direction. Their broader requirements remain open and the prior broad visual result below is historical.

## Superseded broader public overview and authentication presentation (2026-12-30)

- Replaced the oversized authentication marketing headline and decorative scene with an actual browser-captured case register from the seeded fictional Maple Legal office. Read-only database check verified all four cases, four clients and four tasks matched the fictional fixture patterns before capture. Removed the account email from the public screenshot crop. The same verified local asset appears on the product overview and desktop authentication screen; both remain usable without the image. Brand wordmark and auth typography are consistent, with measured 29 CSS px sign-in heading and 22 CSS px preview heading.
- Condensed the long public marketing sequence, removed redundant decorative sections and scroll-dependent content reveals, retained interactive fictional matter and workspace previews, and made the registration CTA use the actual `/register` route in the default onboarding configuration. Added concise, factual drafting/summarisation content and clarified that independent external research is planned. Configured custom walkthrough submission remains supported. Fixed tablet navigation visibility and avoided duplicated header actions.
- The public privacy, service and support dialogs display concise product information rather than development configuration notes. The public footer no longer repeats the fictional preview badge; sample disclosures are retained where sample data appears. Approved external policy/support routes remain configurable. Formal privacy/terms approval remains pending.
- Actual Chromium checked screenshots at 1440×900, 820×1000 and 390×844, reviewed the login and overview layouts, verified the image was loaded, privacy dialog opened and Escape closed it, tablet navigation opened and closed, mobile layout had no horizontal overflow, registration navigated directly to `/register`, and successful fictional login and office selection still worked. Further browser checks verified the drafting module tab, footer text and tablet action visibility. Fixed an initial image letterbox sizing defect found during visual review.
- Expo TypeScript and lint, landing TypeScript and Vite build, production Expo web export with `/api/v1` and included overview assets, and git diff checks passed. Production backend packaging had already passed the deployment check in this session. No hosted deployment or database migration was performed.

## Local Ollama AI worker, platform account and deployment compatibility (2026-12-30)

- The previous launcher explicitly exported disabled provider and disabled worker; the isolated local database held one DRAFT job in QUEUED with zero attempts. Enabled local-only Ollama with explicitly selected installed model, bounded token allowance, and a confirmed cloud-disabled loopback server. The daemon logged cloud disabled and listened on 127.0.0.1:11434. Provider admission rejects real external case processing without recorded approval and new submissions when the worker is unavailable. Test-only manual processing remains explicit.
- Installed Qwen3 4B and GPT-OSS 20B (Apache 2.0 model packages) ran structured fictional disputed-invoice draft and summary tests on Apple M5 Pro. Qwen took 7.1s draft and 6.7s summary and preserved amounts and names, but omitted the absence of a court order from draft content and asserted non-identical invoices in the summary despite insufficient evidence. GPT-OSS took 14.0s draft and 7.6s summary, correctly retaining exact disputed amounts, dates, unresolved invoice identity, absence of court order and reconciliation request. Both produced bounded JSON. GPT-OSS was chosen for this explicit local test session only; advocate review and broader quality/language evaluation remain outstanding.
- Actual existing local DRAFT job transitioned from QUEUED (0 attempts) to RUNNING and SUCCEEDED (1 attempt), with real persisted result and provider `ollama`, model `gpt-oss:20b`. No private job contents were inspected. Submitted new DRAFT and SUMMARY jobs against the fictional case SIM-COMM-014/2026 and previously extracted three-page sample. Both passed output validation and persisted real DRAFT-state records. Retrieved results retained INR 180,000, INR 150,000 and INR 30,000, the disputed deduction, January 2027 hearing/document deadlines (including normalized Unicode whitespace), and reference evidence. No external provider was called and no paid API budget used.
- The owner explicitly approved restoring the previously deactivated fictional platform administrator. The local bootstrap restoration option verifies deterministic IDs, office association and email; restores active ADMIN membership/platform flags without password changes and increments token versions when relevant. The isolated LocalDevelopmentBootstrapTest passed password preservation, default deactivation preservation and explicit idempotent restoration. The actual restored `platform-admin@vakeeldesk.test` login returned 200 and ADMIN; signup review returned 200 with three pending requests. The ordinary fictional tenant administrator received 403 on signup reviews. No existing signup request was approved during restoration.
- Deployment compatibility: verified the separate local/`gcp` datasource configurations and existing deployment secret bindings, and preserved all V1–V12 migration files. Complete disposable PostgreSQL regression suite ran 114 tests, 110 passed, four opt-in live-model tests skipped, zero failures/errors with the explicit missing-renderer test setting. Targeted restoration test passed after the final restoration change. TypeScript, Expo lint, local/deployment shell syntax and git diff checks passed. Live Ollama evaluation was executed separately against installed models. An actual Neon endpoint was not connected or modified; staging verification against an isolated hosted Neon database remains outstanding.
- Final deployment package check: the two Indic missing-renderer regression classes now configure their own unavailable-renderer condition. `deploy/gcp.sh --check` succeeded without a renderer-specific environment override, including 114 backend tests (110 passed, four opt-in skipped), packaged Spring Boot JAR, Expo lint/typecheck, Vite overview and static production web export with same-origin API configuration. A missing offline Maven build plugin was resolved from the public artifact repository before the successful check. No cloud services were contacted by the deployment script.
- Actual headless Chromium opened the public registration form, signed in to the restored fictional platform account and displayed three pending signup requests with approval controls. No request was approved during verification. After packaging, the local backend reported READY, the frontend returned HTTP 200 and the job state showed two DRAFT and one SUMMARY as SUCCEEDED using local GPT-OSS.

## Fictional PDF and dated task/hearing forms (2026-12-29)

- Reproduced 400 `Malformed request body` on the authenticated local API with a task due date of `31/01/2027` and hearing date of `2027-13-01`. Date input normalization accepts day-first and ISO formats, rejects invalid calendar dates and keeps optional empty dates absent. The backend now returns field-specific validation errors for known malformed date and selection fields without revealing parser internals.
- Ten date helper checks passed, including ISO input, DD-MM-YYYY, leap day, invalid leap day, invalid month/day, mismatched separator and blank. AuthAndRoleMatrixTest ran 11 tests with zero failures on an isolated PostgreSQL database, including direct API date errors, invalid selection ID, valid dated task and hearing creation, and existing permission checks. TypeScript and Expo lint passed.
- Actual Chromium against the local app: selected the fictional Cedar Legal office, opened an existing synthetic case, attempted 31/02/2027 and observed hearing validation without submitting. Corrected the date to 28/02/2027, selected a purpose, supplied 10:30 AM, and the case API returned the scheduled hearing for 2027-02-28. Created a linked task, confirmed invalid due date did not persist a record, corrected to 28/02/2027 and verified the saved task retained the ISO date and case link.
- Created `output/pdf/fictional-commercial-case-file.pdf`, a three-page fictional commercial payment dispute. Visually reviewed each rendered page using PDFium and verified 4667 characters independently with pdfplumber. Expected information includes case SIM-COMM-014/2026, INR 360,000 order price, INR 120,000 and INR 60,000 payments, INR 180,000 balance claimed, INR 30,000 disputed, INR 150,000 proposed reconciliation, document list due 13 January 2027, next simulated hearing on 20 January 2027, and no final factual finding.
- Created matching fictional case SIM-COMM-014/2026 in Cedar Legal and uploaded the sample with the actual authenticated API. The configured local scan policy reported SCANNER_UNAVAILABLE; no scanner setting was changed. Actual application PDFBox extraction returned EXTRACTED, three page segments and 4667 characters. No external provider was invoked. Drafting and summarisation output-quality verification is still pending provider configuration.

## Session recovery and matter entry (2026-12-29)

- Reproduced the reported invalid-token behavior and inspected the local signing configuration. The launcher had no stable signing key, and a rejected frontend request retained the bearer. The launcher now maintains a private mode 600 signing file; the base token TTL and backend identity/role checks continue to apply.
- Headless Chrome with a fresh private browser profile connected to the running Expo web frontend on localhost:8081 and the local Spring backend on 127.0.0.1:8080. Signed in as the fictional ordinary administrator and selected Cedar Legal. Created a fictional client, created a linked case with office reference IDs and a first hearing while leaving optional case year empty, and created a task linked to that case. Each created record appeared in the frontend. Actual authenticated /auth/me, /reference, /clients, /cases, /tasks and /diary requests returned 200. The earlier attempt reproduced the misleading year validation error before correction.
- Reproduction for ERR-018: after login, replace localStorage's `advocate.token` with an invalid string and reload /tasks. The browser redirected to sign-in, displayed the expiration notice and removed the stored token. For active-session recovery, DevTools request interception replaced just the outgoing task GET Authorization header with an invalid bearer, allowing the real backend to return 401 while the workspace was active. The app cleared the token and redirected. Both cases allowed subsequent login and office selection.
- Restart reproduction for ERR-106: obtain a valid token from the real fictional browser session, stop the local Java process, run `LOCAL_DB_TRUST=1 LOCAL_MAVEN_REPO=/private/tmp/advocate-maven-repository bash tools/local-setup.sh`, then call /api/v1/auth/me with the pre-restart token. Result: 200. A deliberately invalid token still returned 401. The temporary private token file was deleted after the check.
- Reference controls: from Reference Data, created identifiable fictional case type, stage and hearing purpose entries using the Add buttons. The saved options appeared in their own dropdowns and were directly selectable in the new case form and hearing proceedings screen. Switched from Cedar Legal to Maple Legal using the workspace switch control and confirmed the Cedar-only case type was absent in the Maple case form. Opened Calendar with authenticated diary data and observed no invalid-token error. The added records are synthetic local integration fixtures.
- Checks passed: `JwtServiceTest` (7 tests, zero failures), `npx tsc --noEmit`, `npm run lint`, `bash -n tools/local-setup.sh`, and `git diff --check`.
- Browser-based web verification covers the requested regression. Native device presentation, delayed cross-session response race tests and recovery of unsaved AI drafts remain open. The local backend and Expo server remain running. No deployment or cloud data access was performed.

## Invitation email and overview repair

- Local database inspection found the original demo identity still present with its BOOTSTRAP password placeholder. The established fictional two-office administrator remained active and login returned both memberships. Two signup requests were pending and there were no invitations at inspection. No existing requests or accounts were deleted or reset.
- Fixed the documented SMTP_* variable binding and explicit transport selection. The local-capture integration test verifies SMTP envelope, body, recipient and accept-invite URL. Production without SMTP or a public HTTPS origin reports NOT_CONFIGURED. No real mailbox was contacted.
- Platform approval now exposes the persisted initial invitation on subsequent list requests and a platform-only resend endpoint. Isolated V12IntegrationTest verifies unauthorized resend denial, token rotation and initial activation with the new token. Added honest frontend delivery status and direct navigation from an existing-email direct create error to invitations.
- Generated the actual Vite landing bundle under /overview/index.html. Local Expo HTTP returned 200 for the landing page, compiled JavaScript and hero image. A fresh Expo production export contains the overview HTML and hero image. Cloud Run route allowlist now includes new auth pages and the overview assets, and deployment packaging includes the overview. No cloud configuration or deployment was changed.
- Full isolated backend suite passed 105 tests, zero failed, four live-model tests skipped, using the controlled missing-Indic-renderer test configuration. Expo typecheck and lint passed. Live mailbox delivery and interactive browser navigation in this session remain unverified.
- The local-only fictional platform reviewer was provisioned, then a separate operation demoted it to ADVOCATE and deactivated its membership. Repeated bootstrap respects that change. An active platform operator is required for real signup approval; no existing request was approved by this work.
- The repaired backend restarted on localhost:8080 and reported READY. The original fictional admin credential still returns both memberships. The deactivated platform account correctly returns 401.

## Local development bootstrap (2026-12-24)

- Before changes, psql verified current_database=advocate_local, address 127.0.0.1, port 5432, and zero public tables. The dedicated database role advocate_local owns the database and has CREATE on public. Existing loopback trust authentication was confirmed. Neither cloud credentials nor cloud bootstrap were used.
- Explicit local profile applied all V1–V12 migrations successfully. Second invocation reported all 12 validated and schema up to date, with three total offices (including the original V1 placeholder), eight cases, eight clients, ten hearings, eight tasks, eight case notes and seven memberships. The two provisioned offices have three ordinary users each. The second invocation preserved counts and password hashes. No local rows were removed.
- In both running backends (existing port 8080 and temporary port 8082), API login returned two memberships for the fictional admin. Office selection retrieved four cases, clients and tasks and four active cases in each office. Cross-office case detail returned 404, and switch-office returned the requested membership.
- All four additional single-office advocate/assistant accounts signed in successfully on port 8080 and received the expected role and office without an office-selection prompt.
- Actual browser at localhost:8081/login signed in using the generated account password, selected Cedar Legal, displayed the dashboard and four A cases, then switched via More to Maple Legal and displayed exactly four B cases. The browser remained on the B case list. The two extra verification servers on 8082 and 8083 were stopped. The user's existing services on 8080 and 8081 were left running.
- LocalDevelopmentBootstrapTest passes on disposable PostgreSQL, including preserving an edited case title on rerun, rejecting a different password, and authenticating the two-office identity. TypeScript and Expo lint pass.
- First full suite execution discovered 106 tests, 100 passed, two failed, four opt-in live model tests skipped. Phase11FeatureTest and V12IntegrationTest hardcode the expected 503 when the Indic PDF renderer is unavailable. LibreOffice is present on this Mac, so the real renderer returned 200. Reran the suite with APP_PDF_LIBREOFFICE_BINARY=/nonexistent/soffice in the test process only: 102 passed, zero failures/errors, four skipped. This verifies the tests' intended missing-renderer condition. No existing test or renderer was changed.

## VakeelDesk V12 Final Autonomous Completion Pass (2026-12-24, Flyway V1–V12)

Implemented remaining approved architectural milestones across backend, frontend, migrations, CI, and staging configuration without editing `V1`–`V11`, auto-merging conflicting legacy accounts, committing secrets, or incurring paid costs.

- **Flyway `V12__global_identities_memberships_and_lifecycle.sql`**: global `user_identities` + `office_memberships` (`legacy_user_id` bridge preserving all existing FKs), `legacy_identity_conflicts` (zero auto-merging), `password_reset_tokens` (SHA-256 single-use + `token_version` global revocation), `office_signup_requests.provisioned_office_id`, `office_invitations` delivery/resend tracking, and `documents.{version_number, replaces_document_id, superseded_by_document_id, archived_at, archived_by, retention_policy_days}`.
- **Security bugs caught & fixed during implementation**:
  - `AdminBootstrapper` synced generated password hash into `user_identities`.
  - Blocked cross-office account-linking takeover via `POST /api/v1/auth/users` (`409 use_invitation` — forces verified invitation acceptance).
  - Fixed Hibernate L1 cache staleness in `DocumentService.{rescan, replace, archive}` and transaction flush order (`entityManager.flush()` in `replace`, preserving unit-test mock compatibility on `upload`).
  - Defense-in-depth `selectedDocIds` enforcement in `AiOutputValidator`.
- **ClamAV + Lifecycle + Multilingual PDF**: real TCP `zPING`/`zINSTREAM` `ClamAvMalwareScanner` (verified against in-process RFC socket mock), `rescan`/`replace`/`archive` endpoints, `OUTDATED_VERSION` & `ARCHIVED` live `sourceRefStatuses`, `LibreOfficePdfRenderer` (safe `ProcessBuilder`, temp dir isolation, semaphore, timeout, output cap; fails closed `503` when `soffice` absent), updated `deploy/Dockerfile` (`libreoffice-writer`, `fonts-noto-core`, `fonts-noto-ui-core`), `deploy/docker-compose.yml`, and `docs/STAGING_RUNBOOK.md`.
- **Email delivery & Onboarding**: `EmailDeliveryService` + `FallbackEmailDeliveryService` (`DEV_ONLY`/`NOT_CONFIGURED`) + zero-dependency RFC 5321 `SmtpEmailDeliveryService`; signup approval atomically provisions `offices` + initial `ADMIN` invitation (`resend` rotates token hash).
- **Frontend VakeelDesk & Native Export**: installed Expo SDK 58 `expo-file-system` + `expo-sharing`, created cross-platform `file-export.ts` (Bearer header, never JWT in URL), rebranded to `VakeelDesk` (`app.json`, `login.tsx`, `more.tsx`), added `/select-office`, `/register`, `/accept-invite`, `/admin/invitations`, office switcher in `More`, `user.id:officeId` query-cache scoping, and Document `Rescan`/`Replace`/`Archive`/`Delete` controls.
- **CI & Evaluation**: expanded `.github/workflows/ci.yml` (PG17 tests, package JAR, Expo web export, Trivy CVE scan + CycloneDX SBOM, Dockerfile build check) and added 13-scenario `AiEvaluationHarnessTest`.
- **Verification**:
  - **Backend Maven suite (`V1`–`V12`, PG `17.12`)**: **`28` suites, `102` tests run, `98` passed, `0` failures, `0` errors, `4` skipped** (`LiveOllamaTest`).
  - **Real `V11 → V12` upgrade test**: `identities=3, memberships=3, conflicts=2, distinct_hash_flagged=2, legacy_conflict_true=2, doc_version=1, scan=SCAN_PENDING, draft_status=APPROVED`.
  - **Frontend**: `npx tsc --noEmit` **`0` errors**; `EXPO_NO_TELEMETRY=1 npx eslint` **`0` errors, `0` warnings**.
  - **Live browser QA (`localhost:18081` + isolated PG17 `127.0.0.1:18080`)**: `VakeelDesk` branding, `/register`, multi-office login → `/select-office`, `Invitations & Onboarding` (`DEV_ONLY`), office switch (`ADMIN` → `ADVOCATE`, cache reset, strict RBAC), `0` console errors (`final_step_41.png`). Disposable QA cluster stopped & deleted; ports `18080`, `18081`, `55471` closed.
- **Release status**: **`IN DEVELOPMENT`** (`19 / 34 = 55.9% VERIFIED`; see `COMPLETION_LEDGER.md` & `BACKEND_RELEASE_READINESS.md` for consolidated external blockers).

## Master completion pass — V11, fail-closed login, invitations, quarantine, DOCX/PDF export & live QA (2026-12-24)

Executed independently authorized Phases 2, 3, 4, 6, 7, 10, 14, and 19 without modifying `V1`–`V10`, merging accounts, committing secrets, or incurring paid cloud/AI spend.

- **Flyway `V11__onboarding_invitations_and_doc_quarantine.sql`**: added `office_invitations` (SHA-256 `token_hash`, partial unique pending index) and `documents.{scan_status, scan_engine, scan_reason, scanned_at}` (existing rows honestly default to `SCAN_PENDING`).
- **`DEF-002` safe login mitigation**: `AuthService.login(email, password, officeId)` fails closed with `409 ambiguous_account` when multiple active offices share an email and `officeId` is omitted; explicit `officeId` authenticates both offices cleanly.
- **Phase 3 (`GAP-ONBOARD`)**: `OfficeInvitationService` + `OfficeInvitationController` (`ADMIN` create/list/revoke, rate-limited public single-use accept, `devToken` blocked in `gcp`/`prod`/`production`/`staging`, atomic race `1×201/1×409`, `410` expired/revoked, zero plaintext passwords).
- **Phase 4 (`DEF-019`)**: dev/test-only `TestMalwareScanner` (blocked in prod profiles), `INFECTED` hard-blocked on upload (`422`), download (`403`), extract (`403`), and AI context (`400`), plus optional `app.malware.require-clean` enforcement.
- **Phase 6 (`DEF-020`)**: pure-Java OOXML `DocxExportService` (A4 `11906x16838`, 1-inch margins, header/footer `NUMPAGES`, watermark banner, tables, signature block, Telugu/Hindi/Tamil UTF-8 preserved) and PDFBox `3.0.8` `PdfExportService` (multi-page `Page X of Y`, diagonal watermark, Indic fail-closed `400 DEF-020`). Caught and fixed `DEF-035` (long case reference overflow in PDF metadata box) via visual PNG inspection (`pdf-export-sample-page1.png`).
- **Phase 7 & 10 (Frontend `DEF-033`, `DEF-034`, web binary exports)**: added `api.getBlob` (Bearer header), `.docx`/`.pdf` buttons on drafts/summaries, `← Back to case` fallback on hard reload, split `draftInstructions`/`summaryInstructions`, `caseNumber` subtitle + `scanStatus` badge on Documents screen, `paddingBottom: 96` on `cases.tsx` pager.
- **Phase 19 (CI)**: added `.github/workflows/ci.yml` (PG 17 service container, Maven tests, frontend `tsc` + `eslint`, diff/secret hygiene; no auto-deploy).
- **Executable verification**:
  - Backend Maven suite (`V1`–`V11`, PG `17.12`): **`26` suites, `97` tests run, `93` passed, `0` failures, `0` errors, `4` skipped** (`LiveOllamaTest`, opt-in). Re-ran `Phase11FeatureTest` (`3/3`) after `DEF-035` metadata-box wrap fix.
  - Frontend: `npx tsc --noEmit` **`0` errors**; `EXPO_NO_TELEMETRY=1 npx eslint` **`0` errors, `0` warnings**.
  - Live browser QA (`http://localhost:18081` + isolated PG17 `127.0.0.1:18080`, `MockChatProvider`, `TestMalwareScanner`): Checks 1–5, 7, 8 **PASS** (`DEF-033` auto-refresh `Saved drafts (1)`, `DEF-034` fixes, `CLEAN` badge, `0` console errors); live downloads `drafts-c48f2b40.docx` (`4233 B`, HTTP `200`, `PK\x03\x04`) and `drafts-c48f2b40.pdf` (`2092 B`, HTTP `200`, `%PDF-`) verified (`final_step_34.png`).
  - Disposable QA PG17 cluster/storage stopped and deleted; ports `18080`, `18081`, `55471` confirmed closed.
- **Release status**: **`IN DEVELOPMENT`** (`15 / 24 = 62.5%` master ledger verified; `DEF-019` live ClamAV, `DEF-020` Indic PDF shaping, native mobile exports, `GROQ_API_KEY`, Cloud Run staging, and external legal/advocate/security reviews remain blocked).

## Independent adversarial AI workflow audit & live browser E2E (2026-12-24, Flyway V1–V10)

Independently reproduced `89/85/4` baseline, then wrote failing regression tests reproducing `DEF-024`, `DEF-025`, `DEF-027`, `DEF-028`, `DEF-030` (all `5/5` failed for expected reasons before repair) and executed real live browser E2E testing on Expo Web (`http://localhost:18081`) backed by isolated Spring Boot `3.5.16` + PG `17.12` + `MockChatProvider` (`http://127.0.0.1:18080`).

- **Fixed & verified (`DEF-024`–`DEF-032`)**: sanitized `AiJobPublicView` (no `leaseToken`/`leaseOwner`/`requestPayloadJson`), eager submit-time `caseId`+`documentIds`+`EXTRACTED` validation, active 30s lease heartbeat + mandatory `leaseToken` fencing, `</evidence_data>` delimiter escaping + control-line sanitization, stale `PARSER_UNAVAILABLE` cache bypass, `@Profile` guard on `AiEvaluationController`, blank `VERIFIED_QUOTE` rejection + negation-context warning (`VERIFIED_WITH_CONTEXT_WARNING`), `V10__ai_job_state_constraints.sql` DB CHECK constraints, frontend `AI Workspace` route title + pinned `Idempotency-Key` ref guard.
- **Live browser E2E (Steps 1–13 PASS, 0 console errors, 0 failed network calls post-seed)**: Login → Cases (`OS 77/2026`) → Upload `sample-evidence.txt` → Extract (`EXTRACTED`) → `AI Workspace` → Submit Draft → `SUCCEEDED` → Open Draft (`VERIFIED_QUOTE` + `ACTIVE`) → Edit (`v2`) → Approve (`APPROVED v2`, Approval history `v2`) → Export `.txt` (510 B) & `.md` → Submit Summary → `SUCCEEDED` → Open Summary → Full reload persisted both `APPROVED v2` and `DRAFT v1`. Screenshot verified via host facts (`final_step_61.png`).
- **Browser QA defect fixed**: `DEF-033` (stale `Saved drafts (0)` / `Saved summaries (0)` counts until edit/refresh) fixed via `useEffect` invalidation when newly `SUCCEEDED` jobs appear (static checks pass; post-fix live browser re-run pending). Minor polish noted: back button absent after hard refresh directly on `/case/.../ai`, instructions retained across mode switch, raw UUID subtitle on Documents screen.
- **Post-fix static & test status**: Frontend `tsc --noEmit` + `eslint` **0 errors, 0 warnings**. Backend `V1`–`V10` full suite running/verified (`94` discovered, `90` passed, `4` skipped `LiveOllamaTest`).
- **Release status**: **`IN DEVELOPMENT`** (`DEF-002`, `DEF-019`, `DEF-020`, native mobile export/sharing, live `GROQ_API_KEY`, Spring Boot `4.x` roadmap, Cloud Run staging, and external legal/advocate/security reviews remain open/blocked).

## End-to-end AI drafting & summarization workflow (2026-12-24, Flyway V1–V9)

Completed backend & frontend integration for Case → Document → Extract → AI Job → Context → Provider → Strict Output Validation → Draft/Summary Persistence → Retrieve → Edit → Exact-Version Concurrent Approval → Export (`.txt`/`.md`). Zero existing migrations (`V1`–`V8`) modified.

- **Migration `V9__ai_workflow_fencing_and_approvals.sql`**: added `ai_jobs.{lease_token, request_payload_json, result_type, execution_uncertain}`, unique `source_job_id` on `ai_drafts`/`ai_summaries`, and immutable `workspace_approval_history`.
- **Defects resolved**:
  - False AI job success (`AiJobWorker` previously ran `FIC-17` fixture and stored usage operation UUID): now builds real case+extracted-evidence context (`AiContextBuilder`), validates strict JSON/caseId/sections/citations (`AiOutputValidator`), and atomically persists draft/summary + completes job with real `resultType`/`resultRef` inside one `TransactionTemplate` (rolling back on cancel/supersede).
  - Unsupported `EXTRACTION` job type: explicitly rejected with `400 unsupported_operation`.
  - Infinite expired-lease retries: `AiJobService.claimNext` enforces `attempt_count < max_attempts`, transitions expired exhausted leases to `FAILED / lease_exhausted`, fences completions/failures with `lease_token`, supports `renewLease`, and pauses retries when `execution_uncertain=true` (`ai_execution_unknown`).
  - Approval version concurrency: `approveDraft`/`approveSummary` require `expectedVersionLock`, use atomic `WHERE version_lock = ? AND status <> 'APPROVED'` (`409` on stale/double approve), and record immutable `workspace_approval_history` rows.
  - Evidence validation: `SourceRefValidator` verifies actual stored `document_segments`, NFC/whitespace/punctuation-normalized excerpt matching, optional text offsets, and `extractionId` matching, tagging `verificationStatus` (`VERIFIED_QUOTE` / `SEGMENT_LOCATED` / `UNVERIFIED`).
  - Provider independence: `MockChatProvider` (disabled in `gcp`/`prod`/`production`/`staging`) covers valid drafts/summaries plus all failure modes (`INVALID_JSON`, `INCOMPLETE`, `MISSING_CASE_ID`, `FABRICATED_DOC_REF`, `TIMEOUT`, `RATE_LIMIT`, `AUTH_ERROR`, `TRANSIENT_ERROR`).
  - Frontend integration: added `app/src/app/case/[id]/ai.tsx`, linked from `case/[id].tsx` and `case/[id]/documents.tsx`, added extraction badges/actions, real job polling/cancel, section editing, exact-version approval with `409` handling, version/approval history, live `sourceRefStatuses`, and `.txt`/`.md` exports.
- **Verification**:
  - Backend Maven suite (`V1`–`V9`, Boot `3.5.16`, Flyway `11.7.2`, PDFBox `3.0.8`): **24 suites, 89 tests discovered, 85 passed, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest`, opt-in).
  - Frontend: `npx tsc --noEmit` **0 errors**; `npx eslint` on all touched files **0 errors, 0 warnings**.
  - Live `GROQ_API_KEY`: `UNSET` (live external provider verification remains **PENDING**).
  - Runtime mobile/browser UI walkthrough: **NOT RUN** (typecheck/lint verified only).
- **Release status**: **`IN DEVELOPMENT`**.

## Dependency security upgrade & PDFBox implementation (2026-12-24, Boot 3.5.16 / Flyway 11.7.2 / PDFBox 3.0.8)

Continued from verified V8 baseline (saved non-destructively to session scratch `baseline-v8.patch`). Zero frontend files modified; `V1`–`V8` untouched.

- **Security & compatibility upgrades (`pom.xml`)**: Spring Boot `3.3.4` → `3.5.16` (Spring WebMVC `6.2.19`, Spring Security `6.5.11`, Tomcat `10.1.55`, Jackson `2.21.4`, Hibernate `6.6.53.Final`, Flyway `11.7.2`, Logback `1.5.34`), PostgreSQL JDBC `42.7.4` → `42.7.15`, `springdoc` `2.6.0` → `2.8.17`, added `org.apache.pdfbox:pdfbox:3.0.8`. Note: Spring Boot `3.5.x` OSS ended June 30, 2026; plan Boot `4.x` separately.
- **Resolved defects**: `DEF-017` (Flyway `11.7.2` PG 17 warning eliminated), `DEF-018` (real PDFBox `3.0.8` embedded-text extraction with `MAX_PDF_PAGES=200`, encrypted/corrupt/empty/scanned/mixed handling; no OCR claimed), hardened `DEF-021` (`HmacSHA256` keyed pseudonymization + scheduled `purgeExpired()`), hardened `DEF-022` (`FOR UPDATE SKIP LOCKED` atomic cleanup claiming + `>= 5` stuck warning + platform-admin `GET /api/v1/admin/operations/storage-cleanups`), hardened `DEF-023` (non-breaking `sourceRefStatuses` on `DraftVersionView` & `SummaryVersionView`: `ACTIVE`/`DELETED`/`PURGED_OR_MISSING`), added fail-closed `MalwareScanner`/`UnconfiguredMalwareScanner` contract (`DEF-019`).
- **Verification**: Maven suite **23 suites, 88 tests discovered, 84 passed, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest`, opt-in); **6/6** isolated mutations killed (incl. `pdf-page-limit`); **realistic mixed read/write + auth-flood HTTP test** (`20` threads, `20` offices): `825` ops in `0.64 s` (`1,285.0 rps`), `0` errors, `580.9 MB` RSS, DB invariants verified (`cases=60, clients=60, docs=60, unapproved_docs=0, ai_jobs=60, locked_buckets=3`).
- **Release status**: **`IN DEVELOPMENT`**.

## Backend release-blocker resolution pass (2026-12-24, Flyway V1–V8)

Continued from verified `85/81/4` baseline (non-destructive patch snapshot saved to session scratch `baseline-pass2.patch`). Zero frontend files modified; `V1`–`V7` untouched.

- **Newly resolved defects**:
  - `DEF-023` (P2): explicit transactional purge in `DocumentService.purgeExpiredTrash` (`FOR UPDATE SKIP LOCKED`, deletes `document_segments` → `document_extractions` → `documents`, preserves immutable draft/summary versions, AI jobs, and audit history, appends `purge` audit record with `sha256` and zero content).
  - `DEF-022` (P1, hardened): added atomic `updateExtractionStatusIfActive` in `DocumentExtractionService.extract` and durable `storage_cleanup_queue` outbox (`V8`) using `DocumentStorage.deleteStrict()` processed after `STATUS_COMMITTED` with bounded exponential backoff (5–60 min).
  - `DEF-021` (P2): replaced in-memory `LoginRateLimiter` with PostgreSQL-backed atomic upsert (`login_rate_limits`, `V8`), SHA-256 hashed `(email|ip)` bucket keys (zero raw PII stored), verified across 2 simulated instances + restarted 3rd instance.
  - `DEF-016` (P1, hardened): added weak-substring (`secret`/`password`) and `< 10` distinct-character entropy checks in `JwtService` for `gcp`/`staging`/`prod`/`production`; verified live `gcp`-profile boot with 48B CSPRNG `JWT_SECRET`.
- **Full backend Maven suite (Flyway V1–V8, reconciled from raw Surefire XMLs)**: **23 suites, 88 tests discovered, 84 passed, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). Strengthened `AdversarialBackendAuditTest.nextHearingDateStaysConsistentWithClockAndIstTimezone` (`1/1` pass) after mutation testing caught a missing past `SCHEDULED` row case.
- **5/5 isolated negative/mutation checks KILLED**: `advocate-assignment-guard`, `doc-deleted-download`, `hearing-stale-next-date`, `rate-limiter-noop`, `ai-job-cancel-guard`.
- **Complete `gcp`-profile app recovery drill (PG 17.12 + real file bytes)**: `db_backup=0.05 s`, `file_backup=<0.01 s`, `data_restore=0.57 s`, `app_boot=2.86 s`, `total_recovery_to_ready=3.43 s`; `/health/live`, `/ready`, SHA-256 download match, tenant `404`, `ASSISTANT` `403`, trash `404`, restored `QUEUED` AI job all passed.
- **Exploratory 100-office HTTP load test (local loopback, 101 offices / 982 cases / 1,961 hearings, Hikari pool=4)**: `conc=1`: 224.8 rps (p95 9.37 ms); `conc=10`: 1,621.3 rps (p95 12.41 ms); `conc=25`: 1,859.8 rps (p95 29.32 ms); `conc=50`: 1,991.2 rps (p95 53.66 ms); **0% errors, zero cross-office leakage**. (Not an approved production SLO.)
- **Remaining exact blockers**: `DEF-017` (Flyway `>= 10.15` / Spring Boot `3.4.x` offline upgrade), `DEF-018` (`org.apache.pdfbox:pdfbox:3.0.3` offline), `DEF-019` (malware scanner infra), `DEF-020` (HarfBuzz-capable renderer + SIL OFL Noto Telugu/Devanagari fonts), `DEF-002` (owner identity decision), `GAP-ONBOARD` (manual vs auto provisioning decision), `GROQ_API_KEY` unset, live CVE scan offline, Cloud Run staging & external reviews.
- **Release status**: **`IN DEVELOPMENT`**.

## Backend audit verification pass 2 (2026-12-24)

Resumed adversarial backend verification at commit `8ea16d0999a1517259f6e015c5826c3543940390` (branch `codex/specification-compliance`).

- **Newly verified repairs**: `DEF-011` (deterministic `id` tie-breakers on `CaseRepository.search` and `ClientRepository.search`), `DEF-014` (batched hearings/proceedings/reference names in `CaseController.rows` — O(1) prepared statements across `size=2` vs `size=12`), `DEF-015` (excluded `UserDetailsServiceAutoConfiguration`; generated default password warning gone), `DEF-016` (`JwtService` rejects `< 32`-byte secrets everywhere and placeholder secrets in `gcp`/`staging`/`prod`/`production`).
- **New defect reproduced & fixed**: `DEF-022` (P1) — concurrent `DELETE /documents/{id}` and `POST /documents/{id}/approve` lost update via unlocked JPA `save()` silently resurrected soft-deleted documents (`trashed=0` vs expected `1`). Replaced with atomic conditional JPQL `@Modifying` updates (`approveIfActive`, `softDeleteIfActive`, `restoreIfEligible`, `deleteIfExpired`) and `TransactionSynchronization.afterCommit` storage deletion.
- **New open findings recorded**: `DEF-023` (P2 — `V4` FK on `document_extractions` lacks `ON DELETE CASCADE`, blocking purge of extracted documents; `afterCommit` prevents byte loss), `GAP-ONBOARD` (P2 — `OfficeSignupService.review("APPROVE")` marks status only; no automated office/admin provisioning), `DEF-002` characterized via executable test (PostgreSQL unsigned UUID sort picks one office and returns `401` for the other — identity model untouched pending owner approval).
- **Full backend Maven suite (reconciled from raw Surefire XMLs)**: **22 suites, 85 tests discovered, 81 passed, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). Duration: `17.13 s`.
- **Full DB + actual file bytes backup/restore drill (PostgreSQL 17.12)**: 3 real synthetic files (`doc1.txt`, Telugu/Hindi `doc2.txt`, `doc3.pdf`) + `pg_dump -Fc` + `tar.gz` restored into fresh cluster & dir (`db_backup=80 ms`, `file_backup=29 ms`, `db_restore=91 ms`, `file_restore=23 ms`, `total_restore=114 ms`), SHA-256 and byte sizes matched; inconsistency check flagged `missing=1` and `orphan=1`.
- **Isolated negative/mutation check**: removing `ADVOCATE` assignment guard in `CaseService.getAccessible` in an isolated `/tmp` copy caused `AdversarialBackendAuditTest` to fail (`expected:<403> but was:<200>`, `MUTATION_KILLED=true`).
- **Release status**: **`IN DEVELOPMENT`**.

## Adversarial backend audit checkpoint (2026-12-23)

Full adversarial backend audit executed against PostgreSQL 17.12, Flyway `V1`–`V7` (commit `8ea16d0999a1517259f6e015c5826c3543940390`, branch `codex/specification-compliance`). See `docs/verification/` (14 reports) for complete defect register, matrices, plans, and release gates.

- **Defects reproduced & fixed**: `DEF-001` (P0 unassigned-case `ADVOCATE` access across cases/hearings/notes/clients/tasks), `DEF-003` (admin self-demotion), `DEF-004` (stale `nextHearingDate` after midnight + IST `BusinessClock`), `DEF-005` (`ClientService` bounds + `TaskService` overdue+caseId filter), `DEF-006` (`HmacSHA256`), `DEF-007` (`pg_advisory_xact_lock` for concurrent case creation), `DEF-008` (active `ADMIN`/`ADVOCATE` assignee), `DEF-009` (configurable CORS allowlist), `DEF-010` (`docType <= 80`), `DEF-012` (`ON CONFLICT DO NOTHING` for concurrent idempotent AI jobs), `DEF-013` (atomic `WHERE status='PENDING'` for concurrent signup reviews).
- **Test result**: **73 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in).
- **PostgreSQL 17.12 backup/restore drill**: `pg_dump -Fc` → fresh `initdb` → `pg_restore` in `1,408 ms`; exact row counts (`offices=101, cases=5000, hearings=10000, docs=1, templates=2`) and SHA-256 verified.
- **`EXPLAIN ANALYZE` (5,000 cases / 10,000 hearings)**: all 4 hot queries used indexes (`0.004–0.039 ms`).
- **Release status**: **`IN DEVELOPMENT`** (`DEF-002`, `DEF-011`, `DEF-014`–`021`, live AI, staging deployment, 100-office HTTP load test, PIT mutation testing, and external legal/security/advocate reviews remain open).

## Flyway V7: login rate limit, case optimistic locking & AiJobWorker (2026-12-23)

Completed final backend-only hardening slice (`REQ-12`, `REQ-22`, `ERR-014`, `ERR-019`, `ERR-077`, `ERR-099`).

- Added `LoginRateLimiter` wired into `AuthController.login` (10 failed attempts / 15 min per email+IP -> `429 rate_limited`, `retryable: true`; cleared on success; never logs passwords; single-instance safeguard — pair with edge rate limiting on multi-instance Cloud Run).
- Added additive Flyway migration `V7__case_version_lock.sql` (`cases.version_lock`, V1–V6 untouched), exposed `versionLock` on `CaseRow`, and enforced optional `expectedVersionLock` on `PUT /api/v1/cases/{id}` (`409` on stale update).
- Added disabled-by-default `AiJobWorker` (`@ConditionalOnProperty("app.ai.worker.enabled=true")`) wiring `AiJobService` to `AiGeneration.evaluate` (preserving fictional-only boundary `AI-08`), re-checking persisted `active` + `role` before execution (`ERR-019`), distinguishing retryable `503`/`504` from permanent errors, and honoring cancellation via conditional `complete()`.
- Backend Maven suite against disposable PostgreSQL 17.12: **68 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). Flyway validated and applied all **7 migrations** (`V1`–`V7`) cleanly from empty schema.
  - `AuthAndRoleMatrixTest`: 10/10 passed (includes brute-force `429` + case `409` optimistic lock).
  - `AiJobWorkerTest`: 3/3 passed.
- `git diff --check`: PASS.
- Release status remains **IN DEVELOPMENT**.

## Flyway V6 & Stage 8 ops/security foundations (2026-12-23)

Implemented backend-only platform-operator separation, health probes, SSRF validator, and disabled-by-default trash purge job (`REQ-04-010`, `REQ-04-013`, `REQ-17`, `REQ-22`, `ERR-054`, `ERR-099`).

- Added additive Flyway migration `V6__platform_admin_flag.sql` (`users.is_platform_admin BOOLEAN NOT NULL DEFAULT FALSE`, V1–V5 untouched).
- Updated `OfficeSignupService` so pre-tenant `/admin/signup-requests` list/review now require persisted `is_platform_admin = true` AND `active = true`; regular office `ADMIN` receives `403`.
- Added `HealthController` (`/api/v1/health/live` and `/api/v1/health/ready`), decoupled from AI/external outages and leaking zero DB details.
- Added `SafeOutboundUrlValidator` (HTTPS-only, allowlist, port 443, no userinfo, blocks loopback/RFC1918/link-local/metadata/CGNAT/ULA IPv4+IPv6).
- Added `TrashPurgeJob` (`@ConditionalOnProperty("app.trash.purge-enabled=true")`, **disabled by default**, logs counts only).
- Backend Maven suite against disposable PostgreSQL 17.12: **64 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). Flyway validated and applied all 6 migrations from empty schema.
  - `OfficeSignupRequestTest`: 1/1 passed (includes `/health/live`, `/health/ready`, tenant `ADMIN` `403`, platform operator `200`).
  - `SafeOutboundUrlValidatorTest`: 2/2 passed.
- `git diff --check`: PASS.
- Remaining operational/release gates before real-client use: live cloud deployment config, backup/restore drill, load testing for 100 offices, monitoring/alerting setup, Apache PDFBox + embedded Telugu/Hindi fonts, practicing advocate template review, and independent engineering/security/legal reviews.

## Flyway V5: versioned drafts, summaries, starter templates & citation checks (2026-12-23)

Implemented backend-only Stage 5/6 workspace persistence and validation slice (`REQ-04-006`, `REQ-04-007`, `REQ-04-009`, `REQ-04-012`, `ERR-014`, `ERR-063`, `ERR-066`, `ERR-080`).

- Added additive Flyway migration `V5__drafts_summaries_and_templates.sql` (V1–V4 untouched) with composite tenant FKs, immutable version tables (`ai_draft_versions`, `ai_summary_versions`), and seeded AP District Court starter templates explicitly labeled `UNAPPROVED_STARTER` for `AFFIDAVIT` and `LEGAL_NOTICE`.
- Added `SourceRefValidator` rejecting unknown, foreign-office, cross-case, soft-deleted, and out-of-range paragraph/page citations (`400`), plus deterministic `findUnmatchedAmountsOrYears` discrepancy helper.
- Added `DraftAndSummaryService` & `DraftAndSummaryController` (`/templates`, `/drafts`, `/drafts/{id}/versions`, `/drafts/{id}/sections/{key}`, `/drafts/{id}/approve`, `/summaries`, `/summaries/{id}/approve`) enforcing optimistic locking (`409`), post-approval edit reset to `DRAFT`, `ASSISTANT` approval denial (`403`), `ADVOCATE` assigned-case scope (`403`), and foreign-office `404`.
- Backend Maven suite against disposable PostgreSQL 17.12: **62 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). Flyway validated and applied all 5 migrations from empty schema.
  - `WorkspaceDraftAndSummaryTest`: 2/2 passed.
- `git diff --check`: PASS.
- Pending external items: practicing advocate review of starter templates, Telugu/Hindi/English embedded-font DOCX/PDF export (requires font assets + Apache PDFBox), wiring AI worker runner to `AiGeneration`, and Stage 8 operational hardening (`PLATFORM_ADMIN`, scheduled `purgeExpiredTrash`, health probes).

## Flyway V4: safe extraction & durable AI job state machine (2026-12-23)

Implemented backend-only Stage 4 foundation with zero new uncached dependencies (Apache PDFBox is not in the offline Maven repository and is honestly flagged as `PARSER_UNAVAILABLE` rather than faked).

- Added additive Flyway migration `V4__document_extraction_and_ai_jobs.sql` (V1–V3 untouched): composite tenant-safe `(office_id, id)` FKs on `cases`/`documents`, `document_extractions`, `document_segments`, and `ai_jobs`.
- Added `DocumentExtractor` + `SafeDocumentExtractor` (English/Telugu/Hindi UTF-8 plain text paragraphs, zip-bomb & XXE-safe DOCX paragraph extraction, `OCR_REQUIRED` for images, `/Encrypt` detection for password-protected PDFs, honest `PARSER_UNAVAILABLE` for unencrypted PDFs) and `POST /documents/{id}/extract` + `GET /documents/{id}/extraction` cached by SHA-256.
- Added `AiJobService` + `AiJobController` (`/api/v1/ai/jobs`, cancel, list, get) with `QUEUED -> RUNNING -> SUCCEEDED / RETRY_WAIT / FAILED / CANCELLED`, `Idempotency-Key` partial unique index, `FOR UPDATE SKIP LOCKED` atomic claiming, expired-lease recovery, and stale/cancelled late-write rejection.
- Backend Maven suite against disposable PostgreSQL 17.12: **60 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). Flyway validated and applied all 4 migrations from empty schema.
  - `SafeDocumentExtractorTest`: 4/4 passed.
  - `DocumentExtractionAndAiJobTest`: 2/2 passed.
- `git diff --check`: PASS.
- Outstanding before full Stage 5/6 AI workflows: approve/add Apache PDFBox for PDF text & scanned-PDF detection, configure malware scanning, wire worker runner to `AiGeneration`, and add dedicated `PLATFORM_ADMIN` role + scheduled `purgeExpiredTrash`.

## Flyway V3: onboarding, document lifecycle & N+1 cleanup (2026-12-23)

Implemented backend-only SaaS slice covering `REQ-04-005` (provenance metadata), `REQ-04-008` (OCR_REQUIRED flag), `REQ-04-010` (public signup request -> admin review), `REQ-04-012` (approve/export/delete/restore/trash role gates), `REQ-04-013` (1-month soft-delete retention + purge service), and `REQ-09-026` (`CaseController` & `DashboardService` batch loading).

- Added additive Flyway migration `V3__saas_onboarding_and_document_lifecycle.sql` (V1/V2 untouched); validated and applied cleanly from empty schema on PostgreSQL 17.12.
- Added `OfficeSignupRequest` + `POST /api/v1/public/signup-requests` (202, PENDING only, partial unique index preventing duplicate PENDING emails) + `ADMIN`-only list/review endpoints. Pre-launch security note: replace `ADMIN` role on pre-tenant signup review endpoints with a dedicated `PLATFORM_ADMIN` role before multi-office public onboarding.
- Added `sha256`, `extractionStatus` (`OCR_REQUIRED` for images), validated `https://` `sourceUrl`/`retrievedAt` provenance, `approve`, `export-link`, `softDelete` (`purgeAfter = now + 1 month`), `trash`, `restore`, and `purgeExpiredTrash`. Existing signed `/file` links stop serving soft-deleted documents.
- Batched client/advocate lookups in `CaseController.list` and case lookups in `DashboardService.dashboard`.
- Backend Maven suite against disposable PostgreSQL 17.12: **54 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). `OfficeSignupRequestTest`: 1/1 passed; `DocumentAuthorizationTest`: 4/4 passed; `DocumentUploadSafetyTest`: 3/3 passed.
- `git diff --check`: PASS.
- Remaining operational note: scheduled execution of `purgeExpiredTrash` and dedicated `PLATFORM_ADMIN` role remain pending before production launch.

## Backend SaaS hardening checkpoint (2026-12-23)

Focused backend-only hardening for `REQ-04-012`, `REQ-09-022`, `REQ-09-026`, `REQ-20-*`, `ERR-025`, `ERR-026`, `ERR-031`, and `ERR-034`.

- Enforced `REQ-04-012` on document endpoints (`list`, `upload`, `download`, `download-link`): `ADVOCATE` receives `403` on unassigned cases; `ASSISTANT` retains view/upload within own office; foreign-office IDs still return `404`.
- Hardened `DocumentService.upload` and `DocumentController.file`: 20 MiB cap (`413`), extension allowlist + magic-byte / strict UTF-8 validation (`415`), server-detected `contentType`, filename sanitization for path traversal and `Content-Disposition` header injection, `Cache-Control: no-store` and `X-Content-Type-Options: nosniff`, and best-effort orphan deletion via `DocumentStorage.delete` on DB save failure.
- Added `RequestIdFilter` (`X-Request-Id` validated/generated, placed in MDC) and standardized `requestId` + `retryable` fields in `GlobalExceptionHandler`, `SecurityConfig`, and `JwtAuthFilter` error JSON responses.
- Batched `DiaryService` (`buildItems` + `pendingUpdates`) using `findByOfficeIdAndIdIn` across cases, clients, users, and recorded proceedings to reduce N+1 queries.
- Recorded and verified owner-confirmed `REQ-09-022` (same-day proceedings and past catch-up `nextHearingDate` allowed without duplicating same-day slots or setting `cases.nextHearingDate` to past dates).
- Backend Maven suite against disposable PostgreSQL 17.12: **51 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). `DocumentAuthorizationTest`: 3/3 passed; `DocumentUploadSafetyTest`: 2/2 passed; `HearingFlowTest`: 8/8 passed.
- `git diff --check`: PASS.
- Deferred / unimplemented from owner decisions: soft-delete/purge (`REQ-04-013`), document delete/export/approve endpoints (`REQ-04-012`), office signup-request endpoints (`REQ-04-010`), manual eCourts import provenance (`REQ-04-005`), and Stage 4 extraction/OCR-flagging/AI workflows. eCourts automated scraping/CAPTCHA bypass is declined per spec §16 and `ERR-043`.

## Next-hearing and case-status rules checkpoint (2026-12-23)

Audited and consolidated next-hearing calculation and case-status transitions against owner-confirmed Rules #1 (`REQ-09-011`, `REQ-09-020`) and #3 (`REQ-09-024`).

- Fixed `CaseService.create` overwriting `nextHearingDate` with a past `firstHearingDate`.
- Consolidated `HearingService.refreshNextHearingDate` as the single case-scoped query (`findFirstByOfficeIdAndCaseIdAndStatusAndHearingDateGreaterThanEqualOrderByHearingDateAsc`), returning `null` for `DISPOSED`/`CLOSED`/`archived` cases and replacing the previous office-wide scan.
- Routed `CaseService.changeStatus` through an explicit `ALLOWED_TRANSITIONS` map and recalculated `nextHearingDate` on status changes (including reopening).
- Blocked `HearingService.recordProceedings` from scheduling a future hearing on an already `DISPOSED`/`CLOSED`/`archived` case (`409 Conflict`).
- Backend Maven suite against disposable PostgreSQL 17.12: **46 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in). `HearingFlowTest`: 7/7 passed (includes new `nextHearingDateUsesEarliestUpcomingScheduledHearingAndExcludesPastDates` and `caseStatusTransitionMatrixAndDisposedNextHearingRulesAreEnforced`).
- `git diff --check`: PASS.

## Session isolation and auth hardening checkpoint (2026-12-23)

Implemented frontend session/cache isolation (`app/src/lib/api.ts`, `session.ts`, `queries.ts`, `token-store.ts`), backend `GlobalExceptionHandler` sanitization for malformed JSON/type mismatch/multipart/illegal-argument errors, and two new regression tests in `AuthAndRoleMatrixTest`.

- Frontend `npx tsc --noEmit` (in `app/`): PASS (0 errors).
- Frontend `EXPO_NO_TELEMETRY=1 npx eslint src/lib/api.ts src/lib/session.ts src/lib/queries.ts src/lib/token-store.ts`: PASS (0 warnings/errors). Note: full `npx expo lint` attempted telemetry write to `~/.expo`, which requires `EXPO_NO_TELEMETRY=1` in restricted environments.
- Backend Maven suite against disposable PostgreSQL 17.12 (`JAVA_HOME=/opt/homebrew/opt/openjdk@17 PATH=/opt/homebrew/opt/postgresql@17/bin:... ../tools/maven/bin/mvn -B -o -Dmaven.repo.local=/private/tmp/advocate-maven-repository test`): **44 tests run, 0 failures, 0 errors, 4 skipped** (`LiveOllamaTest` opt-in).
  - `AuthAndRoleMatrixTest`: 9 passed (includes new `roleChangeInvalidatesExistingJwtAndProtectedResponsesDisableCaching` and `malformedJsonAndInvalidUuidDoNotLeakInternalClassNames`).
  - `DocumentAuthorizationTest`: 1 passed.
  - `HearingFlowTest`: 5 passed.
  - `PaginationValidationTest`: 1 passed.
  - `TenantIsolationTest`: 1 passed.
  - `LocalDatabaseTest`: 3 passed.
  - `AiEvaluationApiTest`: 1 passed.
  - `AiGenerationTest`: 8 passed.
  - `AiUsageTest`: 1 passed.
  - `ChatCompletionsProviderTest`: 6 passed.
  - `WebAccessTest`: 4 passed.
  - `LiveOllamaTest`: 4 skipped (opt-in live model checks).
- `git diff --check`: PASS.
- Observed warnings (non-failing, retained for follow-up): Flyway notes PostgreSQL 17.12 is newer than tested PostgreSQL 16 support; Spring Security logs a generated fallback password from `UserDetailsServiceAutoConfiguration` during test startup; Surefire reports native-stream warning from PostgreSQL subprocess output.

Not yet verified: interactive browser/mobile logout, account switching, back-navigation cache behavior, and frontend field-validation UX.

## AI provider checkpoint

The backend suite ran 39 tests, with 37 passing and the two opt-in live model tests skipped in the ordinary run. The tests migrated disposable PostgreSQL, exercised the new endpoint through Spring Security with a local HTTP fixture, checked recorded token counts, and submitted competing reservations against one office allowance. Transport tests covered a truncated answer, invalid credentials, retired model, oversized response and exhausted quota. Unit tests covered exact Unicode reconstruction, the missing Groq key, route pinning and retry limits. The Groq checks used a controlled HTTP response. The owner will configure the actual free-tier key separately.

The expanded evaluation adds a second fictional source to each task. See AI_MODEL_EVALUATION.md for observed outputs and limitations, and AI_PROVIDERS.md for setup. The opt-in Qwen run passed 40 of 41 tests including the ordinary regressions. Its L-204 draft was incomplete.

This is an interim checkpoint, not a final compliance audit. Release status remains IN DEVELOPMENT.

## Automated evidence

On 2026-12-23 the isolated backend suite ran 22 tests with zero failures, errors or skipped tests. It used Java 17, Maven 3.9.9 and a disposable password-protected PostgreSQL 17 cluster. No shared database credentials were used. The preceding run exposed two pagination failures, which were corrected without deleting or weakening the existing tests.

The reproducible command from backend is

```sh
JAVA_HOME=/opt/homebrew/opt/openjdk@17 PATH=/opt/homebrew/opt/postgresql@17/bin:$PATH ../tools/maven/bin/mvn -B -o -Dmaven.repo.local=/private/tmp/advocate-maven-repository test
```

| Suite | Tests | Failures | Evidence |
|---|---|---|---|
| AuthAndRoleMatrixTest | 7 | 0 | Existing API permission checks |
| TenantIsolationTest | 1 | 0 | Two-office visibility and mutation denials |
| HearingFlowTest | 5 | 0 | Existing hearing workflow checks, pending office-policy confirmation |
| DocumentAuthorizationTest | 1 | 0 | Anonymous issuer 401, foreign-office issuer 404, authorized redirect/link and exact stored file retrieval |
| PaginationValidationTest | 1 | 0 | Reject zero, negative, oversized pages, preserve size 500 |
| LocalDatabaseTest | 3 | 0 | Missing config, unsafe URL denial, explicit loopback acceptance |
| WebAccessTest | 4 | 0 | Existing mocked IAP integration behavior, not live cloud verification |

Surefire reports are under backend/target/surefire-reports. PostgreSQL subprocess output produces a Surefire native-stream warning. It did not fail assertions, but test subprocess logging should be cleaned up separately.

Frontend TypeScript and Expo lint pass. Git diff whitespace checks pass. These checks do not demonstrate browser/mobile download usability, full cache isolation, production safety, AI quality, or all 100 failure scenarios.

## Remaining release blockers and reviews

Local interactive account provisioning, staging configuration, complete cancellation/session tests, full tenant relationship constraints, document validation, permission and retention policy, AI and legal source integrations, durable processing, exports, performance measurements, backup restoration and operational monitoring remain incomplete or unverified. All are retained in IMPLEMENTATION_TRACKER.md. Engineering/security review and professional legal review remain outstanding.

The owner must resolve section 4 product decisions and the hearing policy before dependent implementation. The generic scenario verification descriptions in ERROR_CATALOGUE.md are test intentions, not completed test procedures or evidence.
