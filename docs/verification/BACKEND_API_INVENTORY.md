# Backend API Inventory

56 REST endpoints across 11 controllers (plus `WebRoutes` static SPA routes). Base path: `/api/v1`.

| Controller | Method & Path | Auth / Role | Assignment / Tenant Scope | Covered By |
|---|---|---|---|---|
| `HealthController` | `GET /health/live`, `GET /health/ready` | Public | None (no secrets/AI dependency) | `OfficeSignupRequestTest` |
| `AuthController` | `POST /auth/login` | Public (rate limited 10/15m) | Email lookup (`DEF-002` open for cross-office dup email) | `AuthAndRoleMatrixTest` |
| `AuthController` | `GET /auth/me` | Authenticated | Caller's `(officeId, id)`, `Cache-Control: no-store` | `AuthAndRoleMatrixTest` |
| `AuthController` | `GET /auth/users`, `POST /auth/users`, `PATCH /auth/users/{id}`, `POST /auth/users/{id}/web-access` | `ADMIN` | Caller's `officeId`; self-deactivate/self-demote blocked (`400`) | `AuthAndRoleMatrixTest`, `AdversarialBackendAuditTest`, `WebAccessTest` |
| `ReferenceController` | `GET /reference` | Authenticated | Caller's `officeId` | `AbstractApiTest` / `AuthAndRoleMatrixTest` |
| `ReferenceController` | `POST /reference/{courts,case-types,stages,purposes}` | `ADMIN` | Caller's `officeId` | `AuthAndRoleMatrixTest`, `AdversarialBackendAuditTest` |
| `ClientController` | `GET /clients`, `POST /clients`, `GET /clients/{id}` | Authenticated | `officeId`; bounds `page>=0, size 1..500`; `client.cases` filtered for `ADVOCATE` | `AdversarialBackendAuditTest`, `TenantIsolationTest` |
| `CaseController` | `GET /cases`, `POST /cases` | Authenticated | `officeId`; `ADVOCATE` list assigned only; active `ADMIN`/`ADVOCATE` assignee required; advisory-locked ref | `AuthAndRoleMatrixTest`, `PaginationValidationTest`, `AdversarialBackendAuditTest` |
| `CaseController` | `GET /cases/{id}`, `PUT /cases/{id}`, `GET /cases/{id}/history`, `GET /cases/{id}/notes`, `POST /cases/{id}/notes` | Authenticated | `officeId` (`404`); `ADVOCATE` assigned only (`403`); optional `expectedVersionLock` (`409`); live IST `nextHearingDate` | `AdversarialBackendAuditTest`, `HearingFlowTest`, `AuthAndRoleMatrixTest` |
| `CaseController` | `PATCH /cases/{id}/status` | `ADMIN` | `officeId`; explicit `ALLOWED_TRANSITIONS` table | `HearingFlowTest`, `AuthAndRoleMatrixTest` |
| `CaseController` | `POST /cases/{id}/hearings` | `ADMIN`, `ADVOCATE` | `officeId`; `ADVOCATE` assigned only (`403`) | `HearingFlowTest`, `AdversarialBackendAuditTest` |
| `HearingController` | `POST /hearings/{id}/reschedule` | `ADMIN`, `ADVOCATE` | `officeId`; `ADVOCATE` assigned only (`403`) | `HearingFlowTest`, `AdversarialBackendAuditTest` |
| `HearingController` | `POST /hearings/{id}/proceedings` | Authenticated | `officeId`; `ADVOCATE` assigned only (`403`); same-day & catch-up allowed | `HearingFlowTest`, `AdversarialBackendAuditTest` |
| `DiaryController` | `GET /diary`, `GET /diary/pending-updates`, `GET /diary/awaiting-next-date`, `GET /summary/day` | Authenticated | `officeId`; IST `BusinessClock.today()` | `HearingFlowTest`, `AdversarialBackendAuditTest` |
| `DashboardController` | `GET /dashboard` | Authenticated | `officeId`; IST `BusinessClock.today()` | `HearingFlowTest`, `AdversarialBackendAuditTest` |
| `TaskController` | `GET /tasks`, `POST /tasks`, `PATCH /tasks/{id}` | Authenticated | `officeId`; `ADVOCATE` assigned only (`403`); `overdue=true` honors `caseId` & `status` | `TenantIsolationTest`, `AdversarialBackendAuditTest` |
| `DocumentController` | `GET /cases/{caseId}/documents`, `POST /cases/{caseId}/documents` | Authenticated | `officeId`; `ADVOCATE` assigned only (`403`); 20 MiB (`413`), magic-byte/UTF-8 (`415`), `docType<=80`, SHA-256, `OCR_REQUIRED` flag, https provenance | `DocumentAuthorizationTest`, `DocumentUploadSafetyTest` |
| `DocumentController` | `GET /documents/{id}/download`, `GET /documents/{id}/download-link` | Authenticated | `officeId`; `ADVOCATE` assigned only (`403`); HMAC-SHA256 600s URL, `no-store` | `DocumentAuthorizationTest` |
| `DocumentController` | `GET /documents/{id}/export-link`, `POST /documents/{id}/approve`, `DELETE /documents/{id}`, `POST /documents/{id}/restore`, `GET /documents/trash` | `ADMIN`, assigned `ADVOCATE` | `ASSISTANT` denied (`403`); 1-month soft-delete `purgeAfter` | `DocumentAuthorizationTest` |
| `DocumentController` | `GET /documents/{id}/file` | Signed HMAC capability (600s) | Active (non-deleted) docs only; `no-store`, `nosniff`, sanitized `Content-Disposition` | `DocumentAuthorizationTest` |
| `DocumentController` | `POST /documents/{id}/extract`, `GET /documents/{id}/extraction` | Authenticated | `officeId`; `ADVOCATE` assigned only (`403`); cached by SHA-256 | `DocumentExtractionAndAiJobTest`, `SafeDocumentExtractorTest` |
| `OfficeSignupController` | `POST /public/signup-requests` | Public | Pre-tenant `PENDING` only; unique partial index per email | `OfficeSignupRequestTest`, `AdversarialBackendAuditTest` |
| `OfficeSignupController` | `GET /admin/signup-requests`, `POST /admin/signup-requests/{id}/review` | `ADMIN` + `is_platform_admin=true` | Atomic `WHERE status='PENDING'` update (`409` on race) | `OfficeSignupRequestTest`, `AdversarialBackendAuditTest` |
| `AiEvaluationController` | `POST /ai/evaluations/{task}` | `ADMIN`, `ADVOCATE` | Server-owned fictional fixture only; disabled without config | `AiEvaluationApiTest`, `AiGenerationTest` |
| `AiJobController` | `POST /ai/jobs`, `GET /ai/jobs`, `GET /ai/jobs/{id}`, `POST /ai/jobs/{id}/cancel` | `ADMIN`, `ADVOCATE` | `officeId`; `ADVOCATE` assigned/own only; `ON CONFLICT DO NOTHING` idempotency; `SKIP LOCKED` | `DocumentExtractionAndAiJobTest`, `AdversarialBackendAuditTest` |
| `DraftAndSummaryController` | `GET /templates` | Authenticated | Shared `UNAPPROVED_STARTER` + office templates | `WorkspaceDraftAndSummaryTest` |
| `DraftAndSummaryController` | `POST/GET/PUT /drafts`, `GET /drafts/{id}/versions`, `PATCH /drafts/{id}/sections/{key}`, `POST /drafts/{id}/approve` | Authenticated (approve: no `ASSISTANT`) | `officeId`; `ADVOCATE` assigned/own only; optimistic `version_lock` (`409`); citation validation (`400`) | `WorkspaceDraftAndSummaryTest`, `AdversarialBackendAuditTest` |
| `DraftAndSummaryController` | `POST/GET/PUT /summaries`, `POST /summaries/{id}/approve` | Authenticated (approve: no `ASSISTANT`) | Same as drafts | `WorkspaceDraftAndSummaryTest`, `AdversarialBackendAuditTest` |
