# CareerPilot

CareerPilot is an AI-assisted career platform for turning a user's approved professional
profile into explainable job matches and tailored application documents. This repository
is being built incrementally as a learning project in Java, Spring Boot, distributed
systems and responsible AI integration.

> **Project status:** The current codebase is an early resume-processing and job-discovery vertical slice,
> not the complete target architecture. This README distinguishes implemented behavior
> from planned components. Gemini's SDK client is configured as an opt-in foundation;
> Kafka, authentication and automated applications are not yet implemented.

## Product and engineering principles

- The user's reviewed, approved professional profile is the source of truth.
- AI can extract, explain and draft, but deterministic Java code enforces authorization,
  validation, scoring rules and lifecycle transitions.
- Every qualification used in a match or generated document should be traceable to
  approved profile evidence. The system must not invent experience or qualifications.
- Job descriptions and uploaded documents are untrusted input. AI has no unrestricted
  network or code-execution access.
- The user personally completes and submits applications. Automated portal interaction
  is explicitly deferred to the final feature phase.
- Do not rank opportunities using protected personal characteristics.

## Architecture

Begin as a **modular Spring Boot monolith** with separate API and worker runtime roles
from the same codebase and release artifact. This keeps domain changes transactional and
easy to develop while allowing slow background work to scale independently. Split
services only when operational or scaling evidence justifies the added network,
deployment and data-consistency costs.

The initial request path stores application state in PostgreSQL and document binaries in
S3-compatible object storage. SeaweedFS provides the S3 endpoint in local development.
A worker role will perform slow operations such as parsing, AI calls, job
ingestion and document generation. Kafka is introduced with job discovery and matching,
when asynchronous workflows have multiple durable consumers. Redis, Temporal and
automated application submission are not part of the initial stack.

```mermaid
flowchart LR
  User[User] --> Browser[Browser UI]
  Browser --> API[Spring Boot API]
  API --> DB[(PostgreSQL)]
  API --> S3[(S3-compatible object storage)]
  Worker[Background worker<br/>same application artifact] --> DB
  Worker --> S3
  Worker --> Gemini[Gemini API]
  Worker --> Sources[User-submitted public job pages]
  DB -. later: transactional outbox .-> Kafka[(Kafka KRaft)]
  Kafka -. later: events .-> Worker
  API -. later: telemetry .-> Observability[Metrics, logs and traces]
  Worker -. later: telemetry .-> Observability
```

### C4 container view

| Container | Responsibility | Initial deployment |
|---|---|---|
| Browser UI | Resume upload, profile review, job shortlist, document review and application tracking | User's browser; UI is not yet in this repository |
| Spring Boot API | HTTP contracts, authentication boundary, validation, authorization and use-case entry points | Local process initially; later a container |
| Background worker | Parsing, Gemini calls, job ingestion, matching and document generation | Same code/artifact, separate runtime role when asynchronous work is introduced |
| PostgreSQL | Relational business state, constraints, audit history and later outbox/inbox records | Docker Compose |
| SeaweedFS | Local object storage with an S3-compatible gateway | Docker Compose (`weed mini`, single-node development setup) |
| Gemini | Structured extraction and grounded document generation | External API; adapter to be added |
| Job-page fetcher and analyzer | Fetch permitted public pages and extract job listings with Gemini | Application worker; bounded HTTP and model calls |
| Kafka | Durable asynchronous events between producers and consumer groups | Deferred to job discovery/matching milestone |
| Observability stack | Metrics, logs, traces and dashboards | Deferred; telemetry hooks are added as needed |

Compose service DNS names are used for container-to-container calls (`postgres`,
`minio`). `localhost` refers to the current container, not another Compose service.
Only services needed by a developer should publish host ports.

### Package structure

The current resume slice is organized by capability and layer:

```text
com.careerpilot
  CareerPilotApplication
  resume/
    api/                 # HTTP controllers and API error mapping
    application/         # Use cases and ports
    domain/              # Resume/profile state and invariants
    infrastructure/      # JPA repositories
    adapter/
      ai/                # Stub profile extractor
      extraction/        # Apache Tika adapter
      storage/           # S3-compatible storage adapter (MinIO Java SDK)
  jobs/
    api/                 # Job-page submission and recommendation HTTP contracts
    application/         # URL fetch, Gemini analysis, deterministic scoring
    domain/              # Persisted opportunities and user-scoped recommendations
    infrastructure/      # JPA repositories
    adapter/             # Public HTML fetcher and Gemini job-page analyzer
```

