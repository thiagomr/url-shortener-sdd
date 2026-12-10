---
status: done
created: 2026-12-10
---

# 006 · URL shortener observability stack

## Summary
Add application metrics, correlated flow logging, and a locally runnable Prometheus/Grafana observability stack to the URL shortener. The service will expose bounded, business-relevant metrics for HTTP traffic, redirects, and Kafka activity, while logs will make it possible to follow one link flow from request through redirect and analytics processing. Grafana will start with a provisioned dashboard covering the requested operational and business signals.

## Goals
- Expose scrapeable Prometheus metrics from the Micronaut service.
- Track request rate, errors, latency, successful redirects, and Kafka message activity with bounded labels.
- Provision Prometheus and Grafana in the existing local Docker Compose environment.
- Start Grafana with a configured Prometheus data source and dashboard panels for the requested signals.
- Correlate logs across URL creation, redirect lookup/response, click-event publication, and click-event consumption using a request/flow identifier.
- Make failures and important state transitions explicit in logs without logging destination URLs, request bodies, credentials, or other sensitive/unbounded data.

## Non-goals
- Production deployment, hosted monitoring, alert routing, authentication, TLS, or secret management for Grafana/Prometheus.
- Distributed tracing, OpenTelemetry, exemplars, or a new tracing backend.
- High-cardinality labels such as short codes, destination URLs, user agents, IP addresses, or request IDs in Prometheus metrics.
- Additional JVM, database, Redis, container-health, or infrastructure dashboard panels beyond the requested application and Kafka panels.
- Changing redirect, URL-management, analytics, persistence, or Kafka business behavior except where instrumentation must observe an existing outcome.

## Assumptions
- The existing root [compose.yml](/Users/thiago/Dev/url-shortener-sdd/compose.yml) remains the local infrastructure entry point and is extended rather than replaced.
- Prometheus and Grafana use official images pinned to an explicit major/minor-compatible version, persist data with named volumes, and are reachable on documented host ports that do not conflict with the current services.
- Grafana is provisioned declaratively from repository-controlled files: a Prometheus data source and one URL-shortener dashboard.
- The service exposes the Prometheus endpoint through the Micronaut metrics integration using the existing Java 21/Gradle setup; tests can disable or isolate the exporter without requiring Prometheus.
- HTTP metric labels use method, route template, response status, and bounded outcome categories. Kafka metrics use bounded operation/topic or result categories; no short code or request ID is a metric label.
- A request ID is accepted from a safe inbound header when present or generated otherwise, placed in logging MDC, returned in a response header where the existing HTTP boundary permits it, and cleared after request completion.
- Logs retain the current console-oriented Logback deployment shape unless a focused formatter change is needed; debug logging is configurable and disabled by default in normal operation.
- The requested dashboard panels are request rate, errors, latency, redirects, and Kafka messages, with PromQL queries that match the metric names and labels implemented by the service.

## Open questions
- None

## Phases

### Phase 1 · Instrument service metrics
Goal: expose tested, bounded Prometheus metrics for the existing HTTP, redirect, and Kafka flows without changing their business outcomes.

- [x] Add the Micronaut metrics/Prometheus dependencies and application configuration needed to expose a scrape endpoint, with test-safe defaults and a documented enable/disable override.
- [x] Define a small metrics contract and instrumentation boundary for HTTP request count, error count, request latency, successful redirects, and Kafka publish/consume attempts and outcomes; use only bounded route, method, status, outcome, and operation/topic labels.
- [x] Instrument the existing controller/service and Kafka publisher/consumer paths so success, client/server errors, redirect outcomes, and message success/failure are recorded exactly once per relevant operation without swallowing or replacing existing exceptions.
- [x] Add focused tests in the existing API test structure proving metric names, label bounds, redirect/error accounting, latency observation, Kafka success/failure accounting, and scrape-endpoint availability or explicit disabled behavior.
- [x] Document the metric names, label contract, scrape endpoint, and local verification command in [api/README.md](/Users/thiago/Dev/url-shortener-sdd/api/README.md).

**Done when:** a running API exposes the documented Prometheus series, a successful redirect and Kafka flow increment the expected counters, failures are observable without changing existing responses/retry behavior, and tests reject unbounded labels.

