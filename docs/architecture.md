# Current architecture

> **Portfolio project, not a production-readiness claim.** This document
> describes the implemented local system and its engineering trade-offs. It
> deliberately calls out guarantees that are weaker than a production
> service would usually require.

## System context

The system has two user-facing paths:

1. The React/Vite application creates links and displays recent links and
   analytics.
2. The Micronaut API creates links, redirects browsers, publishes click
   events, and serves persisted analytics.

PostgreSQL is the source of truth for URL records and click events. Redis is a
read-through optimization for redirects. Kafka separates redirect latency from
analytics processing. Prometheus and Grafana are local operational tooling,
not part of the business request path.

## Component diagram

```mermaid
flowchart LR
    Browser["Browser"]
    UI["React/Vite frontend<br/>Create + Manage"]
    API["Micronaut API"]
    URL["URL domain/services<br/>validation + code generation"]
    Redirect["Redirect service"]
    Analytics["Analytics service"]
    PG[("PostgreSQL<br/>URL + click event source of truth")]
    Redis[("Redis<br/>redirect read-through cache")]
    Kafka[["Kafka<br/>url-clicks topic"]]
    Consumer["Click event consumer<br/>at-least-once"]
    Prometheus["Prometheus"]
    Grafana["Grafana dashboard"]

    Browser --> UI
    UI -->|"HTTP: create/list/analytics"| API
    Browser -->|"HTTP 302 lookup"| API
    API --> URL
    API --> Redirect
    API --> Analytics
    URL -->|"persist + uniqueness"| PG
    Redirect -->|"cache-first lookup"| Redis
    Redirect -->|"fallback + cache population"| PG
    Redirect -->|"best-effort event"| Kafka
    Kafka --> Consumer
    Consumer -->|"idempotent event insert"| PG
    Analytics -->|"aggregate by code/date"| PG
    Prometheus -->|"scrape /prometheus"| API
    Grafana -->|"query metrics"| Prometheus
```

### Responsibilities and boundaries

- **Frontend:** presentation, browser navigation, typed API calls, loading
  and error states. It does not enforce persistence or uniqueness rules.
- **API boundary:** maps HTTP requests/responses and keeps endpoint errors
  explicit.
- **URL domain/services:** validates HTTP/HTTPS destinations, optional UTC
  expiration, aliases, and generated codes. Business rules are testable
  without HTTP, databases, or Kafka.
- **PostgreSQL:** owns URL persistence, shared code/alias uniqueness, click
  event durability, and event-ID deduplication.
- **Redis:** accelerates active redirect lookups. It is disposable and never
  defines identity or uniqueness.
- **Kafka:** carries minimal `{eventId, code, occurredAt}` click events after
  successful redirects.
- **Observability:** exposes bounded metric labels and correlated logs without
  putting codes, URLs, request bodies, or request IDs into metric labels.

## Main request flows

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser / Frontend
    participant A as Micronaut API
    participant P as PostgreSQL
    participant R as Redis
    participant K as Kafka
    participant C as Analytics consumer

    B->>A: POST /urls
    A->>A: Validate destination, expiry, alias/name
    A->>P: Insert URL (shared unique namespace)
    P-->>A: Stored URL record
    A-->>B: 201 Created + shortUrl

    B->>A: GET /{code}
    A->>R: Lookup code
    alt Active cache hit
        R-->>A: URL record
    else Cache miss or Redis unavailable
        R-->>A: Miss/error
        A->>P: Lookup code
        P-->>A: URL record or none
        A->>R: Cache successful record with bounded TTL
    end
    A->>A: Check expiration at request time
    A-->>B: 302 Location: destination
    A-)K: Publish minimal click event (best effort)
    K-->>C: Deliver event (at least once)
    C->>P: Insert event by unique eventId

    B->>A: GET /{code}/analytics?from=&to=
    A->>P: Aggregate total and UTC daily buckets
    P-->>A: Eventually consistent aggregate
    A-->>B: 200 Analytics response