As the product grows, retain capability boundaries (`resume`, `profile`, `jobs`,
`matching`, `documents`, `applications`) and keep domain rules separate from adapters.
Introduce ports at meaningful external-system and testing boundaries; avoid creating
interfaces for every class.

### End-to-end user journey

```mermaid
sequenceDiagram
  actor User
  participant UI as Browser
  participant API as CareerPilot API
  participant S3 as SeaweedFS S3 gateway
  participant DB as PostgreSQL
  participant Worker as Worker
  participant Parser as PDF/DOCX parser
  participant AI as Gemini
  participant Jobs as Job source
  participant Employer as Employer portal

  User->>UI: Upload resume
  UI->>API: Submit PDF/DOCX
  API->>API: Authenticate, authorize, validate
  API->>S3: Store private original
  API->>DB: Save resume metadata and analysis request
  API-->>UI: Accepted + resume ID
  Worker->>S3: Read resume
  Worker->>Parser: Extract text and source locations
  Parser-->>Worker: Extracted text
  Worker->>AI: Request schema-constrained profile extraction
  AI-->>Worker: Candidate facts with evidence references
  Worker->>Worker: Validate output and evidence
  Worker->>DB: Save draft profile
  User->>UI: Review, correct and approve profile
  UI->>API: Approve profile facts
  API->>DB: Persist approved profile version
  Worker->>Jobs: Fetch supported listings
  Jobs-->>Worker: Listings and descriptions
  Worker->>DB: Normalize, deduplicate and store listings
  Worker->>Worker: Deterministic explainable matching
  Worker->>DB: Save match scores and evidence
  User->>UI: Shortlist a job and request documents
  Worker->>AI: Generate drafts grounded in approved facts
  AI-->>Worker: Tailored resume and cover letter drafts
  Worker->>S3: Store versioned documents
  Worker->>DB: Save document metadata and versions
  User->>Employer: Personally complete and submit application
  User->>UI: Record result and provide confirmation evidence
  UI->>API: Update application status
  API->>DB: Validate transition and append audit event
```

The sequence shows the target asynchronous flow. The current resume implementation
processes upload, extraction and profile creation synchronously; durable worker
processing is a later increment. If the object upload succeeds but the database write
fails, reconciliation must clean up the orphan object. External calls must not run while
holding a database transaction open.

### Data model

This is the proposed logical model. The first implementation currently persists only
resume and professional-profile records; the remaining entities will be introduced with
their features.

```mermaid
erDiagram
  USER ||--|| PROFESSIONAL_PROFILE : owns
  USER ||--o{ RESUME : uploads
  RESUME ||--o{ RESUME_ANALYSIS : analyzed_as
  PROFESSIONAL_PROFILE ||--o{ PROFILE_FACT : contains
  PROFILE_FACT }o--|| RESUME : sourced_from
  PROFILE_FACT ||--o| WORK_EXPERIENCE : describes
  PROFILE_FACT ||--o| EDUCATION : describes
  PROFILE_FACT ||--o| PROJECT : describes
  PROFILE_FACT ||--o| CERTIFICATION : describes
  PROFILE_FACT }o--o| SKILL : references
  USER ||--o{ JOB_PREFERENCE : configures
  JOB_SOURCE ||--o{ JOB_LISTING : provides
  JOB_LISTING ||--o{ JOB_REQUIREMENT : contains
  PROFESSIONAL_PROFILE ||--o{ JOB_MATCH : evaluated_in
  JOB_LISTING ||--o{ JOB_MATCH : matched_to
  JOB_MATCH ||--o{ MATCH_EVIDENCE : explains
  USER ||--o{ APPLICATION : tracks
  JOB_LISTING ||--o{ APPLICATION : targeted_by
  APPLICATION ||--o{ GENERATED_DOCUMENT : has_versions
  APPLICATION ||--o{ APPLICATION_EVENT : records
  APPLICATION ||--o{ APPLICATION_ATTEMPT : audits
```

Profile facts retain review status and provenance (resume, page/section and evidence
excerpt). Job listings use provider identifiers for deduplication where available;
otherwise a documented fingerprint is used. Matches preserve the scoring version and
requirement-level evidence. Applications use optimistic locking, unique
`(user_id, job_listing_id)` protection and append-only lifecycle events. Document bytes
stay in object storage; PostgreSQL stores object keys, checksums and version metadata.

### Application lifecycle

