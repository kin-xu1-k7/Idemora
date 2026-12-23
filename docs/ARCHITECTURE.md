# Architecture

The application is organized around a small set of Spring components:

- `controller` handles HTTP requests and responses.
- `service` contains issue operations and transaction boundaries.
- `core/idempotency` coordinates key claims and response replay.
- `repository` provides database access.
- `model` contains JPA entities and enums.
- `dto` defines request and response types.
- `exception` maps application errors to HTTP responses.

## Create request

`POST /api/v1/issues` requires an `Idempotency-Key`.

1. The request payload is serialized and hashed with SHA-256.
2. The service inserts the key, or reclaims it if its 24-hour expiry has passed.
3. The matching idempotency row is locked.
4. A different fingerprint for an active key results in `409 Conflict`.
5. If a response is already stored, it is deserialized and returned.
6. Otherwise, the issue is created and its response is stored.
7. The transaction commits both records together.

The unique key constraint and row lock coordinate requests that use the same
key. If the transaction fails before commit, the issue and idempotency response
are rolled back together.

## Issue updates

`Issue.version` is managed by JPA `@Version`. Update requests include the
version the client last read. The service checks that version before applying
the change, and JPA's version predicate protects the write from a concurrent
update that occurs after the check. A stale update is reported as
`409 Conflict`.
