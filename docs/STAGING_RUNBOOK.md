# VakeelDesk — Cloud Run Staging & Production Deployment Runbook

**Status:** Staging configuration prepared; **live cloud deployment NOT executed** (requires authorized GCP project credentials, Secret Manager entries, and owner approval before incurring cloud costs).

## 1. Architecture Overview
- **App Service**: Cloud Run (`deploy/Dockerfile` — `eclipse-temurin:17-jre`, non-root `1000:1000`, `libreoffice-writer` + `fonts-noto-core` + `fonts-noto-ui-core` for Telugu/Hindi/Tamil/Kannada/Malayalam PDF rendering).
- **Database**: Cloud SQL PostgreSQL 17 with automated daily backups + Point-in-Time Recovery (PITR). Flyway `V1`–`V12` runs automatically on startup (`spring.flyway.enabled=true`).
- **Object Storage**: Google Cloud Storage / persistent volume mounted at `/documents` (or GCS adapter when enabled).
- **Malware Scanning**: Separate ClamAV (`clamd`) service (`mem_limit: 2g`) on private VPC connector (`APP_MALWARE_SCANNER=clamav`, `APP_MALWARE_REQUIRE_CLEAN=true`, `APP_MALWARE_CLAMAV_HOST=<private-ip>`, `APP_MALWARE_CLAMAV_PORT=3310`). Do **not** colocate `clamd` inside a small app container.
- **Email Delivery**: Configure `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `APP_EMAIL_FROM`, and `APP_PUBLIC_BASE_URL` via Secret Manager/env vars. Without `SMTP_HOST`, production honestly logs `NOT_CONFIGURED` and never fabricates delivery.

## 2. Cloud Run CPU & Background Worker Lifecycle
Important: `AiJobWorker` and `TrashPurgeJob` use Spring `@Scheduled` polling.
- On Cloud Run with **CPU allocated only during requests** (default), scheduled jobs pause between HTTP calls!
- For staging/production AI workers, set **`--no-cpu-throttling --min-instances=1`** (always-allocated CPU) and at least `2 vCPU / 2 GiB RAM` (LibreOffice headless PDF conversion spikes ~300–500 MB per concurrent job).
- Keep `APP_PDF_LIBREOFFICE_MAX_CONCURRENT=2` so concurrent PDF exports never OOM the container.

## 3. Required Secret Manager Variables
Generate secrets with CSPRNG (`openssl rand -base64 48`). Never commit them:
- `DB_URL` (`jdbc:postgresql://...`)
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET` (minimum 32 bytes high-entropy random; `JwtService` refuses placeholder/low-entropy values under `gcp`/`staging`/`prod`)
- `ADMIN_EMAIL` / `ADMIN_PASSWORD` (bootstrap only)
- `GROQ_API_KEY` (optional, free-tier fictional evaluation only until DPA/privacy terms approved)
- `SMTP_HOST` / `SMTP_PORT` / `SMTP_USERNAME` / `SMTP_PASSWORD`

## 4. Trusted Proxy & Security Configuration
- Set `server.forward-headers-strategy: native` on Cloud Run so `LoginRateLimiter` receives the real client IP (not the load balancer IP).
- Set explicit `APP_CORS_ALLOWED_ORIGINS` (never `*`).
- Verify `springdoc.api-docs.enabled=false` and `springdoc.swagger-ui.enabled=false` (already configured in `application-gcp.yml`).
- Confirm `TestMalwareScanner`, `MockChatProvider`, and `AiEvaluationController` are strictly disabled under `SPRING_PROFILES_ACTIVE=gcp` (enforced via `@Profile`).

## 5. Staging Verification Checklist
1. `GET /api/v1/health/live` → `200 {"status":"UP"}`
2. `GET /api/v1/health/ready` → `200` with `database: UP`, `malwareScanner: UP`, `indicPdfRenderer: UP`
3. Upload harmless EICAR test file → rejected `422 malware_detected`; upload clean PDF → `scanStatus: CLEAN`
4. Export Telugu/Hindi/Tamil draft as `?format=pdf` → `200 application/pdf`, inspect conjunct shaping visually
5. Run backup/PITR drill into isolated DB + storage snapshot and verify SHA-256 + tenant `404` + auth `401`/`403`
