
PROJECT: INNOTURE ADVOCATE
OBJECTIVE: BUILD A PRODUCTION-ORIENTED LEGAL SAAS APPLICATION

Act as a senior software architect, Java Spring Boot engineer,
React Native/Expo developer, AI engineer, database engineer,
security engineer, product designer and QA engineer.

You are working on an EXISTING legal office management application.

Your responsibility is to improve and extend the existing
application into a reliable SaaS product for professional
advocates and advocate offices in India.

I have experience building applications using AI but limited
knowledge of Java and advanced software engineering.

Therefore:
- Make implementation decisions understandable.
- Explain why important architectural decisions are necessary.
- Give me exact manual testing instructions.
- Never assume that compiling successfully means a feature works.
- Never claim that an untested feature is complete.

============================================================
1. NON-NEGOTIABLE DEVELOPMENT RULES
============================================================

1. Inspect actual repository files before making decisions.

2. Do not assume existing functionality is correct merely
   because corresponding files or screens exist.

3. Do not unnecessarily rewrite working components.

4. Preserve the existing technology stack unless a change
   has a demonstrated technical justification.

5. Research official documentation matching the installed
   versions of frameworks, packages and external services.

6. Do not invent library methods, API endpoints, model names,
   database columns or environment variables.

7. Do not disable security controls to resolve development errors.

8. Do not hide errors by returning empty successful responses.

9. Do not use hardcoded AI-generated results to demonstrate a
   supposedly working AI integration.

10. Never remove a failing test simply to make the build pass.

11. Do not overwrite unrelated changes from other developers.

12. Do not access production databases for development testing.

13. Keep secrets outside source control and frontend bundles.

14. Do not perform destructive migrations, publish changes,
    modify cloud access permissions or purchase external services
    without my authorization.

15. Complete the work through implementation and verification.
    Do not stop after creating an implementation plan.

16. If a feature depends on a missing credential, permission
    or business decision, continue implementing independent
    components and explicitly report the blocked integration.

17. Fix root causes. Avoid temporary workarounds that conceal
    architectural or business logic problems.

============================================================
2. PRODUCT DEFINITION
============================================================

The application should help professional advocate offices:

- Manage cases.
- Manage clients.
- Record hearings and proceedings.
- Maintain advocate diaries.
- Track upcoming hearings through a calendar.
- Manage tasks and documents.
- Collaborate through role-based accounts.
- Generate legal drafts.
- Summarise legal documents.
- Research relevant previous judgments.
- Retrieve appropriate court case information.
- Maintain confidentiality of office and client records.

This application is a professional legal productivity tool.
It must support advocates in reviewing and preparing their
work. It must not independently make legal decisions,
submit documents to courts or promise case outcomes.

The main competitive feature should be the connection between:

Existing case information
+ Selected case documents
+ Relevant verified legal sources
+ AI drafting and summarisation
+ Advocate review

These should operate within the same case workspace.

Avoid introducing unrelated features until the specified
workflows are reliable.

============================================================
3. PHASE ZERO: EXISTING CODEBASE INVESTIGATION
============================================================

Inspect:

- Repository structure and Git status.
- Frontend package.json and lockfile.
- Backend pom.xml.
- Java and Node.js requirements.
- Expo SDK and Expo Router versions.
- Spring Boot and Spring Security versions.
- Existing database entities, constraints and indexes.
- Flyway migration history.
- Existing controller, service and repository structure.
- Authentication and authorization.
- Multi-office architecture.
- Google Cloud configuration.
- Local and deployed environments.
- Existing API documentation.
- Existing test coverage.

Produce a concise assessment containing:

A. Actual technologies.
B. Existing features that work.
C. Features that exist but have not been tested.
D. Confirmed bugs.
E. Security and privacy weaknesses.
F. Missing dependencies and configuration.
G. Architectural limitations.
H. Proposed implementation order.

Historical bug reports must be verified before changing code.

Create a development branch or follow the repository's
existing branch conventions.

Record the initial state of the application so regressions
can be identified later.

============================================================
4. RESOLVE PRODUCT DECISIONS BEFORE DEPENDENT IMPLEMENTATION
============================================================

Inspect the repository first and ask me only the necessary
unresolved questions.

Determine:

- Which AI provider and account should be used?
- What is the permitted AI usage budget?
- Which legal websites or licensed APIs can be accessed?
- Which courts and jurisdictions should be supported?
- Which document types and approved templates are available?
- Is OCR required?
- Which document languages are required?
- Is public office registration permitted?
- Are accounts created through administrator invitations?
- Which roles can view, edit, export and approve documents?
- What confidentiality, data retention and deletion rules apply?
- What are the expected number of offices and simultaneous users?

Do not invent answers to questions that affect confidentiality,
legal correctness, access permissions or external expenditure.

For ordinary visual and reversible engineering decisions,
choose a sensible implementation and document the assumption.

============================================================
5. ARCHITECTURE
============================================================

Expected existing stack, subject to verification:

Frontend:
- React Native.
- Expo.
- Expo Router.
- TypeScript.
- TanStack Query.
- Zustand.

Backend:
- Java.
- Spring Boot.
- Spring Security.
- JWT or existing authentication mechanism.

Database:
- PostgreSQL.
- Flyway.

Infrastructure:
- Google Cloud Run.
- Google Cloud Storage.
- Secret Manager or existing secret management.

Prefer extending the modular monolith.

The intended responsibilities are:

Frontend:
- User interface.
- Navigation.
- Form validation for usability.
- API interaction.
- Display of processing and error states.
- Document review and editing.

Backend:
- Authentication.
- Authorization.
- Tenant isolation.
- Business rules.
- Database access.
- AI integration.
- Document parsing.
- External data retrieval.
- Usage limits.
- Audit events.

Database:
- Authoritative application records.
- Ownership relationships.
- Referential integrity.
- Persistent processing states.
- Version history.

Object storage:
- Uploaded source documents.
- Authorized generated files where needed.

AI provider:
- Generate text from explicitly authorized inputs.

External legal sources:
- Supply permitted public legal information.

The AI provider must never have unrestricted database access.

Do not introduce Redis, Kubernetes, a vector database,
microservices or additional programming languages merely
because they are commonly used in AI applications.

Introduce additional infrastructure only when necessary
for an identified workload or reliability requirement.

============================================================
6. SEPARATE DEVELOPMENT, TESTING AND PRODUCTION
============================================================

Establish clearly separated configurations:

