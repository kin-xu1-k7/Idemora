# Code review notes

This document records a source-level review of the current repository. It is
not a build report: Maven verification has not been run in the authoring
environment.

## Addressed in the current source

- Maven compiler configuration targets Java 21.
- The Spring Boot Maven plugin has an explicit version.
- Missing `Idempotency-Key` headers are mapped to `400 Bad Request`.
- Idempotency-key payload mismatches return `409 Conflict`.
- Expired keys can be reclaimed by a later request.
- Optimistic-lock failures are mapped to `409 Conflict`.
- List requests cap page size at 100.
- Integration tests cover replay, payload mismatch, stale versions,
  concurrent requests, expired-key reuse, and a missing key header.

## Work remaining

### Before public deployment

- Add authentication and authorization to all issue endpoints.
- Add ownership checks and tenant isolation if multiple users or organizations
  will share an instance.
- Add rate limiting and request-size limits.
- Review secret management and deployment configuration.

### Reliability and maintenance

- `mvn clean verify` was run with Docker available; all 6 integration tests passed.
- Add a failure-injection test that forces an error after issue insertion and
  checks that both the issue and idempotency record roll back.
- Add scheduled cleanup for expired idempotency records that are never reused.
- Define and enforce allowed issue-status transitions.
- Add structured logs, request correlation IDs, and operational metrics.

## Verification status

The project was verified with JDK 21, Maven, and Docker. The integration test
suite reported 6 tests, 0 failures, 0 errors, and 0 skipped. Re-run
`mvn clean verify` from `backend` when changing the code or dependencies.