### Phase 2 · Correlate core-flow logging
Goal: make one request traceable through URL creation, redirect handling, click-event publication, and click-event consumption with explicit, configurable logs.

- [x] Add request-ID lifecycle handling at the HTTP boundary, including safe propagation/generation, MDC cleanup for pooled threads, and response-header behavior covered by focused tests.
- [x] Add structured, level-appropriate logs at the core flow boundaries with the request/flow ID and bounded fields such as operation, short-code hash or other non-sensitive identifier, result, event ID where available, and failure category; do not log destination URLs, credentials, bodies, or request metadata that is not required for troubleshooting.
- [x] Configure Logback/application properties so normal logs remain useful at info level and debug logs can be enabled for the full link flow without changing business behavior; ensure exception causes remain visible for failures.
- [x] Add tests for correlation propagation and cleanup, success/failure log coverage at the relevant boundaries, and the absence of sensitive/unbounded values from the chosen log fields.
- [ ] Document how to enable debug logging and how to search a complete flow by request/flow ID in the backend README.

**Done when:** a single create-or-redirect flow can be followed through its synchronous and Kafka boundaries using one correlation ID, failed stages identify the operation and cause, and request context does not leak between requests.

### Phase 3 · Provision Prometheus and Grafana locally
Goal: start a local observability stack with Prometheus scraping the API and Grafana displaying the requested metrics from a checked-in dashboard.

- [x] Extend [compose.yml](/Users/thiago/Dev/url-shortener-sdd/compose.yml) with Prometheus and Grafana services, health checks, named volumes, shared-network configuration, startup dependencies, and non-conflicting published ports; keep the scope local and do not add an application container.
- [x] Add repository-controlled Prometheus scrape configuration and Grafana provisioning files for the data source and URL-shortener dashboard, using the API's documented scrape address and stable PromQL queries.
- [x] Build dashboard panels for request rate, error rate/count, latency (including percentile or bucket-based views supported by the metric contract), redirect count, and Kafka message activity, with useful legends and time-window behavior.
- [x] Add Compose/config validation and focused documentation covering startup, health/status inspection, dashboard URL, scrape target verification, logs, stopping, and destructive volume reset; update root documentation and [api/README.md](/Users/thiago/Dev/url-shortener-sdd/api/README.md) where appropriate.
- [x] Validate the complete local path when Docker is available: Compose config succeeds, Prometheus becomes healthy and scrapes the API, Grafana becomes healthy, the provisioned dashboard loads, and generated traffic appears in each applicable panel.

**Done when:** one documented Compose command starts healthy Prometheus and Grafana, Prometheus reports the API target as up, Grafana loads the provisioned dashboard, and request/redirect/Kafka test traffic is visible in all five requested dashboard areas.

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Extend the existing local Compose environment only — the request is for local Prometheus/Grafana containers, not production deployment or application packaging.
- [upfront] Provision the Prometheus data source and dashboard — a fresh local stack should be useful without manual Grafana setup.
- [upfront] Use bounded metric labels — request IDs, short codes, URLs, and request metadata would create unbounded cardinality and undermine Prometheus reliability.
- [upfront] Use request-ID correlation through MDC — it provides end-to-end troubleshooting across synchronous code and Kafka logs without introducing distributed tracing.
- [upfront] Keep the dashboard to request rate, errors, latency, redirects, and Kafka messages — these are the explicitly requested observability outcomes; JVM and dependency panels remain out of scope.
- [upfront] Preserve existing business and failure behavior — instrumentation must observe outcomes and surface diagnostics, not turn analytics or monitoring failures into redirect/API behavior changes.
- [phase 1] Use Micrometer custom meters with route templates and bounded categorical labels — this keeps the contract explicit while avoiding short-code and request-ID cardinality.
- [phase 2] Use `X-Request-ID` with MDC and a bounded safe-character policy — it supports propagation without allowing arbitrary log-control values, and cleanup protects pooled threads.
- [phase 3] Scrape `host.docker.internal:8080` — the API remains a host-run Gradle application, so the local Compose stack does not add an out-of-scope application container.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