Application state changes are validated in Java and recorded with an audit event.
`SUBMITTED` means reliable confirmation was received; a populated form or an
unverified user report is not enough. An uncertain outcome is `SUBMISSION_UNCONFIRMED`.
The user currently completes and submits the form on the employer's website.

Target states:

```text
DISCOVERED -> SHORTLISTED -> APPROVED -> DOCUMENTS_GENERATED
-> APPLICATION_PREPARED -> AWAITING_USER_APPROVAL
-> SUBMITTING -> SUBMITTED | SUBMISSION_UNCONFIRMED | FAILED
-> UNDER_REVIEW -> INTERVIEW | REJECTED | OFFER_RECEIVED
```

Portal automation and `SUBMITTING` are deferred until the final feature phase and will
require explicit authorization, idempotency, provider-specific adapters and reliable
verification. CAPTCHA, MFA and anti-bot controls must not be bypassed.

### Kafka event architecture (planned)

Kafka arrives with discovery and matching, not as a substitute for a workflow engine.
The API/domain transaction writes an outbox row with its business change; an outbox
relay publishes it. Consumers deduplicate event IDs and commit their database effects
before committing offsets. This provides practical at-least-once delivery with
idempotent processing; Kafka does not make Gemini, the database and external portals
exactly-once.

```mermaid
flowchart LR
  Producer[API or domain use case] --> DB[(PostgreSQL transaction)]
  DB --> Outbox[Transactional outbox]
  Outbox --> Relay[Outbox relay]
  Relay --> Kafka[(Kafka topics)]
  Kafka --> Resume[Resume analysis group]
  Kafka --> Ingest[Job ingestion group]
  Kafka --> Match[Matching group]
  Kafka --> Docs[Document generation group]
  Resume --> DB
  Ingest --> DB
  Match --> DB
  Docs --> DB
  Resume --> Retry[Bounded retry then DLQ]
  Ingest --> Retry
  Match --> Retry
  Docs --> Retry
```

Planned event families include `resume.analysis.requested/completed/failed`,
`job.discovered`, `job.match.requested/completed` and
`document.generation.requested/completed/failed`. Partition by aggregate ID (such as
`resume_id` or `application_id`) for per-aggregate ordering, not global ordering.
Versioned Avro or Protobuf schemas and a schema registry can be introduced when
independent consumers make compatibility management worthwhile. Application-submission
events are future-only.

### Technology choices and trade-offs

| Technology/pattern | Purpose and fit | Cost or alternative |
|---|---|---|
| Spring Boot modular monolith | One codebase with explicit domain boundaries | Less isolation than services; service extraction only when justified |
| PostgreSQL + JPA | Transactions, constraints and relational application state | Use migrations before production; JPA queries still require index and query-plan review |
| SeaweedFS S3 gateway | Local S3-compatible object storage for private binaries | Validate the SDK operations used by the app; object storage and DB do not share a transaction |
| Gemini behind an application adapter | Language understanding and grounded generation, replaceable/testable at the boundary | Model output can be wrong; validate structured output and evidence |
| Kafka + transactional outbox (later) | Durable asynchronous distribution to multiple consumers | At-least-once handling, schema evolution, lag and replay operations |
| Database state machine first | Simple, auditable application transitions | Temporal may be better for long-lived durable timers and human pauses; evaluate later |
| Docker Compose | Reproducible local dependencies and service DNS | Not a production orchestrator; Kubernetes waits until Compose is stable |
| Redis (deferred) | Future caching, rate limits and short-lived coordination | Not a source of truth; cache sensitive data only with controls |
| OpenTelemetry and metrics/logging stack (deferred) | Trace and diagnose cross-component behavior | Adds operational components; introduce with measurable workflows |

Database concepts are applied where useful: use short ACID transactions for profile and
application changes; start with PostgreSQL `READ COMMITTED` and use constraints or
optimistic locking for invariants before raising isolation. Add indexes for actual query
paths and inspect them with `EXPLAIN ANALYZE`. Keep connection pools bounded because too
many concurrent database connections can reduce throughput.

## Local development

### Requirements

- Java 21 (or compatible newer LTS) and Maven 3.9+
- Docker with Docker Compose

### Start infrastructure and API

```powershell
docker compose up -d
mvn exec:java -e "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=install chromium"
mvn spring-boot:run
```

The browser-install command is needed once per Playwright version (and again after
upgrading Playwright). Chromium is launched headlessly by the job-page fetcher.