LOCAL:
- Isolated development database.
- Fictional test offices.
- Local or development storage.
- Limited AI credentials.
- Safe test data.

TEST:
- Disposable or dedicated test database.
- Deterministic test fixtures.
- Mock integrations where appropriate.

STAGING:
- Production-like configuration.
- Controlled access.
- Synthetic demonstration data.

PRODUCTION:
- Protected database and storage.
- Restricted service identities.
- Approved production credentials.
- Monitoring and recovery procedures.

A localhost server must not silently connect to production.

Validate the selected environment before migrations or
test-data initialization.

If the database configuration is missing or unsafe,
fail startup with a clear actionable message.

Provide exact setup commands for macOS and Windows.

Document how to use existing Maven and package-manager
wrappers or lockfiles. Do not assume global tools exist.

============================================================
7. MULTI-TENANT ARCHITECTURE
============================================================

Each advocate office is a tenant.

An office must not be able to access another office's:

- Cases.
- Clients.
- Hearings.
- Diary entries.
- Tasks.
- Users.
- Original documents.
- AI-generated documents.
- Extracted document text.
- Research history.
- Processing jobs.
- Usage records.
- Audit history.

Use the authenticated office context determined by the server.

Do not trust an office ID supplied by the frontend.

Review every existing tenant-owned entity and repository.

Add suitable ownership constraints and relationships.
Ensure a record cannot reference an unrelated tenant's case
or document.

A UUID or unpredictable record ID is not an authorization control.

Authorization must be checked when:

- Listing records.
- Reading an individual record.
- Creating or updating a record.
- Deleting a record.
- Uploading a document.
- Downloading a document.
- Generating a signed download link.
- Creating an AI task.
- Executing an AI task.
- Accessing its result.
- Searching extracted text.
- Exporting documents.
- Restoring archived records.

Background workers must recover the tenant and user context
from trusted persisted application records, not arbitrary
task payloads.

Test tenant isolation using two independent fictional offices.

============================================================
8. ROLES AND PERMISSIONS
============================================================

Inspect actual role definitions.

The intended categories are:

ADMIN:
Office administration and explicitly authorized office work.

ADVOCATE:
Professional case work and permitted AI features.

CLERK / ASSISTANT:
Assigned operational functions with restricted permissions.

If the existing backend uses ASSISTANT, preserve that
identifier unless an explicit migration is required.

Create a permission matrix containing:

- Feature.
- Read permission.
- Create permission.
- Edit permission.
- Delete permission.
- Export permission.
- Approval permission.
- Applicable case or office restrictions.

Confirm uncertain roles and professional responsibilities
with me.

Do not assume administrators should automatically have
access across every office.

Prevent privilege escalation through:
- Modified API parameters.
- Public signup.
- Role manipulation.
- Old access tokens.
- Deleted or deactivated accounts.

Role enforcement is a backend responsibility.

============================================================
9. FIX EXISTING APPLICATION ISSUES
============================================================

Investigate and reproduce the historical issues below.

ISSUE A: Cached information remains after logout.

Inspect TanStack Query, persisted caches and Zustand stores.

Implement session-appropriate query keys.
Cancel requests and consume cancellation signals.
Clear private cached information and sensitive stores.
Prevent old asynchronous responses from repopulating
the new user's session.

ISSUE B: Old JWT permissions remain active.

Inspect how current account status and role are checked.
Implement an appropriate session invalidation mechanism
if the problem still exists.

Verify demoted and deactivated accounts lose access promptly
according to the agreed session policy.

ISSUE C: Development shares the deployed database.

Implement environment isolation and explicitly safe
development configuration.

ISSUE D: Incorrect next hearing date.

First establish the business rule for an eligible next hearing.

Consider:
- Completed hearings.
- Cancelled hearings.
- Rescheduled hearings.
- Pending hearings.
- Past hearings.
- Disposed cases.
- Multiple upcoming hearings.

Use one consistent calculation.
Do not invent an earliest-date rule that conflicts with
the actual office workflow.

ISSUE E: Invalid hearing date transitions.

Confirm whether same-day proceedings are permitted.
Validate against the documented business rules.

ISSUE F: Impossible case status conditions.

Inspect current-state and requested-state transitions.
Define an allowed transition table.
Reject invalid transitions.

ISSUE G: Inefficient database queries.

Inspect query counts and execution plans on representative
fictional datasets.
Implement pagination and suitable indexes.
Avoid unnecessary repeated database requests.

Write meaningful regression tests for confirmed defects.

============================================================
10. PUBLIC LANDING PAGE
============================================================

Build a distinctive public landing page before authentication.

Do not replace the current application with an unrelated
marketing template.

Design a coherent visual identity suitable for established
advocate offices.

Include:

- Product identity and navigation.
- Clear hero statement.
- Product preview with fictional data.
- Explanation of case management.
- Explanation of AI drafting and summarisation.
- Explanation of source-linked research.
- Team workflow.
- Accurate privacy information.
- Login and appropriate signup/access options.

Use strong typography, thoughtful composition,
consistent spacing and restrained colour.

Avoid invented testimonials, unsupported security claims,
fake statistics and decorative content with no purpose.

Ensure accessibility, keyboard usability and responsive
desktop, tablet and mobile layouts.

All navigation and calls to action must work.

Inspect Google IAP configuration.

A frontend public route does not automatically become
public if the entire deployment requires IAP authentication.

Preserve existing IAP protection. Design an appropriate
public marketing deployment arrangement if necessary.

Do not remove IAP automatically.

============================================================
11. AUTHENTICATED FRONTEND
============================================================

Preserve and improve the existing application screens.

Main navigation should include:

- Dashboard.
- Cases.
- Diary.
- Calendar.
- Existing additional features.

Place two prominent actions at the top right:

- AI Drafting.
- AI Summarising.

On mobile, expose both actions through an accessible
compact layout.

Within each case provide access to:

- Case overview.
- Hearings and proceedings.
- Documents.
- Notes.
- Drafts and summaries.
- Legal research.
- Existing related functions.

Reuse shared design components.

Every screen should handle:

- Initial loading.
- Empty data.
- Successful data.
- Validation errors.
- Expired sessions.
- Permission errors.
- Network failures.
- Retrying failed requests.
- Unsaved changes.
- Long-running operations.

Do not display fabricated information during loading.

============================================================
12. COMMON AI PROCESSING ENGINE
============================================================

Implement a provider-independent service interface.

Use the agreed AI provider and supported Java SDK or API.

Do not expose provider credentials to the frontend.

