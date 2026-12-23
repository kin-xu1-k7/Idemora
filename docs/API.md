# API

Base URL: `/api/v1`

## Issues

| Method | Path | Request |
|---|---|---|
| POST | `/issues` | JSON body with `title`, `description`, `priority`; `Idempotency-Key` header required |
| GET | `/issues/{id}` | No body |
| GET | `/issues` | Optional `status`, `page`, `size`, and `sort` query parameters |
| PUT | `/issues/{id}` | `title`, `description`, `priority`, and `version` |
| PATCH | `/issues/{id}/status` | `status` and `version` |

The list endpoint defaults to 20 results and caps the page size at 100.

## Enumerations

Statuses: `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`.

Priorities: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.

## Responses

- `POST /issues` returns `201 Created`.
- A replayed create request returns the stored status and body, with
  `Idempotency-Replayed: true`.
- A first create response includes `Idempotency-Replayed: false`.
- Reusing an active idempotency key with a different payload returns
  `409 Conflict`.
- A stale issue version returns `409 Conflict`.
- A missing idempotency header or invalid request returns `400 Bad Request`.
- A request for an unknown issue returns `404 Not Found`.

See the controller and DTO classes for the exact request validation rules.
