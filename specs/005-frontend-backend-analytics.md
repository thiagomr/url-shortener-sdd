---
status: done
created: 2026-12-10
---

# 005 · Frontend-backend analytics integration

## Summary
Connect the existing React application to the backend's persisted URL and click
analytics data instead of session-only preview records. Add a public,
bounded recent-links API so Manage URLs can load links after refresh, then
display real click totals and UTC daily buckets for the selected link. Close
the integration gaps around names, loading and failure states, stale
selection, local configuration, accessibility, and contract documentation.

## Goals
- Persist the optional link name entered in the frontend and return it from
  URL creation and recent-link responses.
- Expose a public recent-links endpoint ordered newest first with a bounded
  `limit`/`offset` query contract and total count.
- Load recent links and per-link analytics through typed frontend API
  functions, using real backend values rather than preview analytics.
- Show useful loading, empty, retryable error, and stale-selection states
  without losing the existing create flow.
- Preserve responsive and keyboard-accessible Manage URLs behavior while
  replacing preview-only metrics with backend-supported data.
- Document the new endpoint contracts, eventual consistency, and local
  frontend/backend configuration.

## Non-goals
- Authentication, authorization, ownership, private links, or user accounts.
- Editing, deleting, expiring, or bulk-managing links.
- Returning arbitrary analytics dimensions, returning-visitor rates, change
  percentages, real-time push updates, exports, or charting dependencies.
- Replacing Kafka, changing click-event semantics, or making analytics
  strongly consistent with redirects.
- Adding a new frontend state-management or testing dependency.

## Assumptions
- The unauthenticated application may expose the recent-link list publicly,
  consistent with the existing public redirect and analytics endpoints.
- Recent links use `GET /urls?limit=20&offset=0`, are ordered by newest
  creation first, and return link items plus a total count; the frontend
  initially renders the first page.
- `name` is optional persisted URL metadata and is accepted by `POST /urls`;
  existing records without a name remain valid.
- The backend list item includes the short code, destination, optional name,
  creation time, expiration time, and click total; click totals are eventually
  consistent because Kafka consumption is asynchronous.
- Frontend analytics requests use the existing `GET /{code}/analytics`
  contract with inclusive UTC `from`/`to` dates and map daily buckets into the
  existing range controls.
- Unsupported preview metrics are removed from the UI rather than replaced
  with fabricated values.
- Existing local defaults remain the source of truth: the API listens on
  `localhost:8080` and the frontend uses `VITE_API_BASE_URL` when supplied.
- Existing validation commands remain `npm run lint`, `npm run build`, and the
  API Gradle test/check tasks; no frontend test runner is currently configured.

## Open questions
- None

## Phases

### Phase 1 · Serve persisted recent links
Goal: provide a tested backend contract that creates named URLs and returns a
bounded, newest-first recent-link collection with current click totals.

- [x] Extend the URL domain, create request/response mapping, persistence
  schema, and JDBC repository to store and read an optional `name` and
  creation timestamp without breaking existing unnamed records or redirects.
- [x] Add a public `GET /urls` controller contract with validated
  `limit`/`offset` bounds, newest-first ordering, total count, and explicit
  error mapping for invalid query values and repository failures.
- [x] Add a list response that includes each link's code, destination, name,
  created/expiration timestamps, and persisted analytics click total without
  coupling URL business logic to Kafka internals.
- [x] Add focused domain, repository, and HTTP tests for named and unnamed
  creation, ordering, pagination boundaries, empty results, invalid
  pagination, and click-count representation; update the API README with
  request and response examples.

**Done when:** `POST /urls` can persist an optional name and `GET /urls`
returns a bounded newest-first response with total count and click totals, with
tests passing for valid, empty, and invalid requests.

### Phase 2 · Load real analytics in Manage URLs
Goal: replace session-only preview data with backend-backed recent links and
real per-link analytics while retaining a coherent create-to-manage flow.