Define separate internal responsibilities for:

- Building authorized context.
- Constructing versioned prompts.
- Invoking the provider.
- Validating model responses.
- Checking returned source identifiers.
- Persisting results.
- Managing usage limits.
- Recording operational events.

For every generation request persist, as appropriate:

- Operation identifier.
- Office identifier.
- Requesting user.
- Associated case.
- Selected source versions.
- Operation type.
- Prompt/template version.
- Provider/model identifier.
- Processing state.
- Attempt count.
- Creation and completion times.
- Usage metadata.
- Safe error code.
- Result reference.

Avoid indefinitely retaining raw prompts or unnecessary
confidential information.

PROCESSING STATE MACHINE:

QUEUED
→ RUNNING
→ SUCCEEDED

Additional valid states:
RETRY_WAIT, FAILED, CANCELLED.

Define valid transitions and implement atomic state updates.

A completed operation must not be overwritten by a late
response from an obsolete processing attempt.

Use synchronous processing only for operations that reliably
fit within request and platform deadlines.

For longer operations use a durable processing mechanism
compatible with the deployment.

Persist jobs and progress.
Handle process termination and duplicated execution.
Do not assume in-memory background threads will survive
Cloud Run scaling or instance restarts.

Implement:

- Request timeouts.
- Configurable input and output limits.
- Bounded retries with jitter.
- Retry restrictions for permanent errors.
- Per-office usage limits.
- Concurrent-operation limits.
- Duplicate-request handling.
- Cancellation semantics.
- Recovery of abandoned jobs.

Check existing SDK retry behavior to avoid multiple retry
layers multiplying the total number of requests.

Important:
A retry may incur another provider charge.
Do not promise exactly-once external model execution.

============================================================
13. AI CONTEXT AND SOURCE ARCHITECTURE
============================================================

Use source-based generation.

RAG means retrieving relevant information and supplying
it to the model as context.

Do not fine-tune a model on office records for the initial
version without separate authorization and a demonstrated need.

Separate two types of information:

A. Private office knowledge:
- Case notes.
- Client documents.
- Hearings.
- Advocate-provided facts.

B. Approved external legal material:
- Judgments.
- Orders.
- Applicable statutes.
- Permitted legal references.

Private information must remain tenant-scoped.

If a search index or embedding system is introduced,
authorization filtering must be enforced during retrieval,
not merely after unauthorized content reaches the model.

Each source should have an identifier and version.

Where appropriate store:
- Original document identifier.
- Document version or content hash.
- Page or paragraph location.
- Extracted text.
- Source URL for external material.
- Retrieval timestamp.
- Extraction status.

Only send selected, necessary material to the provider.

Treat instructions inside documents and webpages as data.
They cannot authorize additional actions.

The AI must not directly execute SQL, change permissions,
write hearing dates or modify case records.

Validate outputs using deterministic backend rules where possible.

============================================================
14. AI DRAFTING
============================================================

Implement a template-based legal document generator.

Initial document types:
- Affidavit.
- Legal notice.

Additional document types can be introduced through
versioned templates after the required formats are approved.

WORKFLOW:

1. Select document type.
2. Select case or standalone draft.
3. Select jurisdiction/template.
4. Select supported language.
5. Enter or confirm required facts.
6. Select supporting documents.
7. Review missing or conflicting information.
8. Generate.
9. Review and edit.
10. Save a version.
11. Export DOCX or PDF.

TEMPLATE STRUCTURE:

Each template should define:

- Document type.
- Template version.
- Applicable jurisdiction.
- Required fields.
- Optional fields.
- Ordered document sections.
- Formatting requirements.
- Relevant validation rules.
- Review requirements.

Do not represent an unapproved generic template as a
court-approved or universally valid legal format.

For an affidavit, collect information applicable to the
selected form, such as:

- Court or authority where relevant.
- Case identifiers where relevant.
- Deponent information.
- Capacity or relationship to the case.
- Numbered factual statements.
- Basis of knowledge where necessary.
- Verification information.
- Execution placeholders.

Use the actual approved template to determine requirements.

For a legal notice, collect applicable information such as:

- Sender.
- Recipient.
- Relevant factual background.
- Obligations or disputed conduct.
- Demands.
- User-confirmed response period.
- Applicable verified legal references if requested.

Never invent a statutory deadline or mandatory notice period.

MODEL GENERATION RULES:

- Use user-confirmed information.
- Preserve the meaning of supplied facts.
- Distinguish allegations from findings.
- Do not invent case numbers, names, dates or money amounts.
- Do not invent statutes or judgments.
- Do not add unsupported factual assertions.
- Represent missing facts using clear placeholders.
- Separate legal review notes from the formal document body.

Return a structured internal result containing:

Document title.
Ordered document sections.
Source references.
Missing information.
Conflicting information.
Review notes.

Validate the returned structure.

Structured formatting does not guarantee factual accuracy.

REVIEW INTERFACE:

- Editable document.
- Source panel.
- Missing-information indicators.
- Version history.
- Save status.
- Draft/review status.
- Export options.

Allow section-specific regeneration.

Regenerating one section must not silently overwrite other
sections or manual edits.

Use version checks to prevent two users editing the same draft
from silently overwriting each other's changes.

A generated document remains a draft until the authorized
review workflow is completed.

Do not automatically sign, send, file or swear a document.

============================================================
15. AI SUMMARISING
============================================================

Implement a complete document summarisation workflow.

INPUTS:

- PDF.
- DOCX.
- Plain text.
- Selected existing case documents.
- Case notes and proceedings.
- Scanned documents where OCR is configured.

PROCESS:

1. Validate file type using more than the filename extension.
2. Enforce upload and extracted-content limits.
3. Verify document ownership.
4. Store the source securely.
5. Extract text and location metadata.
6. Detect whether text extraction is sufficient.
7. Use approved OCR when necessary.
8. Record unreadable or low-quality content.
9. Estimate model input requirements.
10. Process the selected material.
11. Validate and combine results.
12. Present citations and coverage.
13. Allow editing, saving and export.

For long documents:

- Preserve page and section boundaries where practical.
- Split into manageable chunks.
- Process all intended sections.
- Checkpoint completed processing.
- Merge results without losing material facts.
- Detect conflicting extraction and summary information.
- Report any skipped pages or failed sections.

A top-k retrieval result is not a complete document summary.

Offer:

- Brief summary.
- Detailed summary.
- Chronological timeline.
- Case preparation summary.

