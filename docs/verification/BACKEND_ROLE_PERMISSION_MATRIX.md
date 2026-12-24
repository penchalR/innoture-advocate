# Backend Role & Permission Matrix

Enforced server-side via `SecurityConfig`, `JwtAuthFilter` (DB check of `active` and `role` on every request), `@PreAuthorize`, and service-level resource assignment checks.

| Capability | Anonymous | `ASSISTANT` | `ADVOCATE` | `ADMIN` (Tenant) | `ADMIN` + `is_platform_admin` |
|---|---|---|---|---|---|
| Health probes (`/health/live`, `/ready`) | ALLOW | ALLOW | ALLOW | ALLOW | ALLOW |
| Public signup request (`POST /public/signup-requests`) | ALLOW | ALLOW | ALLOW | ALLOW | ALLOW |
| Review signup requests (`/admin/signup-requests/**`) | 401 | 403 | 403 | 403 | ALLOW |
| Manage office users / reference data | 401 | 403 | 403 | Own office only (no self-demote/deactivate) | Own office only |
| List / view / edit cases, history, notes | 401 | Office cases (`PUT` permitted fields only) | **Assigned cases only** (`403` otherwise) | Own office | Own office |
| Change case status / reopen `DISPOSED` or `CLOSED` | 401 | 403 | 403 | Own office | Own office |
| Schedule / reschedule hearings | 401 | 403 | **Assigned cases only** (`403`) | Own office | Own office |
| Record proceedings | 401 | Own office | **Assigned cases only** (`403`) | Own office | Own office |
| Client detail linked cases | 401 | Own office | Filtered to **assigned cases only** | Own office | Own office |
| Tasks (list/create/patch) | 401 | Own office | **Assigned cases** + unassigned office tasks (`403` on others) | Own office | Own office |
| Documents: list / upload / view download-link / extract | 401 | Own office | **Assigned cases only** (`403`) | Own office | Own office |
| Documents: export-link / approve / soft-delete / restore / trash | 401 | **403** | **Assigned cases only** (`403`) | Own office | Own office |
| Documents: `/file` signed URL (600s HMAC-SHA256) | Valid signature on non-deleted doc | Same | Same | Same | Same |
| Drafts & summaries: create / read / edit | 401 | Own office | **Assigned / own only** (`403`) | Own office | Own office |
| Drafts & summaries: approve | 401 | **403** | **Assigned / own only** (`403`) | Own office | Own office |
| AI evaluations & AI jobs | 401 | **403** | **Assigned / own only** (`403`) | Own office | Own office |
| Foreign-office UUID on any resource | 401 | 404 | 404 | 404 | 404 |
