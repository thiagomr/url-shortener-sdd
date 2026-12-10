# URL Shortener

> **Portfolio project:** a compact, end-to-end system for demonstrating
> pragmatic architecture, explicit trade-offs, testing, local infrastructure,
> and observability. It is not presented as production-ready software.

This project was entirely developed using a Spec-Driven Development (SDD)
workflow with [spec-sous](https://github.com/thiagomr/spec-sous). The features
were defined as specifications first, then implemented phase by phase with
their acceptance criteria and design decisions kept alongside the code.

This repository contains a URL shortener built with a React/Vite frontend and a
Java 21/Micronaut API. Links are stored in PostgreSQL, redirects use Redis as a
read-through cache, and click analytics cross an asynchronous Kafka boundary
before being persisted and queried. Prometheus and Grafana provide a local
observability stack.

<img width="1170" height="845" alt="Screenshot 2026-12-10 at 11 57 11" src="https://github.com/user-attachments/assets/fa18a642-ec71-4476-9d02-33f8d1c8edaa" />
<img width="1200" height="860" alt="Screenshot 2026-12-10 at 11 57 57" src="https://github.com/user-attachments/assets/9cec79cb-eb58-4194-a797-57094090db1e" />


## What it demonstrates

- Framework-independent URL and redirect business rules.
- Secure random seven-character codes and one PostgreSQL-enforced namespace
  for generated codes and aliases.
- Cache-first redirects with expiration checks and database fallback.
- Best-effort asynchronous click publication, at-least-once consumption, and
  idempotent analytics persistence.
- A typed React UI for creating, listing, copying, and inspecting links.
- Bounded Prometheus metrics, request correlation, and a provisioned Grafana
  dashboard.
- Focused backend tests, frontend lint/build checks, and reproducible local
  dependencies.

See the [current architecture](docs/architecture.md) for the component and
flow diagrams, API contracts, main decisions, guarantees, failure modes, and
known limitations.

## Repository map

| Path | Purpose |
| --- | --- |
| [`api/`](api/) | Micronaut API, domain rules, persistence, caching, Kafka analytics, and tests |
| [`app/`](app/) | React/Vite frontend |
| [`docs/architecture.md`](docs/architecture.md) | Canonical current-system architecture and decisions |
| [`docs/frontend-guidelines.md`](docs/frontend-guidelines.md) | Frontend interaction and accessibility guidance |
| [`specs/`](specs/) | Phase-by-phase implementation history and acceptance criteria |
| [`observability/`](observability/) | Prometheus and Grafana configuration |
| [`compose.yml`](compose.yml) | Local PostgreSQL, Redis, Kafka, Prometheus, and Grafana stack |

The specs are retained as historical design records. When they differ from
the current implementation, the architecture document and component READMEs
describe the current state.

## Run locally

### 1. Start dependencies

From the repository root:

```sh
docker compose up -d
docker compose ps
```

Wait for the services to report `healthy` before starting the API. Inspect
startup output with:

```sh
docker compose logs -f postgres redis kafka
```

The local endpoints are:

- PostgreSQL: `localhost:5432`, database `urlshortener`
- Redis: `localhost:6379`
- Kafka: `localhost:9092`
- Kafka UI: http://localhost:8081
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000

### 2. Start the API and frontend

In one terminal:

```sh
cd api
./gradlew run
```

In another:

```sh
cd app
npm install
npm run dev
```

The frontend uses `http://localhost:8080` by default. Override it with
`VITE_API_BASE_URL` when needed:

```sh
VITE_API_BASE_URL=http://localhost:8080 npm run dev
```

The API and frontend contracts are documented in
[`api/README.md`](api/README.md) and [`app/README.md`](app/README.md).

### 3. Stop or reset local services

Stop containers while retaining local data:

```sh
docker compose down
```

Remove named volumes and reset local application/observability data:

```sh
docker compose down -v
```

The default local credentials and Grafana settings are for development only.
Do not reuse them in a deployed environment.

## Validate

Backend tests and checks:

```sh
cd api
./gradlew test
./gradlew check
```

Frontend lint and production build:

```sh
cd app
npm run lint
npm run build
```

When the API is running, verify metrics with:

```sh
curl http://localhost:8080/prometheus
```

### Run a small API workload

With the API running, create a few links and send concurrent, read-heavy
traffic for 30 seconds:

```sh
node scripts/stress.mjs
```

The script uses only built-in Node.js APIs. By default it creates five
links with `POST /urls`, then uses 10 workers for redirects, with one
`GET /urls` request every 20 reads. Adjust the bounded workload when needed:

```sh
node scripts/stress.mjs \
  --base-url http://localhost:8080 \
  --links 10 \
  --duration 60 \
  --workers 20
```

It does not follow redirects, so successful redirect reads are counted as
HTTP `302` responses. Stop it with `Ctrl-C`; links created by the run remain
in the local database.

## Scope and limitations

This portfolio implementation intentionally has no accounts, authentication,
ownership, private links, rate limiting, abuse prevention, custom domains,
editing, deletion, or production deployment automation. Link creation and
analytics are public to anyone who knows a code. Click analytics are
eventually consistent, and a redirect can succeed even when its analytics
publication fails. Capacity, recovery objectives, retention, and production
security controls are not claimed.
