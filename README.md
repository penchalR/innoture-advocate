# Advocate Office & Legal Case Management System

A multi-tenant Digital Advocate Diary and Case Management platform: case register, daily case diary, hearing proceedings with next-date scheduling, dashboard, day summaries, calendar, clients, tasks and documents, delivered as one Expo app that runs on Android, iOS and the web.

## Layout

| Path | What it is |
|---|---|
| `docs/01-mvp-scope.md` | Scope decisions and the business rules the MVP must enforce |
| `docs/02-architecture.md` | Modular-monolith architecture, roles, tenancy, storage |
| `docs/03-data-model.md` | PostgreSQL schema and derived diary/dashboard logic |
| `docs/04-api-contract.md` | Binding REST contract for `/api/v1` (kept in sync with the backend) |
| `docs/05-implementation-plan.md` | Phases, acceptance criteria, run instructions |
| `backend/` | Spring Boot 3 (Java 17) REST service: Flyway migrations, JWT auth, role matrix, office-scoped repositories, audit log, local-disk document storage (S3-ready interface) |
| `app/` | Expo (TypeScript, expo-router) client for mobile and web: Dashboard, Cases, Diary, Calendar, More |
| `tools/maven/` | Local Maven 3.9.9 used for builds in this workspace |

## Quick start

Local startup requires an isolated loopback database configured through LOCAL_DB_URL, LOCAL_DB_USERNAME and LOCAL_DB_PASSWORD. Follow [isolated setup](docs/LOCAL_SETUP.md) and the current [implementation tracker](docs/IMPLEMENTATION_TRACKER.md). The launcher validates and migrates the local schema and provisions two fictional offices on first run.

```bash
bash tools/local-setup.sh
```

Sign in as admin@vakeeldesk.test using the generated local password in backend/data/local-demo-password and select a fictional office.

Open [Swagger](http://localhost:8080/swagger-ui/index.html) to inspect the API. Run tests separately with `../tools/maven/bin/mvn test` from `backend/`.

Start the web client in a separate terminal from the project root, then open http://localhost:8081.

```bash
cd app
npm install
EXPO_PUBLIC_API_URL=http://localhost:8080/api/v1 npx expo start --web --localhost --port 8081
```

For mobile development, run `npm start` in `app/` with `EXPO_PUBLIC_API_URL` set to the API address reachable from the device.

## What is verified

- Backend: `mvn clean verify` green (auth/role matrix, hearing flow rules, tenant isolation).
- Client: `npx tsc --noEmit` and `expo lint` clean.
- Live smoke against the running backend: login, dashboard, diary grouping, recording proceedings with a next hearing date (case appears once on the future date, stays on the original date, stage and next-date fields update atomically), duplicate schedule and proceedings replay both rejected with 409, partial `PUT` preserves untouched case fields, notes/task/status round-trips, assistant role denied admin endpoints.

## Deferred by design

eCourts/CNR integration, cause-list import, push notifications, client portal, fee and invoice management, AI summaries, OCR, regional languages, WhatsApp integration. Extension points are documented in `docs/01-mvp-scope.md` and `docs/02-architecture.md`.

## Serverless deployment

See [Cloud Run and Neon deployment](docs/gcp.md). Run `./deploy/gcp.sh --check` for a local build without cloud changes.
