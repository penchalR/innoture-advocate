# Current checkpoint test sheet

These checks supplement the automated regression suite. Interactive local bootstrap remains incomplete, so browser workflows below are BLOCKED until fictional local accounts are provisioned. Never substitute deployed office accounts.

## Download authorization

- Test name — Office-owned document link issuance.
- What the feature should do — Only an authenticated account in the document's office can request its download link.
- Steps on localhost — In fictional Office A, upload fictional.txt to a fictional case. Request its download-link API through the app. Sign out and request the issuer URL anonymously. Sign in as fictional Office B and request that same issuer URL.
- Expected result — Office A receives the exact file. Anonymous issuance returns 401. Office B receives 404 without metadata.
- Possible failure — Anonymous issuance or cross-office access.
- Safe reproduction — Use DocumentAuthorizationTest, which provisions two fictional offices and a document inside a disposable database.
- Information to collect — HTTP status, request path without signature values, test report and app error text.
- Pass/fail — API regression PASS. Browser, iOS and Android manual runs NOT RUN.

## Unsafe local configuration

- Test name — Refuse implicit shared database access.
- What the feature should do — Fail before connecting when local configuration is missing or points to a remote host.
- Steps on localhost — Start the backend without LOCAL_DB variables. Then repeat with LOCAL_DB_URL=jdbc:postgresql://invalid.example:5432/advocate_local and fictional credentials.
- Expected result — Actionable missing-variable or local-URL error. No gcloud process or remote database connection.
- Possible failure — Startup silently chooses shared credentials.
- Safe reproduction — Run LocalDatabaseTest first. It validates configuration without opening database connections.
- Information to collect — Error class and safe configuration message, never passwords.
- Pass/fail — Validation unit tests PASS. Full local interactive startup NOT RUN.

## Pagination bounds

- Test name — Reject invalid pages while preserving existing consumers.
- What the feature should do — Accept sizes 1 through 500 and reject invalid bounds.
- Steps on localhost — Authenticate to a fictional office and request /api/v1/cases?size=500, then size=501, size=0 and page=-1.
- Expected result — 200 for size 500, 400 for each invalid request.
- Possible failure — Unbounded requests or breaking existing valid requests.
- Safe reproduction — PaginationValidationTest runs these cases against disposable fixtures.
- Information to collect — Response code, response body and test report.
- Pass/fail — API regression PASS. Manual browser run NOT RUN.

The complete 18-workflow manual guide in specification section 25 remains outstanding. AI workflows must not be represented as working before approved integrations and synthetic-data evaluations exist.