The current Compose file starts PostgreSQL and SeaweedFS only. SeaweedFS runs its
single-process `weed mini` development setup and exposes its S3 gateway on port `8333`;
the API runs in the local process and connects through host ports. The other SeaweedFS
component ports are not published. SeaweedFS exposes an S3-compatible API, not the
MinIO server itself; the existing MinIO Java SDK is used as an S3 client and should be
limited to operations verified against SeaweedFS. Its Compose health check expects an
HTTP 403 from an unauthenticated request to the S3 root, confirming the gateway is
responding with authentication enabled.

The Compose credentials are local development defaults and must be overridden for any
shared or production environment. Never put real credentials in source control.

The API exposes Spring Boot Actuator health endpoints at `/actuator/health` and the
readiness/liveness probe endpoints when enabled.

### Current resume API slice

The current API accepts a PDF or DOCX up to 10 MB, stores it through the S3 API, extracts text
using Apache Tika, and uses Gemini to create a draft profile. The `gemini` Spring profile is
the default; configure `GEMINI_API_KEY` before starting the application. `GEMINI_MODEL` selects
the model and defaults to
`gemini-3.5-flash-lite`, a stable model supporting structured outputs. Gemini returns structured fields for full name, role, professional summary, work experience,
education, and skills. Work experience, education, and skills are stored as profile
collections.

Create a project-root `.env` file from the example and add a newly generated API key:

```powershell
Copy-Item .env.example .env
```

Set `GEMINI_API_KEY` in `.env`, then restart the application. The `.env` file is ignored by Git;
never commit your key. The optional import loads it when the application starts, so run the app
with the project root as its working directory. Resume text extracted by Tika is sent to Google
for profile extraction.

Upload:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/resumes `
  -H "X-User-Id: 00000000-0000-0000-0000-000000000001" `
  -F "file=@C:\path\to\resume.pdf"
```

For a test-only extraction that calls Gemini without saving the resume, call:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/resumes/gemini-extraction-test `
  -F "file=@C:\path\to\resume.pdf"
```

This returns the extracted profile fields as JSON.

Approve the returned profile:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/resumes/{profileId}/approve `
  -H "X-User-Id: 00000000-0000-0000-0000-000000000001"
```

`X-User-Id` is a temporary development-only header, **not authentication**. OIDC and
authorization are not implemented. Do not expose this API to untrusted users.

### Configuration

Spring configuration supports environment overrides:

| Variable | Local default | Purpose |
|---|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/careerpilot` | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | `careerpilot` | Local database user |
| `DATABASE_PASSWORD` | `careerpilot` | Local-only database password |
| `MINIO_ENDPOINT` | `http://localhost:8333` | SeaweedFS S3 endpoint (variable name retained for current adapter configuration) |
| `MINIO_ACCESS_KEY` | `careerpilot` | Local-only S3 access key |
| `MINIO_SECRET_KEY` | `careerpilot-local-secret` | Local-only S3 secret |
| `MINIO_BUCKET` | `careerpilot` | Object bucket |
| `JOB_FETCHER` | `playwright` | `playwright` for JavaScript-rendered pages, or `http` for static HTML |

Flyway applies versioned database migrations at startup. Existing non-empty databases
without Flyway history are baselined at version `0`, so the initial migration runs against
them; the migration safely skips the job-source constraint update if the jobs table does
not yet exist. Hibernate `ddl-auto: update` remains enabled for early development, but
should be replaced with validation once schema changes are fully managed by migrations.

### Job discovery and recommendations

Discovery starts from a company or search-results page URL, not a configured job-board
provider. The application requires the user's latest approved resume profile, opens a
public page in headless Chromium, lets its JavaScript render, extracts the visible body
text, and asks Gemini to identify listings and
assess each stated skill, experience, and education requirement against that profile.
The application calculates `matched requirements / total stated requirements` itself.
A recommendation requires a relevant target role and at least 65%; a listing with no
explicit requirements is not recommended. Responses include requirement-level evidence
and misses. Each user's assessments are stored separately from the shared job listing.
The profile must be approved and contain a target role before discovery can run.

Submit a page URL (the user must confirm they are allowed to access it and automated
retrieval is permitted):

```powershell
$userId = "00000000-0000-0000-0000-000000000001"
$body = @{
  sourceUrl = "https://careers.example.com/jobs"
  termsConfirmed = $true
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/api/v1/jobs/discover" `
  -Headers @{"X-User-Id" = $userId} `
  -ContentType "application/json" -Body $body

Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/jobs" `
  -Headers @{"X-User-Id" = $userId} |
  ConvertTo-Json -Depth 8