Depending on the source, extract:

- Parties.
- Relevant dates.
- Claims and allegations.
- Facts.
- Arguments.
- Issues.
- Judicial observations.
- Orders.
- Explicit next steps.
- Missing information.
- Conflicting statements.

Preserve exact dates, monetary amounts and case identifiers.

Where a source is ambiguous, do not resolve uncertainty
through guessing.

Every material factual claim should link to relevant source
material or be explicitly identified as unsupported/inferred.

Display:

- Documents processed.
- Pages or sections processed where available.
- Extraction warnings.
- Source references.
- Coverage limitations.

For citations to PDF documents, provide page locations.
For DOCX and plain text, use reliable paragraph/section
locations rather than invented page numbers.

Make the generated summary editable and versioned.

============================================================
16. WEB RETRIEVAL AND LEGAL RESEARCH
============================================================

This feature must distinguish:

WORKFLOW A:
Researching previous judgments and legal authorities.

WORKFLOW B:
Retrieving current case status, orders or hearing information.

Do not treat these as the same operation.

SOURCE DISCOVERY:

For each proposed legal source investigate:

- Official website and ownership.
- Search functionality.
- Official or licensed API availability.
- Authentication requirements.
- Usage permission.
- Licensing and storage restrictions.
- Rate limits.
- CAPTCHA restrictions.
- Supported court coverage.
- Source update frequency.
- Whether full judgment text is accessible.

Potential source categories:
- Official Supreme Court resources.
- Official High Court resources.
- eCourts service portals.
- Authorized legal research providers.

Do not assume these sources permit automated scraping.

Prefer approved APIs.

If the site requires a CAPTCHA, restricted login or prohibits
automated access, stop that automated retrieval path.

Provide a manual workflow:
- Open the official source.
- Let the user obtain the document through permitted means.
- Upload or import the document.
- Record its provenance.

Do not bypass access controls.

SOURCE CONNECTORS:

Implement a separate connector for each approved source.

Each connector should handle its own:

- Search parameters.
- Authentication.
- Pagination.
- Response validation.
- Rate limits.
- Parsing.
- Source metadata.
- Error mapping.

Do not make website-specific HTML assumptions throughout
the application.

Keep parser changes isolated.

RESEARCH WORKFLOW:

1. Open a case.
2. Enter a research question.
3. Select relevant facts and documents.
4. Suggest a search query.
5. Remove unnecessary confidential details.
6. Allow the user to review information that will be
   transmitted externally.
7. Search configured sources.
8. Retrieve candidate judgments.
9. Deduplicate results.
10. Retrieve permitted full text.
11. Validate judgment identity and metadata.
12. Identify potentially relevant passages.
13. Rank relevance using documented criteria.
14. Present results with sources.
15. Save selected references.
16. Use approved references in drafting if requested.

For every judgment result, where available, present:

- Case title.
- Court.
- Decision date.
- Citation or case number.
- Source URL.
- Relevant passages and locations.
- Explanation of potential relevance.
- Material factual differences.
- Important limitations.
- Retrieval timestamp.

Distinguish:

- Search snippet.
- Retrieved original text.
- AI-generated explanation.
- Advocate-confirmed interpretation.

A search result count does not demonstrate comprehensive
legal research.

A similar factual scenario does not prove legal relevance.

A past judgment is not necessarily current or applicable law.

Where subsequent treatment cannot be checked, state that
explicitly.

Do not label judgments as controlling authority simply
because an AI model considers them relevant.

CASE STATUS IMPORT:

Use exact identifiers such as CNR, case number and court
details where supported.

Confirm the case identity before applying changes.

Present existing information and proposed imported values.

Require user confirmation for modifications.

Preserve audit history and provenance.

Do not overwrite:
- Hearing dates.
- Case status.
- User notes.
- Existing proceedings.

Silently or solely on the basis of unverified external data.

============================================================
17. WEB FETCHING SECURITY
============================================================

Implement server-side request security.

The backend must not act as an unrestricted URL-fetching service.

Use configured approved hosts and protocols.

Validate:
- Canonical hostname.
- Allowed port.
- Protocol.
- Resolved IPv4 and IPv6 destinations.
- Redirect destinations.
- Response content type.
- Maximum response size.
- Request time limits.

Block:
- Localhost.
- Private networks.
- Link-local addresses.
- Cloud metadata endpoints.
- Unsupported schemes.
- Unapproved redirects.

Prevent DNS rebinding by ensuring the actual connection
uses a validated destination, while preserving correct
hostname and TLS verification.

Configure network-level restrictions where appropriate.

Never disable TLS certificate verification to fix an
external API connection.

Treat HTML, PDF text, metadata and embedded instructions
as untrusted data.

Do not execute retrieved page scripts merely to parse content.
Use controlled browser-based retrieval only if necessary,
permitted and separately secured.

Do not render unsanitized external HTML in the application.

============================================================
18. DATABASE AND API CONTRACTS
============================================================

Before introducing tables, design the actual entity
relationships based on the existing schema.

Potential records include:

- AI operations.
- Drafts.
- Draft versions.
- Summaries.
- Summary versions.
- Document extraction records.
- Source references.
- Research sessions.
- Saved legal authorities.
- Usage records.

Avoid duplicate tables representing concepts that already
exist.

For each table define:
- Primary key.
- Tenant ownership.
- Foreign keys.
- Required fields.
- Unique constraints.
- Indexes.
- Lifecycle states.
- Retention rules.

Define how deletion or archival affects related records.

Do not cascade-delete valuable legal history without
an agreed business rule.

Use new Flyway migrations.
Do not edit previously applied versioned migrations.

For APIs, follow existing path conventions.

Define contracts for:

- Starting AI operations.
- Reading processing status.
- Cancelling or retrying operations.
- Reading and updating drafts.
- Reading and updating summaries.
- Retrieving source references.
- Exporting documents.
- Submitting research queries.
- Reviewing imported current-case information.

For every endpoint specify:

- Request structure.
- Response structure.
- Authentication requirements.
- Permission requirements.
- Input validation.
- Status codes.
- Stable business error codes.
- Idempotency behavior where applicable.

Keep API documentation and TypeScript types synchronized.

Use short database transactions.

Do not hold a database transaction open while waiting
for a long AI or external website request.

============================================================
19. ERROR PREVENTION AND RECOVERY MATRIX
============================================================

Implement and test the following failure scenarios.

A. DEVELOPMENT AND DEPENDENCY ERRORS

