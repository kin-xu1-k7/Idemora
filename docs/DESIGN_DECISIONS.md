# Design decisions

## PostgreSQL stores idempotency state

Idempotency records are persisted so that a retry can be handled after an
application restart. The key has a unique database constraint.

## The create operation and replay response share a transaction

The issue row and the serialized response are committed together. A failure
before commit rolls both changes back.

## A request fingerprint binds a key to its payload

The service stores a SHA-256 hash of the serialized create request. An active
key cannot be used for a different payload.

## Concurrent requests lock the key record

After claiming or finding a key, the service locks its row while checking the
fingerprint and executing the operation.

## Updates use optimistic locking

JPA `@Version` and the version supplied by the client prevent an update based
on an outdated issue representation from silently overwriting a newer one.

## Key retention is 24 hours

An expired key can be claimed by a later request. Expired rows that are never
used again are not currently cleaned up automatically.

## Authentication is outside the current scope

The endpoints do not authenticate callers or isolate tenants. Access control
is required before the service is exposed to untrusted users.
