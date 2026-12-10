---
status: done
created: 2026-12-10
---

# 004 · Click analytics backend

## Summary
Add backend click analytics to the existing Java 21/Micronaut URL shortener. Each successful redirect will asynchronously publish a compact click event to Kafka so the redirect response remains independent of analytics processing. A Kafka consumer will persist events in PostgreSQL, and a public endpoint will return aggregate click totals for a short code, optionally grouped by UTC day and bounded by UTC date filters.

## Goals
- Add a locally runnable Kafka dependency to the root Compose environment with configuration aligned to the Micronaut API.
- Publish one analytics event after each successful active redirect without delaying or failing the redirect response because Kafka is unavailable.
- Consume click events and persist them durably in PostgreSQL with an event identifier and uniqueness protection for at-least-once delivery.
- Expose aggregated click totals for a short code, with optional inclusive UTC date bounds and daily buckets.
- Keep analytics publishing, consumption, persistence, aggregation, and HTTP mapping modular and independently testable.
- Make Kafka, consumer, database, and invalid analytics-query failures observable through repository-standard logging or explicit API responses.

## Non-goals
- User accounts, authentication, authorization, ownership, or private analytics.
- Capturing destination URLs, request bodies, cookies, IP addresses, user agents, referrers, or other personally identifying/request metadata.
- Real-time streaming dashboards, push notifications, exports, pagination, or arbitrary analytics dimensions.
- Changing URL creation, alias, expiration, redirect status, Redis caching, or destination behavior beyond adding best-effort event publication after a successful redirect.
- Exactly-once Kafka delivery or operational production deployment, replication, partition tuning, retention policy design, and hosted Kafka provisioning.

## Assumptions
- The existing `api/` Gradle project and Java 21/Micronaut 4 runtime remain the backend boundary.
- A click event contains a generated event ID, the seven-character short code, and an UTC `occurredAt` timestamp; it does not contain the destination or request metadata.
- The Kafka topic name is configurable and defaults to `url-clicks`; the consumer group name is configurable and defaults to `url-analytics`.
- Kafka delivery is at least once. The consumer makes database writes idempotent by enforcing uniqueness on the event ID, so retries do not inflate totals.
- Publishing is asynchronous after the redirect record is confirmed active. Publish failures are logged/observable but do not change the already successful redirect response.
- PostgreSQL remains the source of truth for analytics records and aggregate queries; the existing Flyway migration mechanism owns schema changes.
- The analytics route is public and scoped to one code, using `GET /{code}/analytics`; unknown codes return an empty aggregate rather than exposing persistence details.
- `from` and `to` query parameters, when present, are UTC calendar dates, inclusive, and `from` must not be after `to`. Without bounds, the endpoint returns all retained events.
- The response includes the code, total clicks, and daily buckets ordered chronologically; an empty result has total `0` and no buckets.
- Automated tests may use an embedded or test broker strategy already compatible with the Gradle/Micronaut setup; local Kafka availability is validated through Compose.

## Open questions
- None

## Phases

### Phase 1 · Publish redirect click events
Goal: run Kafka locally and emit a best-effort event for every successful active redirect without changing redirect latency or status behavior.

- [x] Add a Kafka service to the root `compose.yml` with a single-broker local-development configuration, persistent volume where appropriate, readiness health check, published client port, and shared network settings; document start, status, logs, and reset commands in the relevant README files.
- [x] Add the Micronaut Kafka dependency and application properties for the configurable bootstrap servers, topic, and consumer group, with local defaults matching Compose and test overrides that do not require a developer Kafka process.
- [x] Define the framework-independent click event contract and an asynchronous publisher boundary, then integrate publication into the successful path of `RedirectService`/`UrlController` so active redirects still return HTTP 302 immediately and publisher failures are logged without replacing the redirect response.
- [x] Add focused tests proving one event is created for an active redirect, no event is created for missing or expired codes, the event contains only the agreed fields, and publisher failure does not alter the redirect result; add a configuration/Compose validation procedure.