```

## API and consistency contract

| Operation | Behavior |
| --- | --- |
| `POST /urls` | Creates a public link. Supports `destination`, optional UTC `expiresAt`, optional seven-character alphanumeric `alias`, and optional `name`. Returns `201`; invalid input is `400`; namespace conflicts are `409`. |
| `GET /{code}` | Returns a temporary `302` for an active link. Unknown and expired codes return `404`. |
| `GET /urls?limit=20&offset=0` | Returns public recent links, newest first. `limit` is bounded to 1–100 and `offset` is non-negative. |
| `GET /{code}/analytics` | Returns total clicks and chronological UTC daily buckets. Optional `from` and `to` dates are inclusive UTC calendar dates. |

Important consistency properties:

- URL creation is strongly guarded by PostgreSQL uniqueness. Generated codes
  and aliases share one case-sensitive namespace.
- Redirect caching is opportunistic. A cache outage falls back to PostgreSQL;
  a valid cached record may still redirect during a database outage.
- Expiration is checked on every lookup, including cache hits. Expiring
  records never receive a cache TTL longer than their remaining lifetime.
- Click publication happens after a successful redirect and is not allowed to
  change that redirect response.
- Kafka delivery is at least once. A unique event ID makes repeated
  consumption idempotent in PostgreSQL.
- Analytics totals are eventually consistent: a redirect can complete before
  the event is consumed and visible in an aggregate.

## Key decisions and trade-offs

### PostgreSQL is the authority for identity

Application checks and Redis state cannot safely enforce uniqueness under
concurrency. PostgreSQL therefore owns the shared generated-code/alias
namespace and accepts reduced creation availability during a database outage.

### Secure random codes instead of destination hashing

Seven-character case-sensitive alphanumeric codes do not expose
destination-derived information and keep code generation independent of URL
length or content. Collision retries are bounded and conflicts remain
explicit rather than silently replacing a link.

### Redis is a read-through optimization

Redirects are latency-sensitive and read-heavy, so successful records are
cached. Redis is not required for correctness: misses and Redis failures use
PostgreSQL. Non-expiring links use a bounded operational TTL; expiration still
wins over a cache hit.

### Kafka separates redirects from analytics

Analytics must not delay or break a working redirect. The minimal event avoids
capturing destination URLs or request metadata. The trade-off is eventual
consistency and possible event loss when publication fails; the pipeline is
not exactly once.

### Raw events first, aggregation at query time

Persisting raw click events with an event-ID uniqueness constraint keeps the
first analytics contract flexible and makes retries safe. Pre-aggregation,
retention, and arbitrary dimensions are intentionally deferred until actual
workloads justify them.

### Public, deliberately limited scope

There is no identity or ownership boundary in this portfolio version, so
recent links and analytics are public. Authentication, authorization, abuse
prevention, rate limiting, and privacy policy are separate production
decisions, not implied by the demo.

## Failure and degraded-mode behavior

| Failure | Expected behavior |
| --- | --- |
| Redis unavailable | Redirect lookup falls back to PostgreSQL; successful results are still returned if PostgreSQL is available. |
| PostgreSQL unavailable on a cold redirect | The link cannot be resolved; the request does not invent a destination. |
| PostgreSQL unavailable during creation | Creation fails explicitly; uniqueness is not approximated in application memory. |
| Kafka unavailable after redirect | The `302` remains successful; publication failure is logged and metered. |
| Duplicate Kafka delivery | PostgreSQL event-ID uniqueness suppresses duplicate persistence. |
| Invalid analytics dates | The API returns a client error rather than guessing a range. |
| Prometheus/Grafana unavailable | Business requests continue; operational visibility is reduced. |

## Local operations and observability

`compose.yml` runs PostgreSQL, Redis, Kafka, Kafka UI, Prometheus, and Grafana
with named volumes and health checks. The API remains host-run through
`cd api && ./gradlew run`; Prometheus scrapes
`host.docker.internal:8080/prometheus`.

The API exposes bounded metrics for HTTP requests/errors/latency, redirect
outcomes, and Kafka operations. `X-Request-ID` is propagated or generated,
returned in responses, and included in logs; debug logging can trace create,
redirect, publish, and consume stages. Sensitive or high-cardinality values
are intentionally excluded from metrics and logs.

See the [root quick start](../README.md), [API guide](../api/README.md), and
[observability files](../observability/) for commands and configuration.

## Testing strategy

The backend tests focus on business rules and failure behavior: validation,
expiration, code uniqueness, cache fallback, event idempotency, analytics
boundaries, observability labels, and HTTP contracts. The frontend uses
TypeScript/ESLint and a production build; its component README documents the
available manual browser checks.

The phase specs in [`specs/`](../specs/) are the implementation history:

1. [URL shortening backend](../specs/001-url-shortening-backend.md)
2. [Local dependency containers](../specs/002-local-dependency-containers.md)
3. [Frontend URL management](../specs/003-frontend-url-management.md)
4. [Click analytics backend](../specs/004-click-analytics-backend.md)
5. [Frontend/backend analytics](../specs/005-frontend-backend-analytics.md)
6. [Observability stack](../specs/006-observability-stack.md)

Those files capture phase goals and decisions at the time of implementation.
This page is the current-state reference where later work superseded an
earlier proposal.

## Scaling path and explicit non-goals

The application boundary is stateless and can be replicated, but scaling is
not claimed. Before moving beyond a portfolio workload, measure redirect
latency, cache hit rate, PostgreSQL connection/write capacity, Kafka lag,
event retention, and analytics query cost.

Potential follow-up decisions include read replicas, partitioning or
retention for click events, durable delivery guarantees, hot-key strategy,
multi-region uniqueness coordination, authentication/ownership, rate
limiting, backups, alerting, and production secret management. None of those
are silently promised by this repository.
