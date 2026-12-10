# Initial plan: URL shortener

> **Historical planning record.** For the implemented architecture and current
> guarantees, see [architecture.md](architecture.md). This file preserves the
> original design exploration; later specs and implementation decisions
> supersede proposals that differ from the current Kafka-based analytics flow.

## Goal and scope

Build a portfolio project using Java/Micronaut, PostgreSQL, Redis, and React/Vite. Support link creation, redirects, optional expiration and custom aliases, and date-range click analytics. Start with a design suitable for thousands of users and explain how it could evolve toward millions; user count alone does not establish a throughput target.

The initial version has public link creation and analytics, without accounts or authentication. Analytics are best effort; redirects take priority. Code uniqueness takes priority over availability of link creation during a database outage. These choices do not imply that every redirect remains available in every outage.

## Proposed architecture

- A React/Vite frontend creates links and displays analytics. A Micronaut application exposes link creation, redirect, and analytics endpoints. Keep business rules independent of HTTP, database, and framework code.
- PostgreSQL is the source of truth for links and the uniqueness authority. Generated codes and custom aliases share one namespace, enforced by a database unique constraint. Generate random codes, retry bounded collisions, and report a custom-alias conflict explicitly. Do not rely on Redis or an application-only check for uniqueness.
- For redirects, look up the code in Redis first and fall back to PostgreSQL on a miss or Redis outage. Cache only successful lookups, with a bounded TTL no later than link expiration. Check expiration on every lookup, including cache hits. On database failure, valid cached links can still redirect; uncached links may be unavailable.
- Record a click without blocking the redirect, using a bounded in-process buffer and background PostgreSQL writes. Events can be lost on overflow, process failure, or database outage; make drops and write failures observable. Avoid claiming exact counts, durability, or cross-instance ordering. No message broker is required for the initial design.
- Query persisted clicks by link and date range. Start with total clicks and an optional time-series breakdown; consider other performance metrics only after their definition, privacy impact, and cost are agreed.

## Initial behavior to specify

- Validate destination URLs and allow only HTTP/HTTPS; define input and alias length/character limits, reserved paths, and case sensitivity before implementation. Uniqueness applies across aliases and generated codes.
- Expiration is optional, stored as a UTC instant, and enforced at request time. Specify behavior for past expiration, missing links, expired links, and alias conflicts in the API contract.
- Use a temporary redirect by default so clients do not permanently cache the destination. Define date-range boundaries, timezone, grouping, and behavior for invalid ranges in the analytics contract.
- Public analytics are visible to anyone who knows a code; random codes or aliases are not access control. Avoid collecting personal data by default. Abuse prevention and production security requirements need a separate scope decision.
- Links have no editing, deletion, ownership, or alias reuse in the initial scope. If these are later added, revisit cache invalidation, uniqueness, and consistency.

## Work items

1. Define measurable workloads and availability/latency objectives, API contracts, validation rules, error behavior, and analytics semantics. Document assumptions rather than treating user count as requests per second.
2. Set up the Micronaut and React/Vite projects, local PostgreSQL/Redis development environment, and automated build, lint, and architecture checks. Confirm any additional dependencies before adding them.
3. Implement and test link creation, shared-namespace uniqueness, bounded collision retries, and expiration rules with PostgreSQL persistence.
4. Implement and test redirects, Redis caching/fallback, cache expiry, and failure behavior.
5. Implement and test best-effort click recording and date-range analytics, including overload and database-failure behavior.
6. Build the minimal link-creation and analytics UI against the agreed API; include loading and error states.
7. Add operational documentation and run focused checks during development, followed by the full suite. Validate concurrency/uniqueness, expiration on cached entries, degraded operation, and representative load against agreed targets.

## Scaling and trade-offs to document

- Stateless application instances can scale horizontally, but each has its own lossy analytics buffer; PostgreSQL write throughput and Redis capacity remain potential bottlenecks.
- A single PostgreSQL uniqueness authority avoids duplicate codes but limits creation availability during a primary outage. Multi-region writes require a separate coordination or namespace design.
- Evaluate database indexing, connection limits, cache hit rate, hot keys, and read/write load before introducing replicas, partitioning, a durable queue, or preaggregation. A durable queue changes analytics guarantees and is a later design decision, not an implied property of this plan.
- Set actual capacity and latency goals, deployment topology, monitoring, recovery objectives, abuse controls, and analytics retention before making production-readiness or million-user claims.
how