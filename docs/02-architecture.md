# Architecture

## Shape

Modular monolith. One Spring Boot service, one PostgreSQL database, one Expo client (React Native + React Native Web). No microservices.

```
AdvacateApp/
  backend/          Spring Boot 3 (Java 17), REST, Flyway, JPA
  app/              Expo app: Android/iOS/Web from one codebase
  docs/             specs
  tools/maven       local Maven used for builds in this workspace
```

## Backend layout

```
backend/src/main/java/com/advocate/office/
  config/        security (JWT filter), CORS, OpenAPI, data seeding
  domain/        one package per module:
    auth/        login, current user, staff administration
    reference/    case types, courts, stages, hearing purposes
    client/       client register
    casemgmt/     cases, search, diary, hearing scheduling + proceedings
    task/         tasks and reminders data
    document/     document metadata + storage adapter (LocalDiskStorage / S3-ready interface)
    dashboard/    aggregate read models
    audit/        append-only audit log
  common/        errors, pagination, office-scoping helpers
```

Layering: controller -> service -> repository. Every repository query filters by `officeId` taken from the authenticated principal; no endpoint accepts an office id from the client.

## Multi-tenancy

Row-level tenant column `office_id` on every business table, resolved from the JWT on every request. An office admin can manage only their office's users, reference data, cases, clients, tasks and documents.

## Auth

JWT bearer tokens (stateless), BCrypt password hashing. Roles: `ADMIN` (advocate/office administrator), `ADVOCATE` (junior advocate), `ASSISTANT` (clerk). Role matrix:

| Capability | ADMIN | ADVOCATE | ASSISTANT |
|---|---|---|---|
| Manage users/reference data | yes | no | no |
| Create/edit/archive cases | yes | assigned cases | create + permitted fields |
| Record hearing proceedings, next date | yes | yes | yes |
| Reschedule hearings | yes | yes | no |
| Reopen disposed case | yes | no | no |
| Manage clients/tasks/documents | yes | yes | yes |
| View all office cases | yes | assigned | yes (read) |

## Storage

`DocumentStorage` interface with a `local-disk` implementation for dev/test and an `s3` placeholder binding behind a profile flag; presigned/time-limited download URLs are produced by the same interface, so the S3 swap changes configuration only.

## Frontend

- Expo Router file-based routing, bottom tab navigation: Dashboard, Cases, Diary, Calendar, More.
- TanStack Query for all server state; Zustand only for auth/session UI state.
- React Hook Form + Zod for hearing update and case forms (the two highest-value forms).
- `lib/api.ts` is the single HTTP client: base URL from `EXPO_PUBLIC_API_URL`, bearer token from SecureStore (native) / localStorage (web).
- Hearing update is a flow reachable directly from a diary row; after success the diary and dashboard queries invalidate.
- Web support via `react-native-web`; `app.json` keeps `"web": {"output": "single"}` for a static web build deployable behind any CDN.

## Notable decisions

- Proceedings live in their own table keyed 1:1 to the hearing row, so a hearing date's diary slot and its recorded outcome are distinct concerns.
- "Awaiting next hearing date" is derived (completed latest hearing without a successor), not a stored flag, so it cannot drift.
- Outcomes and stages are enum-checked server-side; the list of hearing purposes/courts/case types/stages is office-owned reference data.
