# Backend Release Readiness Assessment

## Final Release Status: **`IN DEVELOPMENT`**

**VakeelDesk** (internal repo `innoture-advocate`) is **NOT** production-ready while external scanner/renderer infrastructure, live AI credentials, Cloud Run staging deployment, CI execution, and independent legal/advocate/security reviews remain open.

All independently executable architecture and engineering milestones are implemented and verified:
- **Backend Maven suite (`V1`–`V12`, PG `17.12`, Boot `3.5.16`, Flyway `11.7.2`, pgjdbc `42.7.15`, PDFBox `3.0.8`)**: **`28` suites, `102` tests run, `98` passed, `0` failures, `0` errors, `4` skipped** (`LiveOllamaTest`, opt-in).
- **Real `V11 → V12` upgrade migration**: verified non-destructively with conflicting legacy duplicate-email rows, unscanned documents, and approved drafts (`identities=3, memberships=3, conflicts=2, distinct_hash_flagged=2, legacy_conflict_true=2, doc_version=1, scan=SCAN_PENDING, draft_status=APPROVED`).
- **Frontend static checks**: `npx tsc --noEmit` (**0 errors**), `EXPO_NO_TELEMETRY=1 npx eslint` (**0 errors, 0 warnings**).
- **Live browser E2E**: VakeelDesk branding, `/register`, multi-office login → `/select-office`, `Invitations & Onboarding` (`DEV_ONLY`), office switching (`ADMIN` → `ADVOCATE`, clean cache reset, strict RBAC), `DEF-033` auto-refresh, `DEF-034` UX fixes, `.docx`/`.pdf` web downloads, **`0` console errors**.
- **Strict completion ledger**: **`19 / 34 = 55.9% VERIFIED`**, `5 IMPLEMENTED BUT UNVERIFIED`, `10 BLOCKED BY EXTERNAL DEPENDENCY`, `0 FAILED`, `0 NOT IMPLEMENTED`.

## Consolidated External Blockers (Owner Actions Required)
1. **Live ClamAV service (`DEF-019`)**: Provision `clamav/clamav:stable` (~2 GiB RAM) on private VPC / Docker (`deploy/docker-compose.yml`), set `APP_MALWARE_SCANNER=clamav` & `APP_MALWARE_REQUIRE_CLEAN=true`.
2. **LibreOffice + Noto fonts runtime (`DEF-020`)**: Build `deploy/Dockerfile` (installs `libreoffice-writer`, `fonts-noto-core`, `fonts-noto-ui-core`) and visually verify rendered Telugu, Hindi, Tamil, Kannada, and Malayalam PDFs + Word/LibreOffice `.docx` files.
3. **SMTP email credentials**: Provide `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `APP_EMAIL_FROM`, `APP_PUBLIC_BASE_URL` via Secret Manager.
4. **Live AI evaluation**: Provide free-tier `GROQ_API_KEY` (or run `ollama serve` with an approved model) to evaluate synthetic legal tasks and choose production model/provider/budget.
5. **Native mobile device testing**: Run an Expo development build on physical iOS/Android devices to verify `expo-file-system` + `expo-sharing` exports.
6. **Cloud Run staging & CI**: Push to GitHub to run `.github/workflows/ci.yml` (incl. Trivy CVE + CycloneDX SBOM + Docker build), then deploy staging with `--no-cpu-throttling --min-instances=1` per [STAGING_RUNBOOK.md](file:///Users/nmanyam/innoture-advocate/docs/STAGING_RUNBOOK.md).
7. **External reviews & policy sign-off**: Practicing advocate review of AP District Court starter templates, legal/privacy retention policy for purged-document derived draft text, independent penetration test, and Spring Boot `4.x` upgrade roadmap.