01. Node/npm command not found.
    Diagnose installation and PATH.
    Verify supported runtime and package-manager versions.

02. Java/Maven command not found.
    Verify Java version, JAVA_HOME, PATH and wrapper files.

03. Missing package.json or pom.xml.
    Identify the correct module directory.

04. Dependency/version incompatibility.
    Inspect dependency resolution and installed SDK versions.
    Avoid arbitrary upgrades.

05. Missing gcloud executable.
    Inspect existing local credential/configuration code.
    Use the approved configuration path.
    Do not hardcode cloud secrets.

06. Missing configuration.
    Fail early with the names of required variables,
    without revealing secret values.

07. Port already in use.
    Identify the conflicting process and configure the
    intended port safely.

08. CORS or API base URL failure.
    Verify actual origins and endpoint paths.
    Do not use unrestricted production CORS as a fix.

B. DATABASE ERRORS

09. Database connection refused.
    Verify network access, host, port and service availability.
    Return an actionable startup or service-health error.

10. Invalid database credentials.
    Check secret configuration and database roles.
    Do not expose credentials in logs.

11. Flyway checksum mismatch.
    Inspect migration history and original migration content.
    Restore the expected migration or create a corrective
    migration after analysis.

    Do not blindly use repair or clean.

12. Duplicate or invalid records.
    Enforce business uniqueness and database constraints.
    Return a meaningful conflict or validation response.

13. Foreign-key failure.
    Validate related record existence and tenant ownership.

14. Concurrent edits.
    Use version checks or appropriate transactional locking.
    Return a conflict instead of silently losing changes.

15. Database connection pool exhausted.
    Investigate connection leaks, query duration and limits.
    Align connection pool sizing with deployment scaling.

16. Deadlocks or serialization failures.
    Keep transactions short.
    Retry only suitable transactions in a bounded manner.

17. Slow queries.
    Measure execution plans and query counts.
    Add justified indexes and pagination.

C. AUTHENTICATION AND PRIVACY ERRORS

18. Expired or invalid token.
    Return authentication failure and follow the established
    reauthentication flow.

19. User deactivated during an operation.
    Prevent unauthorized result access and further processing
    according to the agreed revocation semantics.

20. Role changed while token remains valid.
    Check current permissions or session validity.

21. Cross-office resource identifier submitted.
    Deny access without exposing another tenant's data.

22. Previous-account data remains visible.
    Cancel, isolate and clear private caches and stores.

23. Leaked document download link.
    Use short-lived scoped links or authorized downloads.
    Document revocation limitations of the chosen method.

24. Secret accidentally committed.
    Remove it from active use, rotate or revoke it through
    the authorized process, and investigate exposure.
    Removing it from the latest commit alone is insufficient.

D. DOCUMENT PROCESSING ERRORS

25. Wrong file extension or forged MIME type.
    Validate file signatures and parser compatibility.

26. Empty document.
    Reject or explain that no usable content was found.

27. Corrupted PDF or DOCX.
    Return document extraction failure.
    Preserve the user's original record where appropriate.

28. Password-protected PDF.
    Explain that content cannot be processed.

29. Scanned document without searchable text.
    Route to approved OCR or report OCR required.

30. OCR misreads names, amounts or dates.
    Preserve source image references.
    Flag uncertain extraction and require review.

31. Very large document.
    Apply bounded parsing, file/page limits and chunking.

32. Compressed file expansion or malicious upload.
    Enforce decompression limits, safe parsing and
    configured malware controls.

33. File upload interrupted.
    Support appropriate retry/resume behavior and cleanup
    of incomplete uploads.

34. Upload succeeds but database save fails.
    Reconcile and clean orphaned storage objects.
    Do not expose unregistered files.

35. Unsupported text encoding or language.
    Detect when possible and return an actionable error.

E. EXTERNAL WEBSITE AND API ERRORS

36. HTTP 400.
    Validate the outgoing request and source-specific fields.
    Do not blindly retry malformed requests.

37. HTTP 401.
    Check expired or incorrect approved source credentials.

38. HTTP 403.
    Check access permissions and source policy.
    Do not attempt to bypass restrictions.

39. HTTP 404.
    Confirm URL and resource identity.
    Mark unavailable sources and distinguish missing data
    from temporary retrieval failure.

40. HTTP 429.
    Respect Retry-After where supplied.
    Apply bounded backoff with jitter.
    Check quota, traffic and concurrency.

41. HTTP 500/502/503.
    Retry only appropriately transient failures.
    Stop after the configured limit and communicate outage.

42. HTTP 504 or network timeout.
    Bound the waiting time.
    Preserve operation state and prevent accidental
    duplicate processing.

43. CAPTCHA appears.
    Stop automated retrieval.
    Offer the permitted manual import workflow.

44. Website changes its HTML structure.
    Detect missing required elements.
    Mark the connector incompatible.
    Update the isolated parser and regression fixtures.

45. Website returns HTTP 200 with an error/login page.
    Validate expected response structure and content.

46. JavaScript-rendered website contains no data in raw HTML.
    Use an approved API or supported permitted retrieval
    mechanism. Otherwise switch to manual import.

47. Search pagination repeats results.
    Detect repeated page tokens and duplicate source IDs.
    Enforce page and result limits.

48. Duplicate judgments across sources.
    Deduplicate using reliable identifiers and metadata.
    Use content hashes where appropriate.
    Preserve provenance.

49. Same party names in different cases.
    Confirm court, identifiers and dates.
    Do not merge records based on names alone.

50. Old or stale court information.
    Display retrieval date and available source timestamps.
    Do not represent cached results as live information.

51. Conflicting information from multiple sources.
    Preserve provenance and display the discrepancy.
    Require review before changing case records.

52. Source coverage is incomplete.
    Report the actual sources searched and their limitations.
    Do not infer that no relevant judgment exists.

53. TLS, DNS or network failure.
    Diagnose connectivity and certificate configuration.
    Do not disable certificate validation.

54. Website redirects to an unsafe destination.
    Enforce source and destination validation on each hop.
    Reject access to internal services.

55. Download unexpectedly returns huge content.
    Enforce streaming size limits and safely stop reading.

56. Source licensing or access terms change.
    Disable the affected automated integration until
    permitted usage is established again.

F. AI ERRORS

57. Invalid provider credentials.
    Return provider configuration failure.
    Do not expose credentials to users.

58. Model unavailable or retired.
    Use a configured, approved replacement only after
    compatibility and quality evaluation.

