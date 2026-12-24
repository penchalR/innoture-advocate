# Isolated development and tests

Never use cloud database credentials, a production database tunnel, or the gcp profile for local testing. LocalDatabase no longer invokes gcloud. Local startup requires LOCAL_DB_URL, LOCAL_DB_USERNAME and LOCAL_DB_PASSWORD. The URL must name advocate_local on literal 127.0.0.1 with an explicit port and no query options. Missing or rejected configuration fails before connecting.

## macOS automated verification

Install Java 17 and PostgreSQL 17 tools if absent. This session used Homebrew, without starting its database service. Homebrew initializes a default cluster as an installation side effect, but tests do not use it.

```sh
brew install openjdk@17 postgresql@17
export JAVA_HOME="$(brew --prefix openjdk@17)"
export PATH="$(brew --prefix postgresql@17)/bin:$PATH"
cd backend
../tools/maven/bin/mvn test
```

If using the temporary dependency cache populated during this session, add `-Dmaven.repo.local=/private/tmp/advocate-maven-repository`. TestPostgres creates a password-protected disposable cluster on a random loopback port, applies migrations and deletes its own cluster on shutdown. It overrides datasource and Flyway credentials. Never set a cloud URL to resolve a test failure.

## Windows automated verification

Install Java 17, PostgreSQL 17 command-line tools and Maven 3.9.9 from their vendors. The bundled tools/maven contains Unix launchers, so Windows needs the Maven distribution's mvn.cmd. Adjust paths to the installed locations. Windows execution remains unverified.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:Path = 'C:\Program Files\PostgreSQL\17\bin;C:\Tools\apache-maven-3.9.9\bin;' + $env:Path
Set-Location backend
mvn.cmd test
```

## Local application setup and startup (macOS)

The local database `advocate_local` already exists at 127.0.0.1:5432 and is owned by the local `advocate_local` database role. From the repository root, run:

```sh
bash tools/local-setup.sh
```

Enter the dedicated **database** password at the prompt. This machine's PostgreSQL currently uses trust authentication for loopback, as verified with `pg_hba_file_rules`. For that existing local-only configuration use the exact command verified on this machine:

```sh
LOCAL_DB_TRUST=1 LOCAL_MAVEN_REPO=/private/tmp/advocate-maven-repository bash tools/local-setup.sh
```

The optional Maven cache path is specific to this machine. Omit it for a normal dependency cache. Run the script once per backend session, after stopping any earlier backend on port 8080. A different local port can be set with SERVER_PORT. The explicit local profile enables Flyway validation and pending migrations (currently V1–V12), fails on inconsistent history, and disables IAP. The bootstrap transaction creates only its own two fictional offices. Subsequent launches verify the original administrator and memberships and leave existing data, edits and password hashes intact. If an office or admin has been removed or changed, the script stops with a clear message. No cloud profile or cloud secret fetch is required. AI provider and worker are disabled by the launcher.

The script generates a strong fictional account password once in the Git-ignored, mode 600 file `backend/data/local-demo-password`. View it in your terminal when needed:

```sh
cat backend/data/local-demo-password
```

Use `admin@vakeeldesk.test` at login. Choose **Fictional Office A — Cedar Legal** or **Fictional Office B — Maple Legal**. Both have four cases, four clients, five hearings (one completed), four tasks and four notes, plus reference data. The same fictional password also works for `advocate-a@vakeeldesk.test`, `assistant-a@vakeeldesk.test`, `advocate-b@vakeeldesk.test` and `assistant-b@vakeeldesk.test`. Those accounts belong to a single office. These are ordinary tenant roles without platform administrator privileges. The initial V1 placeholder office remains present and is not used by these accounts.

To choose your own initial password, export LOCAL_DEMO_PASSWORD using a private prompt before the first launch. On later launches supply the existing password. A mismatched password never resets an account. If you have changed the administrator password through the existing local password reset flow, supply the updated password in LOCAL_DEMO_PASSWORD rather than regenerating the fixture. The generated password file remains private, and is not required if an explicit password is supplied.

In another terminal, from the repository root:

```sh
cd app
npm ci
EXPO_PUBLIC_API_URL=http://localhost:8080/api/v1 npm run web -- --localhost --port 8081
```

Skip npm ci when dependencies are already installed. Open http://localhost:8081/login. To check the backend before opening the browser, request http://127.0.0.1:8080/api/v1/health/ready. The local malware scanner can remain unconfigured for these case/diary fixtures. Document upload acceptance is a separate scanner requirement.

## Windows local setup

With Java 17 and Maven installed, use PowerShell in the root. The same local profile and bootstrap runner are used. The Windows-specific commands below have not been executed on this Mac.

```powershell
$env:SPRING_PROFILES_ACTIVE = 'local'
$env:LOCAL_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/advocate_local'
$env:LOCAL_DB_USERNAME = 'advocate_local'
$dbCredential = Get-Credential -UserName advocate_local -Message 'Local database password'
$env:LOCAL_DB_PASSWORD = $dbCredential.GetNetworkCredential().Password
$accountCredential = Get-Credential -UserName admin@vakeeldesk.test -Message 'Choose or enter the existing fictional password (12-72 UTF-8 bytes)'
$env:LOCAL_DEMO_PASSWORD = $accountCredential.GetNetworkCredential().Password
$env:APP_LOCAL_BOOTSTRAP_ENABLED = 'true'
$env:APP_AI_WORKER_ENABLED = 'false'
$env:APP_AI_DEVELOPMENT_PROVIDER = 'disabled'
Set-Location backend
mvn.cmd spring-boot:run
```

In another PowerShell terminal:

```powershell
Set-Location app
npm ci
$env:EXPO_PUBLIC_API_URL = 'http://localhost:8080/api/v1'
npm run web -- --localhost --port 8081
```

## Verification

On 2026-12-24 the local public schema was empty before provisioning. Flyway successfully migrated all 12 versions. The real browser at localhost:8081 signed in as the fictional administrator, selected Cedar Legal, displayed its four cases, switched office and displayed only the four Maple Legal cases. API checks confirmed four cases, clients and tasks in each office and denied an Office B case lookup with an Office A token (404). A second script launch validated all 12 migrations with the schema already up to date. See VERIFICATION_LOG.md for evidence.

Spring Boot's [3.5 Flyway startup documentation](https://docs.spring.io/spring-boot/3.5/how-to/data-initialization.html) describes the profile-configured migration mechanism.
