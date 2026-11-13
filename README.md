# CareerPilot foundation

This repository contains the first approved vertical slice:

```text
multipart resume upload
  -> immutable MinIO object
  -> PostgreSQL resume record
  -> PDF/DOCX text extraction with Apache Tika
  -> typed profile extraction port
  -> draft professional profile
  -> explicit profile approval
```

The active `stub-ai` profile deliberately implements the `ProfileExtractor` port without
calling Gemini. This makes the first slice deterministic and safe to test. The Gemini
adapter will replace this implementation in the next increment without changing the
application service or HTTP contract.

## Run locally

Start infrastructure:

```powershell
docker compose up -d
```

Run the API:

```powershell
mvn spring-boot:run
```

Upload a resume using a development-only user header:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/resumes `
  -H "X-User-Id: 00000000-0000-0000-0000-000000000001" `
  -F "file=@C:\path\to\resume.pdf"
```

The `X-User-Id` header is intentionally temporary and is not an authentication
mechanism. It will be replaced by the OIDC subject after the security foundation is
implemented.

Approve the returned profile:

```powershell
curl.exe -X POST http://localhost:8080/api/v1/resumes/{profileId}/approve `
  -H "X-User-Id: 00000000-0000-0000-0000-000000000001"
```

## Design notes

- The service stores an assigned UUID before writing the object so the object key and
  database identifier cannot diverge.
- Profile data starts as `DRAFT`; generated or extracted information is not authoritative
  until the user approves it.
- PostgreSQL `ddl-auto=update` is temporary for this first slice. Versioned migrations
  will be introduced before production deployment.
