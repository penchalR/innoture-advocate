# Implementation Plan

## Phases

1. **Skeleton + specs** (done): repository layout, MVP scope, architecture, data model, API contract.
2. **Backend vertical slice**: Spring Boot app, Flyway V1 schema + seeds, JWT auth with office scoping, reference data, clients, cases, diary, hearing scheduling and proceedings with the atomic next-date rule, dashboard, day summary, tasks, documents (local-disk storage), audit logging. Unit/integration tests for: hearing update appends history, duplicate next-date prevention, pending-updates and awaiting-next-date derivation, disposed-case scheduling rejection, cross-office isolation.
3. **Cross-platform client**: Expo app with tab navigation, auth screen, dashboard cards navigating to filtered lists, case list/detail/create-edit with Zod validation, diary day view with yesterday/today/tomorrow/week shortcuts and grouping, hearing update form launched from a diary row, calendar month view, tasks, clients, documents (upload on native/web via picker), More tab with users/reference admin, logout. React Native Web build for the desktop portal.
4. **Hardening**: role-matrix tests, error toasts, empty/loading states, pagination on lists, seed demo data script for realistic diary/dashboards.

## Acceptance criteria (MVP)

- Login as admin, junior, assistant produces different capabilities, enforced server-side.
- A case created with a first hearing date appears on that date's diary and on the calendar.
- Recording proceedings with a next hearing date moves the case to the future diary date, keeps it on the original date's diary, updates case stage, and shows exactly one hearing on the future date.
- A hearing recorded without a next date surfaces in Awaiting Next Hearing Date.
- A hearing left unrecorded past its date surfaces in Pending Hearing Updates.
- A disposed case cannot be scheduled; reopening (admin) allows scheduling again.
- Day summary totals agree with the diary rows for that date.
- Every authenticated request is scoped to one office; a second office's data is invisible.
- The same app build runs on web and device emulators.

## Running locally

Backend:
```
cd backend
../tools/maven/bin/mvn spring-boot:run       # uses shared Neon, see backend/README.md
../tools/maven/bin/mvn test                  # uses disposable PostgreSQL
```
Use an existing development office account.

Client:
```
cd app
npm install
EXPO_PUBLIC_API_URL=http://localhost:8080/api/v1 npm start        # mobile shells
EXPO_PUBLIC_API_URL=http://localhost:8080/api/v1 npx expo start --web
```
