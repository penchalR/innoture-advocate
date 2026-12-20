# Advocate Office & Legal Case Management — Backend

Spring Boot 3.3 (Java 17) modular monolith implementing the MVP described in
`docs/01-mvp-scope.md` … `docs/05-implementation-plan.md`. REST API under
`/api/v1`, JWT auth, Flyway migrations, shared Neon PostgreSQL for development and isolated PostgreSQL for tests.

## Layout

```
backend/src/main/java/com/advocate/office/
  config/        security (JWT filter), OpenAPI, admin bootstrap + demo data seeder
  common/        {code,message} error envelope, pagination, auth context
  domain/
    auth/        offices, users, login, staff administration
    reference/   case types, courts, stages, hearing purposes
    client/      client register
    casemgmt/   cases, diary, day summary, hearings + proceedings
    task/        tasks
    document/    document metadata + DocumentStorage (local disk, S3-ready)
    dashboard/   aggregate read models
    audit/       append-only audit log
```

Every repository query filters by `officeId` resolved from the JWT; no endpoint
accepts an office id from the client.

## Building and testing

Maven is not on PATH in this workspace; use the bundled distribution:

```bash
/Users/innoture/AdvacateApp/tools/maven/bin/mvn -f /Users/innoture/AdvacateApp/backend/pom.xml clean verify
```

Tests require PostgreSQL tools `initdb` and `pg_ctl` on PATH (PostgreSQL 17 tested). Run as a non-root user. Maven creates a disposable password-protected loopback cluster, applies Flyway, then removes the cluster at JVM shutdown. The same tools are needed for the deployment build.

## Running locally

Install Java 17 and Google Cloud CLI. Each developer must sign in with an account that can access `advocate-db-user` and `advocate-db-password` in Secret Manager in `innoture-advocate-dev`. Scope Secret Manager Secret Accessor to these two secrets. An already authenticated developer can skip the login command.

```bash
gcloud auth login
cd backend
../tools/maven/bin/mvn spring-boot:run
```

Default, local and dev launches connect over verified TLS to the shared Neon database `neondb`. Missing credentials or connectivity stop startup. The server binds to loopback and generates a fresh local signing key at startup. Sign in again after restarting. Use an existing office account. Cloud Run manages migrations and initial admin setup. Local database changes are shared immediately. Document binaries are still local under `uploads`, so use Cloud Run for shared document uploads.

Swagger UI is available at http://localhost:8080/swagger-ui/index.html.

## Schema choices

- Enum values use CHECK constraints. The unique constraint on case and hearing date also covers cancelled hearings.
- Audit details are stored as JSON text.
- Login identifies a user by email alone (emails are unique per office); with a
  single office per deployment this is unambiguous. If multiple offices ever share
  an email address, login should switch to office-qualified usernames.

## Curl walkthrough

```bash
BASE=http://localhost:8080/api/v1

# Supply a valid local session token. The following requests write shared data.
read -rs TOKEN

# reference data (court ids, case types, stages, purposes)
curl -s $BASE/reference -H "Authorization: Bearer $TOKEN"

# create a case with a first hearing tomorrow
TOMORROW=$(date -v+1d +%F 2>/dev/null || date -d tomorrow +%F)
CASE=$(curl -s -X POST $BASE/cases -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d "{
    \"caseNumber\":\"CC 101/2025\",\"caseYear\":2025,\"caseTypeId\":\"a0000000-0000-0000-0000-000000000002\",
    \"title\":\"State vs Demo\",\"courtId\":\"<courtId>\",\"stageId\":\"b0000000-0000-0000-0000-000000000001\",
    \"priority\":\"NORMAL\",\"firstHearingDate\":\"$TOMORROW\",
    \"firstHearingPurposeId\":\"c0000000-0000-0000-0000-000000000001\"}")
CASE_ID=$(echo $CASE | sed -E 's/.*"id":"([^"]+)".*/\1/')

# diary for tomorrow shows the new case
curl -s "$BASE/diary?date=$TOMORROW" -H "Authorization: Bearer $TOKEN"

# record proceedings with a next hearing date two days later
NEXT=$(date -v+2d +%F 2>/dev/null || date -d "+2 days" +%F)
HEARING_ID=$(curl -s "$BASE/diary?date=$TOMORROW" -H "Authorization: Bearer $TOKEN" \
  | sed -E 's/.*"hearingId":"([^"]+)".*/\1/')
curl -s -X POST $BASE/hearings/$HEARING_ID/proceedings -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d "{
    \"proceedings\":\"Evidence recorded\",\"outcome\":\"ADJOURNED\",
    \"stageId\":\"b0000000-0000-0000-0000-000000000003\",
    \"nextHearingDate\":\"$NEXT\",
    \"nextHearingPurposeId\":\"c0000000-0000-0000-0000-000000000002\"}"

# the case stays on tomorrow's diary (updated) and appears on the next date's diary
curl -s "$BASE/diary?date=$TOMORROW" -H "Authorization: Bearer $TOKEN"
curl -s "$BASE/diary?date=$NEXT"     -H "Authorization: Bearer $TOKEN"

# dashboards
curl -s $BASE/dashboard -H "Authorization: Bearer $TOKEN"
curl -s "$BASE/summary/day?date=$TOMORROW" -H "Authorization: Bearer $TOKEN"
```
