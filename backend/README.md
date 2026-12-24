# Advocate Office & Legal Case Management — Backend

Spring Boot 3.3 (Java 17) modular monolith implementing the MVP described in
`docs/01-mvp-scope.md` … `docs/05-implementation-plan.md`. REST API under
`/api/v1`, JWT auth, Flyway migrations and isolated PostgreSQL for development and tests.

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

Install Java 17 and PostgreSQL tools. Follow [isolated local setup](../docs/LOCAL_SETUP.md). Explicit LOCAL_DB_URL, LOCAL_DB_USERNAME and LOCAL_DB_PASSWORD are required. Do not retrieve deployed credentials for local testing.

```bash
cd backend
bash ../tools/local-setup.sh
```

Default, local and dev launches accept only the configured local advocate_local database on 127.0.0.1. Missing or unsafe configuration stops startup. The explicit local launcher enables Flyway and idempotently provisions two fictional offices with an ordinary tenant administrator and sample records. The server binds to loopback and generates a fresh local signing key at startup. Local profile document binaries live under backend/data/local-uploads.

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

# Supply a fictional local session token after running the local bootstrap.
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