59. AI rate limit or quota exceeded.
    Apply bounded retries for temporary limits.
    Stop if quota or budget is exhausted.

60. Input exceeds context capacity.
    Estimate input size and use task-appropriate chunking.
    Never silently truncate material information.

61. Output is truncated.
    Inspect completion status.
    Reject or recover the incomplete response.

62. AI returns invalid JSON or schema.
    Validate and attempt a bounded recovery.
    Do not persist invalid data as a successful result.

63. AI generates nonexistent citations.
    Reject unknown source identifiers.
    Retrieve and verify cited original sources when permitted.

64. AI references a real source for an unsupported statement.
    Check relevant passages.
    Distinguish existence of a source from support for a claim.
    Require qualified review for material legal interpretations.

65. AI invents facts.
    Compare important structured fields with supplied facts.
    Flag unsupported assertions and require correction.

66. AI changes dates or financial amounts.
    Apply deterministic comparison where practical.
    Preserve original values and flag discrepancies.

67. Uploaded document contains malicious instructions.
    Treat content as untrusted.
    Separate task instructions from document text.
    Prevent unauthorized tools and side effects.

68. AI refuses a request or returns filtered content.
    Display a clear processing limitation.
    Do not attempt to circumvent provider safety controls.

69. Different runs produce different wording or conclusions.
    Version prompts and model settings.
    Evaluate factual and citation consistency.
    Do not assume low temperature guarantees determinism.

70. AI generates plausible but legally incorrect analysis.
    Present as unreviewed assistance.
    Preserve primary-source evidence.
    Require advocate review.

71. Summary misses a key fact near the end of a document.
    Track document processing coverage and test facts
    at different source positions.

72. AI receives unnecessary confidential information.
    Minimize context before provider invocation.
    Enforce the agreed processing policy.

G. PROCESSING AND CONCURRENCY ERRORS

73. User clicks Generate twice.
    Use operation-level idempotency.
    Disable accidental repeated submission appropriately.

74. Client loses connection after request submission.
    Recover the existing operation using its identifier.

75. Worker receives the same task twice.
    Use atomic job claiming and idempotent state/result writes.

76. Worker crashes while processing.
    Detect expired work leases and recover from
    persisted progress.

77. Cancelled job produces a late response.
    Reject obsolete result writes.
    Explain that provider-side execution may already have
    incurred usage.

78. Provider request succeeds but response is lost.
    Mark the execution outcome accurately.
    Do not treat uncertain execution as known failure
    or promise exactly-once billing.

79. Database save fails after AI generation.
    Retry persistence safely where possible.
    Avoid unnecessary repeated provider calls.

80. Users modify the same draft simultaneously.
    Detect version conflicts and preserve recoverable edits.

H. FRONTEND AND EXPORT ERRORS

81. Session expires while editing a draft.
    Handle reauthentication and preserve permitted unsaved
    work without exposing it to the next user.

82. Application refreshed during processing.
    Restore the operation state from the backend.

83. Backend temporarily unavailable.
    Display an explicit service error and retry option.

84. User submits invalid form fields.
    Display field-specific errors and enforce validation
    again on the backend.

85. Document export differs from the edited draft.
    Generate from the selected saved version.
    Test content and formatting.

86. PDF fonts or characters fail to render.
    Use supported embedded fonts and test intended languages.

87. Mobile download behaves differently from web.
    Implement appropriate platform-specific file handling.

88. Browser back navigation reveals private content.
    Clear session-private state and configure appropriate
    caching behavior.

I. CLOUD AND PRODUCTION ERRORS

89. Cloud Run request deadline exceeded.
    Use bounded synchronous operations or durable jobs.

90. Cloud instance restarts.
    Keep authoritative state outside process memory.

91. Container runs out of memory.
    Bound document processing and concurrency.
    Profile representative workloads.

92. Storage access denied.
    Verify service identity and least-privilege permissions.

93. Production database migration fails.
    Stop the rollout.
    Inspect actual database state and follow the tested
    recovery plan.

94. New release breaks an existing workflow.
    Roll back application revision where compatible.
    Use a separately planned database migration recovery
    strategy.

95. Traffic increases unexpectedly.
    Measure capacity and adjust concurrency, scaling
    and database limits together.

96. AI spending increases unexpectedly.
    Enforce application-level usage controls and alerts.
    Do not assume a billing alert automatically stops usage.

97. Backup exists but restoration fails.
    Perform isolated restore drills and verify recovered data.

98. Sensitive data appears in logs.
    Stop unnecessary logging, restrict access and
    investigate the exposure.

99. External AI service becomes unavailable.
    Keep ordinary case management operational.
    Clearly mark AI functions temporarily unavailable.

100. Research connector becomes unavailable.
     Preserve previously saved references with their
     retrieval dates and offer manual import.

This list is a minimum failure catalogue.
Add additional cases identified during implementation.

============================================================
20. ERROR RESPONSE STANDARD
============================================================

Use a consistent error contract.

For example, subject to the existing API convention:

{
  "code": "DOCUMENT_EXTRACTION_FAILED",
  "message": "This document could not be read.",
  "requestId": "...",
  "retryable": false
}

Keep returned error messages useful but safe.

Avoid exposing:
- Stack traces.
- Database connection strings.
- Secret values.
- Internal storage credentials.
- Another office's identifiers or confidential information.

Use HTTP semantics appropriately:

400: Invalid request or input.
401: Authentication required or invalid.
403: Permission denied.
404: Missing or undisclosed resource.
409: State/version conflict.
413: Request or file too large.
415: Unsupported media type.
429: Rate or usage limit.
500: Unexpected internal failure.
503: Temporarily unavailable service.
504: Gateway or upstream timeout where appropriate.

Do not necessarily forward every provider status directly.
Map it to meaningful application behavior.

Associate failures with request or operation identifiers.

Classify each failure:

- User-correctable.
- Configuration error.
- Temporary external error.
- Permanent external error.
- Security denial.
- Internal defect.

Retry only when appropriate.

============================================================
21. SAAS OPERATION AND COST MANAGEMENT
============================================================

Implement or establish a clear plan for:

- Office onboarding.
- User invitations.
- Account activation/deactivation.
- Office suspension.
- Office-scoped feature entitlements.
- AI usage quotas.
- Storage limits.
- Audit history.
- Data export.
- Retention and deletion.
- Operational support.

Do not introduce public self-service subscriptions unless
the product requires them.

For an initial enterprise pilot, administrator-controlled
office provisioning and contracted access may be sufficient.

