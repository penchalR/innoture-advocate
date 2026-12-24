# Backend Deployment Runbook

## Profiles & Environment Separation
- **Local (`!gcp & !test`)**: requires explicit `LOCAL_DB_URL=jdbc:postgresql://127.0.0.1:<port>/advocate_local`, `LOCAL_DB_USERNAME`, `LOCAL_DB_PASSWORD`. Fails closed on missing or remote URLs. No `gcloud` credential lookup.
- **Test (`test`)**: uses disposable `TestPostgres` PostgreSQL 17 cluster, applies Flyway `V1`–`V7`.
- **Production / Cloud Run (`gcp`)**: requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`. Flyway enabled (`ddl-auto: none`). Swagger UI and API docs disabled.

## Required Production Pre-Launch Settings
- `JWT_SECRET`: strong random secret stored in Secret Manager (never use base `application.yml` random fallback across restarts/instances).
- `app.cors.allowed-origins`: explicit comma-separated frontend origins (no `*`).
- `app.trash.purge-enabled`: set `true` only once 1-month soft-delete retention & backup policy is signed off operationally.
- `app.ai.worker.enabled`: leave `false` until live provider evaluation, privacy terms, and budget authorization are complete.
- `app.ai.production.*`: leave disabled until production provider, zero-cost/paid budget, and endpoint are owner-approved.
- Dedicated platform operator flag: grant `users.is_platform_admin = TRUE` only via controlled DB operation to authorized operator account(s).
- Edge rate limiting (e.g., Cloud Armor) to complement single-instance `LoginRateLimiter` (`DEF-021`).

## Build, Migrate & Health Verification
- Build & test: `JAVA_HOME=/opt/homebrew/opt/openjdk@17 PATH=/opt/homebrew/opt/postgresql@17/bin:$PATH ../tools/maven/bin/mvn -B -o -Dmaven.repo.local=/private/tmp/advocate-maven-repository test` (from `backend/`).
- Liveness probe: `GET /api/v1/health/live` → `200 {"status":"UP"}`.
- Readiness probe: `GET /api/v1/health/ready` → `200 {"status":"READY","database":"UP"}` (returns `503` if DB down; unaffected by AI outages).
- **Rollback**: roll back Cloud Run revision for compatible additive migrations (`V1`–`V7` are all strictly additive and backward-compatible with previous rows). Never run `flyway repair` or `flyway clean` blindly on production.
- **Not yet verified**: live Cloud Run staging deployment, mounted Cloud Storage persistence across redeploys, external monitoring/alerting wiring.