- [x] Add typed frontend API functions and response guards for recent links
  and `GET /{code}/analytics`, including explicit HTTP, network, and malformed
  response errors and the configured API base URL.
- [x] Refactor the URL collection hook and app flow so Manage URLs fetches the
  first recent-link page on entry/refresh, successful creation records are
  reconciled with the backend response, and selection remains valid when data
  changes.
- [x] Replace preview analytics in `AnalyticsPanel` with the selected
  link's real total and UTC daily buckets for the 7/30/90-day ranges,
  including a clear eventual-consistency label and an accessible textual
  representation of the plotted values.
- [x] Remove preview-only returning-rate/change metrics and any fabricated
  seeded link records, preserving search, status filtering, copy behavior,
  responsive layouts, and the empty-state Create URL action.
- [x] Add loading, empty, retryable error, and no-analytics-data states for
  Manage URLs and the analytics panel without discarding the user's current
  selection or create-form values.

**Done when:** after a reload, Manage URLs displays backend links; selecting a
link requests its real analytics, date ranges change the inclusive UTC query,
real totals/daily points render accessibly, and API failures offer retry
without showing preview or fabricated records.

### Phase 3 · Close integration and UX gaps
Goal: make the cross-layer flow reliable in local development and verify the
documented behavior end to end.

- [x] Add or refine CORS/local API configuration and environment
  documentation so the Vite app can call the Micronaut API in the supported
  development setup without weakening backend endpoint validation.
- [x] Handle refresh races, duplicate/reordered responses, selected-link
  disappearance, analytics request cancellation or stale responses, and
  pagination limits with explicit user-visible behavior.
- [x] Add focused frontend behavior coverage using the repository's available
  validation approach, plus backend/API integration coverage for list data
  joined with asynchronously consumed click analytics; do not add a test
  framework unless the existing project requires it.
- [x] Update root and API documentation with the list and analytics contracts,
  public exposure, pagination semantics, UTC date behavior, eventual
  consistency, local startup/configuration, and known unsupported metrics.
- [x] Run `npm run lint`, `npm run build`, the API test suite, and a manual
  browser pass covering create, refresh, list empty/error/retry, selection,
  analytics range changes, copy, keyboard navigation, and responsive layout.

**Done when:** the documented local stack supports a create-to-refresh-to-
analytics workflow, stale or failed requests do not corrupt the displayed
selection, the browser flow remains accessible and responsive, and all
frontend/backend validation checks pass.

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Use a public `GET /urls` endpoint with a default page of 20
  newest-created records — the current app has no identity boundary, and a
  bounded page avoids unbounded responses while supporting recent-link UX.
- [upfront] Persist the optional frontend name — the current UI already
  collects and displays it, and backend-backed lists must preserve that user
  input across reloads.
- [upfront] Use the existing analytics endpoint and show only total clicks and
  UTC daily buckets — these are the backend's supported measurements; preview
  returning-rate and change values would be misleading.
- [upfront] Keep analytics eventually consistent and label that state — click
  events are intentionally asynchronous through Kafka, so the UI must not
  imply immediate totals after a redirect.
- [upfront] Preserve the current no-new-dependency frontend architecture —
  typed API functions, hooks, local transformations, and existing CSS are
  sufficient for this integration.
- [phase 1] Kept click totals in the repository's recent-list projection rather
  than the URL domain record, so URL business logic remains independent of
  analytics storage while the SQL query still returns persisted totals.
- [phase 2] Treat a successful create response as the optimistic first list item
  and reconcile it on the next refresh by code, preserving the create-to-manage
  flow without retaining preview analytics.
- [phase 3] Used lint/build plus the available browser smoke path instead of
  adding a frontend test runner, honoring the no-new-testing-dependency scope.
- [phase 3] Added Recharts for the analytics visualization after review of the
  initial CSS-only chart; a responsive line chart provides clearer trends,
  tooltips, and range scaling without changing the backend contract.
- [phase 3] Added React Router for the create/manage screens so browser reloads
  preserve the selected route instead of resetting to the create screen.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
