# Initial compliance checkpoint

Baseline commit is 8ea16d0999a1517259f6e015c5826c3543940390. Work continues on codex/specification-compliance. At intake, nine tracked files contained earlier uncommitted changes, query-client.ts was new, and package-lock.json and the macOS alias innoture-advocate were untracked. These changes were preserved and reviewed. No deployment was performed.

## Actual stack and verification limits

The manifests declare Java 17, Spring Boot 3.3.4, JJWT 0.12.6, PostgreSQL, Flyway, Expo 58.1.4, Router 58.1.1, React Native 0.88.2, React 19.3, TypeScript 6, TanStack Query 5 and Zustand 5. The available Node runtime is 26.15.1 and Java runtime is 17.0.21.1. Lockfile/runtime compatibility still needs the full dependency audit. The backend is a modular monolith with office-scoped entity repositories. Cloud Run deployment mounts a Cloud Storage bucket, so the previous claim that cloud uploads necessarily disappear on restart was unsupported. Deployment behavior has not been exercised here.

The app contains case, client, hearing, diary, calendar, task, document and administration screens. Their presence does not establish end-to-end correctness. Frontend type checking and lint pass. Backend compilation now passes using a fresh temporary Maven cache. Test outcomes are recorded in VERIFICATION_LOG.md. AI drafting, summaries, extraction, research and durable processing have not been implemented or verified.

## Confirmed issues and corrections

- ERR-101 arose from an earlier assistant patch that made the download-link issuer public. Authentication and office-scoped lookup are restored. A new authenticated JSON endpoint allows the app to obtain a link before opening it. Signed file access retains the existing 600-second bearer capability behavior. Immediate revocation and document role permissions remain product decisions.
- ERR-102 arose from LocalDatabase automatically retrieving shared cloud credentials. Local startup now requires explicit loopback configuration and rejects remote hosts, alternate database names and URL connection overrides. Production tunnels on the local port remain prohibited operationally.
- The earlier 100-row pagination cap broke existing tests requesting 200 and 500 rows. A 500-row maximum preserves those calls while rejecting invalid bounds. Query performance at this limit remains unmeasured.
- The earlier rule rejecting next-hearing dates before today was introduced without workflow confirmation. It has been removed pending the specification's requested hearing policy. The earliest scheduled future date calculation remains provisional and is not marked verified against office policy.
- The current JwtAuthFilter already checks active account and role against persisted records. The earlier claim that this check was absent was stale. Full lifecycle and in-flight-operation semantics still need tests.

## Architectural and product blockers

No approved AI account, budget, external source permissions, legal templates, languages/OCR policy, document approval/export matrix, retention/deletion policy, or capacity targets are recorded. These are material decisions under section 4. Do not invent them. Existing queries still have repeated per-record lookups. Cache cancellation and response isolation need further work. Database relationship constraints, full permission coverage, upload validation, operational observability, backup restoration and staging isolation remain unverified.

Follow stages 1 through 9 in the specification. Complete isolation and security checks before dependent AI features. Public deployment must preserve existing IAP. No existing Flyway migration was changed.

## Documentation references consulted

- [Expo SDK 58 reference](https://docs.expo.dev/versions/v58.0.0/)
- [React Native 0.88 Linking](https://reactnative.dev/docs/0.88/linking)

The versioned Spring Security documentation request was unavailable through the browsing tool. Existing API usage was retained and checked through compilation and integration tests.