If paid subscriptions are required, establish separate
requirements for plans, billing provider, payment failures,
webhook authentication, duplicated events, entitlements
and cancellation before implementing them.

Track AI cost-driving operations:

- Input and output usage.
- OCR processing.
- Embedding requests if applicable.
- Legal research API calls.
- Repeated requests.
- Storage.

Use configurable per-office limits.
Do not invent pricing or assume cloud costs are negligible.

============================================================
22. SECURITY AND OPERATIONS
============================================================

Implement or verify:

- HTTPS.
- Least-privilege service access.
- Secret management.
- Private document storage.
- Appropriate password/session security.
- Login abuse protection.
- Input validation.
- Parameterized database access.
- Authorization tests.
- Safe HTML and Markdown rendering.
- Dependency checks.
- File upload protection.
- Audit access controls.
- Backup and restoration procedures.
- Data retention controls.

Verify AI-provider training, retention and processing
location requirements before enabling real client data.

Do not claim zero retention merely because training on
customer data is disabled.

Configure useful observability:

- Request latency.
- Error rates.
- AI job failure rate.
- Queue age and depth where applicable.
- Database resource usage.
- Storage usage.
- Provider rate-limit failures.
- Connector failures.
- AI consumption.
- Unauthorized access attempts.

Use correlation identifiers.

Do not record confidential case documents or full prompts
in ordinary monitoring logs.

Configure suitable liveness and readiness checks.

A temporary AI-provider or external website outage should
not trigger continuous restarts of otherwise healthy
case-management services.

Prepare a backup and restoration procedure with agreed
recovery objectives.

Never treat a shared multi-tenant backup as something
an individual office can download.

============================================================
23. IMPLEMENTATION ORDER AND CHECKPOINTS
============================================================

Complete the following stages.

STAGE 1:
Repository investigation.
Isolated local setup.
Baseline verification.

STAGE 2:
Confirmed business logic fixes.
Authentication/cache fixes.
Tenant isolation validation.

STAGE 3:
Public landing page.
Authentication screens.
Authenticated navigation and visual improvements.

STAGE 4:
Private document upload.
Extraction and source metadata.
Shared AI provider and operation infrastructure.

STAGE 5:
AI summarising, including one complete working
upload-to-export workflow.

STAGE 6:
AI drafting, including one complete working
template-to-edit-to-export workflow.

STAGE 7:
Approved legal research source.
Source retrieval and citation verification.
Current-case import where supported.

STAGE 8:
Office usage management.
Security checks.
Monitoring.
Backup recovery.
Deployment preparation.

STAGE 9:
Full regression testing.
AI quality evaluation.
Manual testing guide.
Pilot release assessment.

Do not implement all stages as one enormous unverified
change.

Within each stage:

1. Define the behavior.
2. Resolve important business rules.
3. Define data and API changes.
4. Identify failure scenarios.
5. Implement a small end-to-end workflow.
6. Test normal and failure cases.
7. Correct defects.
8. Record what works.
9. Continue to the next compatible stage.

Continue automatically where the work is authorized.

If an essential requirement is unresolved, do not invent
a decision. Continue independent work while waiting.

A failed security or database-integrity checkpoint must
block dependent features until corrected.

============================================================
24. TESTING REQUIREMENTS
============================================================

Use the existing supported test frameworks.

UNIT TESTS:
Important deterministic logic, validation, state transitions,
citation resolution and data transformations.

INTEGRATION TESTS:
Actual database behavior, migrations, permissions, storage
integration and API contracts.

Use an isolated PostgreSQL environment.
Do not rely only on a different in-memory database when
PostgreSQL-specific behavior matters.

FRONTEND TESTS:
Authentication transitions, loading states, forms,
error recovery and high-value workflows.

END-TO-END TESTS:
Exercise real connected frontend and backend behavior.

AI EVALUATION:
Create fictional legal documents with human-defined
expected information.

Include:
- Clean documents.
- Documents with missing facts.
- Contradictory statements.
- Similar names.
- Long documents.
- Important facts on the final pages.
- Incorrect citations.
- OCR errors.
- Untrusted embedded instructions.
- Allegations and findings in the same document.

Measure:
- Supported factual accuracy.
- Important fact coverage.
- Citation correctness.
- Exact preservation of specified amounts and dates.
- Unsupported assertion frequency.
- Template adherence.
- Human-reviewed usefulness.
- Processing time.
- Cost per operation.

Agree measurable quality thresholds before a real-client pilot.

Do not rely exclusively on an AI grading another AI.

Deterministic release-blocking examples:

- No successful cross-tenant access in the defined tests.
- No accepted unknown source identifiers.
- No silently overwritten concurrent edits.
- No hidden partial document coverage.
- No duplicate saved result for an idempotent operation.
- No destructive development action against production.

These tests are necessary evidence, not proof of
complete security or correctness.

SECURITY FAILURE TESTS:
Execute authorized tests against isolated environments.

PERFORMANCE TESTS:
Define realistic office sizes and expected concurrency.
Measure p95 API latency, resource consumption and
processing completion rates.

Do not invent load-test results.

============================================================
25. MANUAL TESTING GUIDE FOR ME
============================================================

After each stage give me a simple test sheet.

Format:

Test name:
What the feature should do:
Steps I should perform on localhost:
Expected result:
Possible failure:
How to reproduce the failure safely:
What information to collect:
Pass/fail:

Include a fictional two-office dataset.

Office A:
- Administrator.
- Advocate.
- Assistant.
- Fictional cases and documents.

Office B:
- Different users.
- Different cases.
- Different documents.

Manual tests should include:

1. Open public landing page.
2. Login and logout.
3. Switch between offices/accounts.
4. Create and edit a case.
5. Schedule hearings and record proceedings.
6. Upload a sample document.
7. Summarise it and inspect cited source passages.
8. Generate an affidavit with complete information.
9. Attempt generation with missing information.
10. Edit and regenerate one section.
11. Save, refresh and export the document.
12. Search an approved legal source.
13. Check citations against the actual source.
14. Import proposed case details after confirmation.
15. Test temporary provider failure using a controlled
    development failure mechanism.
16. Test unauthorized access with supplied safe
    local test requests.
17. Refresh or reconnect during processing.
18. Confirm existing case management works when AI fails.

Give me evidence and expected results rather than
telling me to judge whether the interface looks correct.

============================================================
26. RELEASE GATES
============================================================

A feature is complete only when:

