---
status: done
created: 2026-12-10
---

# 001 · URL shortening backend

## Summary
Build the MVP backend for creating and redirecting shortened URLs in the existing Java 21/Micronaut application. PostgreSQL will be the source of truth for URL records and the uniqueness authority, while Redis will provide a read-through cache for low-latency redirects. The generator will produce seven-character, case-sensitive alphanumeric codes using secure randomness and bounded collision retries.

## Goals
- Create short URLs for valid HTTP and HTTPS destinations and return their generated code.
- Support optional expiration and caller-provided aliases under the same namespace as generated codes.
- Redirect active codes quickly through Redis, with PostgreSQL fallback when the cache misses or is unavailable.
- Enforce seven-character alphanumeric generated codes and database-backed uniqueness.
- Keep URL, redirect, and generator business rules modular and independently testable.
- Make missing, expired, invalid, and conflicting requests observable through explicit API responses.

## Non-goals
- User accounts, authentication, ownership, permissions, or private links.
- Click analytics, event recording, reporting, or date-range queries.
- Link editing, deletion, alias reuse, or destination mutation after creation.
- Production deployment automation, multi-region writes, or horizontal-scaling infrastructure.
- Deterministic hashing of destination URLs as the code-generation strategy.
- Abuse prevention, rate limiting, custom domains, or security policy beyond input validation.

## Assumptions
- The existing `api/` Gradle project remains the backend application boundary and targets Java 21 with Micronaut 4.
- PostgreSQL and Redis are available through local development configuration; their connection details are environment-configurable rather than hard-coded.
- Generated codes use the case-sensitive alphabet `[A-Za-z0-9]`, giving the generator the full seven-character alphanumeric space.
- Aliases use the same seven-character alphanumeric format and share one case-sensitive namespace with generated codes; an alias collision is reported instead of silently replacing an existing link.
- Destination URLs accept only `http` and `https`, and expiration is an optional UTC instant. A past expiration is rejected at creation time.
- A temporary HTTP 302 redirect is the default for active links. Missing and expired codes return 404 responses.
- Cache entries are only populated from successful lookups, and their TTL never extends beyond the link expiration.
- The database remains the authority during cache misses and Redis failures. A valid cached entry may continue redirecting during a PostgreSQL outage, but uncached links may be unavailable.
- No analytics are recorded in this MVP, so redirects do not need an asynchronous click-write path.

## Open questions
- None

## Phases

### Phase 1 · Persist and create short URLs
Goal: deliver a working create-link endpoint backed by PostgreSQL and a tested seven-character code generator.

- [x] Define the URL record schema, migration, repository interface, and PostgreSQL adapter under the URL module, including a unique constraint covering generated codes and aliases.
- [x] Implement the generator module with secure random `[A-Za-z0-9]` output, exactly seven characters per generated code, and bounded retry behavior for database uniqueness collisions.
- [x] Implement URL creation validation and the HTTP contract for destinations, optional expiration, aliases, conflict responses, and successful creation; keep validation and creation rules in framework-independent business code.
- [x] Add focused unit tests for code shape, randomness-independent invariants, validation, expiration, alias conflicts, and collision exhaustion, plus an integration test proving persistence and the shared namespace.

**Done when:** a valid create request persists one URL and returns a seven-character alphanumeric code, invalid input is rejected explicitly, and duplicate aliases/codes cannot be persisted.

### Phase 2 · Redirect active links
Goal: provide the complete redirect path using PostgreSQL as the initial lookup source, including expiration enforcement.

- [x] Implement the redirect module and endpoint that loads a code, checks expiration at request time, and returns a temporary redirect for active links.
- [x] Define and implement explicit 404 behavior for unknown and expired codes without exposing persistence details through the HTTP contract.
- [x] Add tests covering active redirects, unknown codes, expired records, boundary-time expiration, and database lookup failures.

**Done when:** an active code returns HTTP 302 with the stored destination, while unknown and expired codes return the documented 404 response.

### Phase 3 · Add low-latency Redis caching and resilience
Goal: make redirects cache-first without weakening expiration or database uniqueness guarantees.

- [x] Add Redis configuration and a redirect cache adapter that caches successful URL lookups with a TTL bounded by the remaining expiration time.
- [x] Integrate cache hit, cache miss, population, and Redis-error fallback behavior into the redirect flow; check expiration on every lookup, including cache hits.
- [x] Add focused tests for cache hits, misses, bounded TTLs, expired cached entries, Redis outages, PostgreSQL fallback, and valid cached redirects during a database outage.
- [x] Document local PostgreSQL/Redis setup, endpoint contracts, configuration variables, and the rationale for secure random codes over destination hashing.

**Done when:** repeated active redirects can be served from Redis, misses fall back to PostgreSQL and populate the cache, expired entries never redirect, and Redis failures do not prevent uncached PostgreSQL-backed redirects.

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Use secure random seven-character case-sensitive alphanumeric codes, with PostgreSQL uniqueness and bounded retries — it avoids leaking or coupling codes to destination URLs and keeps generation independent of URL length or content.
- [upfront] Treat PostgreSQL as the uniqueness authority and share one namespace between aliases and generated codes — application-only checks and cache state cannot safely enforce uniqueness under concurrency.
- [upfront] Add Redis as a read-through redirect cache with PostgreSQL fallback — redirects prioritize latency while retaining a source-of-truth path when the cache is cold or unavailable.
- [upfront] Enforce expiration on every redirect lookup and cap cache TTL by expiration — caching must not extend the user-visible lifetime of a link.
- [upfront] Use temporary 302 redirects — clients should not permanently cache destinations while link lifecycle behavior is still limited to creation and expiration.
- [phase 3] Use a 24-hour cache TTL for links without expiration — non-expiring records need a bounded operational TTL while expiring records use their remaining lifetime.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