**Done when:** `docker compose config` accepts the Kafka service, the API can publish a `url-clicks` event after an active redirect in a broker-backed test, and Kafka/publisher failure cannot turn that redirect into an error or blocking wait.

### Phase 2 · Consume and persist click events
Goal: consume published events into a durable, idempotent PostgreSQL analytics table.

- [x] Add a Flyway migration and analytics persistence interface/adapter for click events, including event ID uniqueness, indexed short-code and occurred-at access paths, UTC timestamp storage, and the required foreign-key or code-validation behavior consistent with the existing URL schema.
- [x] Implement the Kafka consumer and application service that deserialize the event, validate required fields, persist it, safely acknowledge successful or already-processed events, and apply explicit retry/error handling for transient database or malformed-message failures.
- [x] Add unit tests for event validation, first-write persistence, duplicate event delivery, retryable persistence failures, and malformed events; add a broker/database integration test proving a published redirect event becomes queryable without duplicate rows.
- [x] Document the topic, consumer group, delivery/idempotency guarantees, and operational failure visibility in `api/README.md`.

**Done when:** a valid event published to Kafka is persisted once in PostgreSQL, replaying the same event does not increase stored event count, and failed processing follows the documented retry/error path instead of being silently discarded.

### Phase 3 · Serve aggregated click analytics
Goal: expose a tested HTTP contract for total and UTC-daily click aggregates by short code.

- [x] Add an analytics repository query and framework-independent aggregation service that computes total clicks and chronological UTC-day buckets, applies inclusive `from`/`to` date bounds, and validates reversed or malformed date ranges.
- [x] Add the `GET /{code}/analytics` controller contract and response/error mapping for valid queries, empty results, invalid date filters, and repository failures without exposing SQL or Kafka details.
- [x] Add focused unit and HTTP tests covering no clicks, one and multiple days, duplicate-event protection, date-boundary inclusion/exclusion, reversed ranges, malformed dates, and unknown codes; add an end-to-end test from redirect through Kafka consumption to the analytics response.
- [x] Document the endpoint path, query parameters, response shape, UTC semantics, eventual-consistency behavior, and example requests in the backend README and any relevant root documentation.

**Done when:** after Kafka consumption completes, a valid analytics request returns the expected total and chronologically grouped daily buckets, date filters are inclusive and UTC-based, empty results are explicit, and invalid requests receive documented client errors.

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Use Kafka as an asynchronous boundary after successful redirects — analytics must not add redirect latency or make a working redirect dependent on the analytics pipeline.
- [upfront] Keep click events minimal (`eventId`, short code, and UTC occurrence time) — the requested analytics are code/time aggregates and do not require destination or request metadata.
- [upfront] Use at-least-once consumption with a unique event ID — Kafka retries are operationally safer than silent loss, while database uniqueness prevents duplicate clicks from inflating aggregates.
- [upfront] Store raw click events in PostgreSQL and aggregate at query time — this keeps the first analytics contract flexible without introducing a second aggregation-maintenance path.
- [upfront] Return total and UTC-daily buckets for one public short code with inclusive date filters — this is the smallest useful reporting contract matching the requested aggregated click data.
- [upfront] Add one local Kafka broker to Compose and keep automated tests broker-independent unless an existing test-broker strategy is available — local development needs a real dependency while unit tests should remain fast and reproducible.
- [phase 1] Use Micronaut Kafka client/listener annotations behind a framework-independent publisher interface — this keeps redirect and analytics business logic testable without a broker while using the framework's asynchronous delivery and consumer acknowledgement behavior.
- [phase 2] Use JDBC inserts with event-ID primary-key conflict suppression — duplicate Kafka deliveries become successful no-ops while other database failures remain visible to the consumer retry path.
- [phase 3] Represent daily buckets as UTC-midnight instants — the HTTP response remains timezone-independent and preserves chronological ordering.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
