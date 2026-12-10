---
status: done
created: 2026-12-10
---

# 002 · Local dependency containers

## Summary
Add a Docker Compose setup for running the URL shortener's real PostgreSQL and Redis dependencies locally. The setup will match the backend's existing default connection settings, persist local data across restarts, and expose readiness checks so developers can start the application against predictable services.

## Goals
- Start PostgreSQL and Redis with one documented local-development command.
- Keep container ports, credentials, database name, and connection URIs aligned with the existing backend defaults.
- Persist local dependency data across container restarts while retaining an explicit reset path.
- Expose health checks that identify when each dependency is ready for the application.
- Document starting, stopping, inspecting, and resetting the local dependency environment.

## Non-goals
- Containerizing the Micronaut API or React application.
- Adding production deployment manifests, orchestration, backups, monitoring, or secret management.
- Changing application persistence, cache behavior, migrations, runtime dependencies, or endpoint contracts.
- Replacing the existing H2-based automated test configuration with containers.

## Assumptions
- Docker and the Docker Compose plugin are installed on the developer's machine.
- A root-level `compose.yml` is the appropriate shared entry point for local infrastructure.
- Official PostgreSQL 16 and Redis 7 images are acceptable and will be pinned by major version.
- PostgreSQL uses host port 5432, Redis uses host port 6379, and the defaults remain `urlshortener` / `postgres` / `postgres`.
- Named volumes preserve PostgreSQL and Redis data; `docker compose down -v` is the documented destructive reset.
- The application continues to connect through `JDBC_URL`, `JDBC_USER`, `JDBC_PASSWORD`, and `REDIS_URI` as documented in `api/README.md`.

## Open questions
- None

## Phases

### Phase 1 · Run local PostgreSQL and Redis
Goal: deliver a documented, resettable Compose environment whose healthy services accept the backend's default connections.

- [x] Add a root-level `compose.yml` defining PostgreSQL 16 and Redis 7 services with the documented ports, database/user/password, named volumes, a shared network, restart behavior suitable for local development, and readiness health checks.
- [x] Configure the Compose services so PostgreSQL initialization and Redis availability match the backend's existing default `JDBC_URL` and `REDIS_URI` values, including service health dependencies without introducing application-container configuration.
- [x] Update `api/README.md` and the relevant root documentation with copy-pasteable commands to start in the background, inspect status/logs, stop without deleting data, and reset the named volumes; document the expected healthy state and connection defaults.
- [x] Document a focused validation procedure covering Compose configuration validity, published ports, health-check definitions, named volumes, and successful PostgreSQL/Redis readiness when Docker is available.

**Done when:** `docker compose config` validates the setup, `docker compose up -d` starts healthy PostgreSQL and Redis containers on the documented ports, the backend can use its existing default connection settings, and the documented volume reset removes local data.

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Use one root-level Compose file for dependency containers only — the request is to run the existing application locally against real PostgreSQL and Redis without expanding the app's packaging scope.
- [upfront] Pin official PostgreSQL 16 and Redis 7 images — stable major-version defaults provide reproducible local dependencies while avoiding production deployment concerns.
- [upfront] Preserve the existing ports and credentials — the backend already documents these defaults, so the container setup should require no application configuration changes.
- [upfront] Use named volumes plus an explicit `down -v` reset command — normal restarts preserve developer data, while destructive cleanup remains deliberate and discoverable.
- [upfront] Add readiness health checks — container startup completion alone does not prove that PostgreSQL or Redis can accept connections.
- [phase 1] Kept the Compose file limited to dependency services, so health checks expose readiness without adding an application container or changing its configuration.
- [phase 1] Used documented Docker Compose commands instead of adding a validation script — the local environment can be validated directly without maintaining another tool.
- [phase 1] Added Flyway's PostgreSQL database module after startup exposed Flyway's modular database support requirement; this keeps the existing PostgreSQL migration setup compatible with the local dependency.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