```

The discovery response reports extracted listings, recommendations, and rejected matches.
Only recommended listings are returned by `GET /api/v1/jobs`. The default Playwright
fetcher accepts public HTTP(S) pages, validates the initial page and each routed HTTP
request against private/local-address restrictions, blocks images, fonts and media,
waits briefly after DOM content loads, and submits at most 100,000 characters to Gemini.
It also follows up to 10 direct links from the submitted page when they use the same
hostname; it does not recursively crawl links from those pages. Linked pages that
redirect to a different host are rejected. The fetcher does not sign in or bypass access
controls. Use `JOB_FETCHER=http`
to select the original static HTML fetcher instead; that mode rejects redirects and caps
the HTML download at 2 MB. Gemini treats page content as untrusted data; its requirement assessments
require exact profile evidence, which the application checks before scoring, while the
deterministic threshold is enforced by Java. Automated access is still subject
to the source site's terms and access rules; do not submit pages that prohibit it.

`X-User-Id` is a temporary development-only header, not authentication. This initial
flow does not yet include Kafka/outbox processing.

### Tests and CI

Run the same build used by continuous integration:

```powershell
mvn --batch-mode --no-transfer-progress verify
```

GitHub Actions runs Maven verification for pull requests and pushes to `main`. The
initial pipeline is CI only: it checks out the source, configures Java 21 and runs
tests/build. CD requires a selected deployment target, secret-management approach,
environment approvals and rollback policy; those will be designed before deployment
automation is added.

## Implementation roadmap

| Phase / milestone | Scope | Distributed-systems learning |
|---|---|---|
| 0. Architecture approved | Architecture, trust boundaries, data model, event and deployment direction | C4, modularity, ADRs, consistency boundaries |
| 1. Foundation and CI | Spring project, CI checks, configuration and health probes | Build lifecycle, CI gates, immutable artifacts, health semantics |
| 2. Local persistence | PostgreSQL, migrations, SeaweedFS S3 gateway and Compose | ACID, isolation, indexes, query plans, pooling, object/DB failure recovery |
| 3. Resume intelligence | Upload, extraction, Gemini profile extraction and user approval | Input validation, provenance, retries, AI output validation, idempotency |
| 4. Discovery and matching | Job connectors, deduplication, deterministic matching, Kafka/outbox | Consumer groups, partitioning, offsets, at-least-once delivery, schema evolution |
| 5. Document intelligence | Grounded tailored documents, versioning, export and review | Versioning, external-call failure handling, safe AI generation |
| 6. Application tracking | Shortlisting, manual submission tracking, state transitions and audit | State machines, optimistic concurrency, idempotency and evidence |
| 7. Reliability and observability | Retry/DLQ operations, metrics, tracing, failure/recovery tests | Backpressure, fault isolation, recovery, workflow orchestration trade-offs |
| 8. Production readiness | Security, performance and environment deployment pipeline | Threat modeling, load testing, secrets, release/rollback |
| 9. Final feature: application automation | Permitted provider adapters, Playwright, approval and verification | Durable workflows, external side effects, uncertain outcomes |

At the workflow milestone, compare a database-backed state machine with Temporal.
Database state is simpler for short application-owned transitions; Temporal is stronger
for durable timers, long human-approval pauses and recovery across restarts. Kafka is not
a workflow orchestrator. Introduce Kubernetes only after the Compose environment is
stable.

## Safety and operational boundaries

- Store only document metadata in PostgreSQL; keep binaries in private object storage.
- Scope every personal-data query by user identity once real authentication is added.
- Never log passwords, API keys, access tokens or complete resume contents.
- Validate uploads by size, detected content and parser success; do not trust filename or
  client-provided MIME type alone.
- Restrict user-submitted job-page URLs and protect fetchers from private/internal
  networks (SSRF); enforce network egress controls in deployed environments.
- Keep AI and external calls outside database transactions; use bounded timeouts and
  retries, and do not retry permanent validation errors.
- Keep audit history for profile approval and application state changes.
- Add OAuth/OIDC, audit hardening, observability and production secret management in
  their planned phases; the current development header and Compose defaults are not
  production-ready.

## Current dependencies

Java 21, Spring Boot, Spring Web, Bean Validation, Spring Data JPA, PostgreSQL,
Apache Tika, MinIO Java SDK (used against SeaweedFS's S3 API locally), Spring Boot
Actuator, JUnit 5 and Mockito.
Gemini, Kafka, Redis, Temporal, Playwright, OpenTelemetry and production authentication
are planned, not current integrations.