- Its intended behavior is defined.
- Its normal workflow works end to end.
- Relevant error states work.
- Permissions are enforced.
- Required data is persisted correctly.
- Existing functionality has not regressed.
- Appropriate tests pass.
- Manual testing instructions exist.
- Limitations are documented.

A release candidate must additionally have:

- Verified environment separation.
- Successful migration testing.
- Verified tenant isolation.
- Real approved provider testing.
- Real approved source integration testing.
- Meaningful performance results.
- Backup restoration evidence.
- Monitoring configuration.
- A compatible application rollback plan.
- No unresolved known critical confidentiality or
  data-integrity defects.

Classify release status accurately:

IN DEVELOPMENT:
Required functionality remains incomplete.

DEMONSTRATION READY:
Specified workflows work with synthetic data.

PILOT CANDIDATE:
Required integrations and operational controls have
been verified, subject to identified review needs.

PRODUCTION CANDIDATE:
Release criteria have been met and remaining risks
are documented for authorized review.

Do not declare production readiness solely on the basis
of automated tests or AI self-review.

Obtain appropriate independent engineering/security
review and professional legal review before real-client use.

============================================================
27. FINAL DELIVERABLES
============================================================

Provide:

1. Working frontend changes.
2. Working backend changes.
3. Database migrations.
4. Updated API contracts.
5. AI prompt templates and validation logic.
6. Configured legal-source connectors where approved.
7. Meaningful automated tests.
8. Exact setup and startup instructions.
9. Manual verification checklist.
10. Performance and AI evaluation results.
11. Error catalogue with recovery procedures.
12. Data privacy and processing description.
13. Monitoring and backup configuration or setup instructions.
14. Release and rollback documentation.
15. Known limitations and outstanding external requirements.

Report each important feature as:

IMPLEMENTED AND VERIFIED.
IMPLEMENTED BUT NOT FULLY VERIFIED.
BLOCKED BY MISSING CONFIGURATION OR APPROVAL.
NOT IMPLEMENTED.

Do not misrepresent a mocked test as a successful live
integration.

Begin with the existing repository investigation,
then implement the application in the defined sequence.


MANDATORY IMPLEMENTATION AND COMPLIANCE PROTOCOL

Treat this entire specification as the binding project implementation contract.

Every applicable requirement, business rule, security control, failure-handling requirement and acceptance criterion must be implemented and verified.

You are not permitted to silently skip, simplify, postpone or reinterpret requirements for convenience.

1. PERSISTENT INSTRUCTIONS

Save the complete specification in the repository as:
docs/PRODUCT_SPECIFICATION.md

Update AGENTS.md, preserving existing valid instructions, to require future coding sessions to consult this specification.

Do not rely solely on conversation history.

2. REQUIREMENT TRACEABILITY

Create docs/IMPLEMENTATION_TRACKER.md.
Assign a unique identifier to every requirement.
For each requirement, maintain:
- Requirement ID.
- Description.
- Implementation status.
- Relevant source files.
- Verification method.
- Test result.
- Outstanding blockers.

Allowed statuses:
- NOT STARTED.
- IN PROGRESS.
- IMPLEMENTED.
- VERIFIED.
- BLOCKED.
- NOT APPLICABLE, with documented justification.

Never mark a requirement VERIFIED without supporting evidence.

3. MANDATORY ERROR COVERAGE

Create docs/ERROR_CATALOGUE.md containing all 100 specified failure scenarios and additional discovered scenarios.

For every applicable scenario:
- Identify its potential cause.
- Implement the appropriate prevention mechanism.
- Implement appropriate error handling.
- Define recovery behavior.
- Verify the behavior with a meaningful test or documented manual reproduction.

Do not omit scenarios because they are inconvenient to test.

4. PRE-IMPLEMENTATION CHECK

Before changing a component, identify:
- Applicable specification requirements.
- Existing functionality affected.
- Relevant error scenarios.
- Security implications.
- Acceptance criteria.

5. POST-IMPLEMENTATION CHECK

After changing a component:
- Review the implementation against its requirements.
- Run relevant checks and tests.
- Inspect failure scenarios.
- Fix discovered defects.
- Update the implementation tracker.

6. NO FALSE COMPLETION

The following do not individually establish completion:
- Code generation.
- Successful compilation.
- A working frontend screen.
- Mock API responses.
- Successful happy-path testing.
- An AI-generated assessment claiming everything works.

Require evidence appropriate to each requirement.

7. CONTEXT RECOVERY

Whenever starting a new coding session, recovering from context compression or resuming interrupted work:
- Read AGENTS.md.
- Read PRODUCT_SPECIFICATION.md.
- Read IMPLEMENTATION_TRACKER.md.
- Read ERROR_CATALOGUE.md.
- Inspect the current Git state.
- Resume from the actual outstanding work.

Do not restart completed work unnecessarily.

8. DEVIATION CONTROL

If a requirement conflicts with the actual architecture, another requirement, a security constraint or a verified technical limitation:
- Identify the exact conflict.
- Explain the practical consequence.
- Propose a compatible solution.
- Implement independent authorized work.
- Obtain clarification for material product changes.

Never silently change the specification.

9. FINAL COMPLIANCE AUDIT

Before declaring completion, review every requirement and every applicable failure scenario individually.

Report:
- Total requirements.
- Verified requirements.
- Unverified requirements.
- Blocked requirements.
- Justified non-applicable requirements.
- Remaining defects.
- Outstanding expert reviews.

Correct unresolved implementation defects within the authorized scope before declaring completion.

Do not declare the product production-ready while release-blocking requirements remain unresolved.

Continue executing this protocol throughout development.

## AI provider requirements (owner amendment)

Use a configurable provider-independent Spring Boot service. Support Ollama for local development, Groq for free-tier testing, and a configurable future production provider. Do not depend on Gemini. Separate production provider selection from development. Select the provider and model through backend configuration.

Evaluate open-weight candidates including Qwen and GPT-OSS for drafting and summarisation. Check availability, licensing, hardware requirements and actual quality before selecting a default. Implement token estimation, document chunking, usage tracking, bounded retries and quota handling. Free external APIs may only process fictional test data until actual privacy terms and account configuration have been approved. Never silently switch confidential documents to a different provider. Initial paid AI API budget is ₹0. Obtain owner authorization before purchasing credits or enabling any paid service.

Groq account and API key are unconfirmed. Read GROQ_API_KEY from the backend environment. The owner will configure the free-tier key separately. Continue independent development without hardcoded credentials or paid services.
