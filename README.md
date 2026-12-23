# Idemora

Idemora is a retry-safe REST API for managing issues. Its create endpoint accepts an `Idempotency-Key`, allowing clients to safely retry requests after timeouts without creating duplicate issues.

The service stores the original response and replays it when the same key and request payload are received again.

Issue updates use optimistic locking. Clients must provide the version they last read; updates based on stale versions are rejected with `409 Conflict`.

## Screenshots

### API Documentation

Interactive API documentation powered by Swagger UI.

![Idemora Swagger UI](docs/images/01-swagger-ui.png)

### Issue Creation

Successful issue creation with an HTTP `201 Created` response.

![Successful issue creation](docs/images/02-create-issue.png)

### Integration Tests

All six integration tests passing with zero failures or errors.

![Idemora integration test results](docs/images/03-test-results.png)

## Stack

- Java 21
- Spring Boot 3.4.5
- Spring Data JPA and Hibernate
- PostgreSQL 17
- Flyway
- Maven
- JUnit 5 and Testcontainers
- Springdoc OpenAPI

## Repository layout

```text
Idemora/
├── backend/
│   ├── .env.example
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── compose.yaml
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/idemora/
│       │   └── resources/
│       └── test/
│           └── java/com/idemora/
├── docs/
│   ├── images/
│   │   ├── 01-swagger-ui.webp
│   │   ├── 02-create-issue.webp
│   │   └── 03-test-results.png
│   ├── API.md
│   ├── ARCHITECTURE.md
│   ├── CODE_REVIEW.md
│   └── DESIGN_DECISIONS.md
├── .github/workflows/ci.yml
├── .editorconfig
├── .gitignore
├── LICENSE
└── README.md
```

## Run locally

Requirements: JDK 21, Maven 3.9 or later, and Docker with the Compose plugin.

Configure local database credentials. The `.env` file is ignored by Git.

```bash
cd backend
cp .env.example .env
```

Edit `.env` and replace the sample `DB_PASSWORD` with a local development password.

Start PostgreSQL:

```bash
docker compose up -d postgres
```

Spring Boot does not automatically load `.env`. Export the settings before starting the API.

PowerShell example:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/retry_issue"
$env:DB_USERNAME = "retry_issue"
$env:DB_PASSWORD = "your-local-development-password"

mvn spring-boot:run
```

The API listens on `http://localhost:8080`.

Swagger UI is available at:

`http://localhost:8080/swagger-ui.html`

Database credentials must be supplied through environment variables. Keep `backend/.env` local; commit only `.env.example`. Use unique secrets in shared or deployed environments, and never publish real credentials.

## Endpoints

Base path: `/api/v1/issues`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/v1/issues` | Create an issue; requires `Idempotency-Key` |
| GET | `/api/v1/issues/{id}` | Get one issue |
| GET | `/api/v1/issues` | List issues; supports pagination and a status filter |
| PUT | `/api/v1/issues/{id}` | Update issue details using an expected version |
| PATCH | `/api/v1/issues/{id}/status` | Change status using an expected version |

The list endpoint defaults to 20 records per page and limits page size to 100.

### Create

```http
POST /api/v1/issues
Content-Type: application/json
Idempotency-Key: create-issue-001

{
  "title": "Prevent duplicate processing",
  "description": "A retry must not create a second issue.",
  "priority": "HIGH"
}
```

The first successful request returns `201 Created` with `Idempotency-Replayed: false`.

Repeating the same key and payload returns the stored response with `Idempotency-Replayed: true`.

Using the same key with a different payload returns `409 Conflict`.

### Update

Include the `version` from the latest issue response in update requests.

When the version is stale, the API returns `409 Conflict`. Fetch the current issue, resolve the change, and submit it with the current version.

Statuses: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`.

Priorities: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.

## Idempotency behaviour

The service hashes the create-request payload with SHA-256 and associates the fingerprint with the supplied key.

A PostgreSQL unique constraint prevents two records from being claimed for the same active key. The row is then locked while the request is checked and processed.

The issue and its stored response are written in one transaction. If the transaction rolls back, neither is committed.

Keys expire after 24 hours; after expiry, a new request can claim the key.

## Tests

Run the test suite from `backend`:

```bash
mvn clean verify
```

The integration tests use Testcontainers and require Docker.

They cover:

- Idempotent replay
- Payload mismatch
- Stale versions
- Concurrent requests using the same key
- Expired-key reuse
- Missing idempotency header

## Current scope

This repository is a development project. It does not include authentication, authorization, tenant isolation, or rate limiting. Do not expose it as a public service until access control and operational safeguards are added.

Expired idempotency rows are reclaimed when their keys are reused, but rows that are never reused are not removed automatically.

Update and status-change requests use optimistic locking; they do not currently accept idempotency keys.

The API also does not enforce a state-transition policy between issue statuses.

## License

MIT. See [LICENSE](LICENSE).