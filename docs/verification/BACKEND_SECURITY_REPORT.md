# Backend Security Report

Reference frameworks: OWASP ASVS / OWASP API Security Top 10 guidance (automated/manual code audit only — no formal certification claimed).

## Controls Verified by Execution
- **BOLA / Object-Level Auth (`DEF-001` fixed)**: `AdversarialBackendAuditTest` verifies 3-office isolation (`404` on foreign IDs across all endpoints) and `ADVOCATE` assignment enforcement (`403` on unassigned cases, hearings, notes, documents, tasks, drafts, summaries, AI jobs).
- **Function-Level Auth & Platform Admin Separation**: Tenant `ADMIN` receives `403` on pre-tenant `/admin/signup-requests`; `ADMIN` cannot self-deactivate or self-demote (`400`); `ASSISTANT` receives `403` on delete/export/approve/AI/user-mgmt.
- **Session & JWT (`DEF-015`, `DEF-016` fixed)**: `JwtAuthFilter` checks persisted `active` and `role` on every request (`401` on deactivation/demotion); `/auth/me` returns `Cache-Control: no-store`; `JwtService` enforces `>= 32`-byte HS256 secret and rejects placeholder secrets in `gcp`/`staging`/`prod`/`production` (`JwtServiceTest` 7/7); `UserDetailsServiceAutoConfiguration` excluded (no generated default password warning).
- **Rate Limiting (`DEF-021` fixed)**: PostgreSQL-backed `LoginRateLimiter` (`V8__document_purge_cleanup_and_rate_limit.sql`) enforces 10 failed logins / 15 min across multiple instances and restarts using SHA-256 hashed `(email|ip)` bucket keys (zero raw PII stored). Pair with `server.forward-headers-strategy: native` on Cloud Run behind a trusted load balancer.
- **Upload Safety & Headers**: 20 MiB cap (`413`), allowlist + magic-byte / strict UTF-8 checks (`415`), `docType <= 80`, sanitized filenames, `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`, XXE-hardened DOCX XML parsing, ZIP entry/size limits, orphan deletion on DB failure.
- **Signed URLs (`DEF-006` fixed)**: Upgraded to `HmacSHA256`, 600s TTL, blocked on soft-deleted documents.
- **CORS (`DEF-009` fixed)**: Removed `*` wildcard; uses configurable `app.cors.allowed-origins`.
- **Error Sanitization & Tracing**: `RequestIdFilter` validates/generates `X-Request-Id`; `GlobalExceptionHandler` strips Java/Jackson internals.
- **SSRF Guard**: `SafeOutboundUrlValidator` enforces HTTPS, port 443, explicit allowlist, blocks loopback/RFC1918/link-local/metadata/CGNAT/ULA IPv4+IPv6.

## Dependency Security Upgrade (2026-12-24)
Authoritative CVE checks identified exposures in the original Spring Boot `3.3.4` stack (`CVE-2024-38819`, `CVE-2024-52316`, `CVE-2024-52317`, `CVE-2026-22732`, `CVE-2026-68497`, `CVE-2026-54291`, `CVE-2026-107315`, `CVE-2025-49146`, plus Spring Boot `3.3.x` OSS EOL June 2025). Upgraded in `pom.xml` without breaking API changes:
- `spring-boot`: `3.3.4` → **`3.5.16`** (latest/final 3.x OSS release, June 2026)
- `spring-webmvc`: `6.1.13` → **`6.2.19`**
- `spring-security-core`: `6.3.3` → **`6.5.11`**
- `tomcat-embed-core`: `10.1.30` → **`10.1.55`**
- `jackson-databind`: `2.17.2` → **`2.21.4`**
- `hibernate-core`: `6.5.3.Final` → **`6.6.53.Final`**
- `flyway-core` / `flyway-database-postgresql`: `10.10.0` → **`11.7.2`** (PG 17 supported)
- `postgresql`: `42.7.4` → **`42.7.15`**
- `logback-core`: `1.5.8` → **`1.5.34`**
- `springdoc-openapi-starter-webmvc-ui`: `2.6.0` → **`2.8.17`**
- `org.apache.pdfbox:pdfbox`: added **`3.0.8`** (Apache 2.0, fixes `CVE-2026-23907` & `CVE-2026-33929`; `ExtractEmbeddedFiles` utility unused)

**Important lifecycle note**: Spring Boot `3.5.x` OSS support ended **June 30, 2026**. Moving to Spring Boot `4.x` (for continued OSS patches beyond June 2026) is a planned major-version upgrade requiring separate authorization.

## Open / Residual Risks
- **P1 (`DEF-002`)**: Duplicate email across offices causes ambiguous login (characterized in `BackendAuditVerificationTest`; unsigned UUID sort picks one office and returns `401` for the other).
- **P1 (`DEF-019`)**: No external malware scanner configured yet (`UnconfiguredMalwareScanner` fails closed with `UNAVAILABLE`; never marks unscanned files `CLEAN`).
- **P2**: `600s` signed URLs are bearer capabilities until expiry (per owner decision `REQ-04-013`).
- **P2**: `SafeOutboundUrlValidator` needs socket-IP pinning and redirect-hop re-validation once an approved outbound connector exists.
- **P2**: `LoginRateLimiter` uses `HmacSHA256` keyed with `app.jwt.secret` (pseudonymization, **not** complete anonymization). Automated full-tree SBOM/OSV/OWASP Dependency-Check scanner remains recommended in CI before production.
- **P2**: Production `JWT_SECRET` must be generated via CSPRNG (`openssl rand -base64 48`), stored in Secret Manager, and rotated cleanly (current architecture supports single active key with restart; zero-downtime dual-key rotation is a future enhancement). Character-diversity checks are supplemental only, not proof of cryptographic entropy.
- Independent third-party penetration test / security review remains outstanding before production launch.
