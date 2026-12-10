---
status: done
created: 2026-12-10
---

# 003 · Frontend URL creation and management

## Summary
Replace the default Vite starter screen with a focused React interface for
creating and managing shortened URLs. The create flow will call the current
`POST /urls` API, while the manage and analytics experience will use clearly
labeled in-memory preview data because the backend does not yet expose list or
analytics endpoints. Keep the implementation modular, accessible, responsive,
and aligned with [docs/frontend-guidelines.md](../docs/frontend-guidelines.md).

## Goals
- Let a user submit a destination URL and optional name, receive a real short
  URL from the current API, and copy it.
- Provide clear validation, loading, success, copy, and retryable API-error
  states without losing entered values.
- Provide Create URL and Manage URLs destinations with responsive navigation.
- Let a user search, filter, select, and copy links created during the current
  browser session.
- Show selected-link preview analytics for 7, 30, and 90 day ranges with
  accessible text describing the mocked graph data.
- Keep successful API-created links in the current browser session's in-memory
  preview collection, while labeling analytics as preview data.
- Preserve the existing React/Vite setup and avoid adding dependencies or
  changing the backend API contract.

## Non-goals
- Adding backend list, analytics, click-ingestion, or API error-schema
  endpoints.
- Persisting frontend mock data across reloads or implementing authentication,
  accounts, ownership, editing, deletion, expiration management, or custom
  domains.
- Adding a routing library, charting library, icon library, or design system.
- Making analytics claims beyond the explicitly mocked preview values.
- Changing the existing Micronaut API or redirect behavior.

## Assumptions
- `VITE_API_BASE_URL` is used when defined; otherwise the frontend calls
  `http://localhost:8080`.
- The existing API response `{ code, destination, expiresAt }` is sufficient
  to build the creation success panel and a short URL from the current
  frontend origin.
- A name is frontend-only metadata for the current session because
  `POST /urls` currently accepts `destination`, `expiresAt`, and `alias`, but
  does not accept a link name.
- The session collection starts empty; successful API creations are prepended
  to it for the current browser session only.
- API failures preserve the form values, show an inline retryable error, and
  do not create a fabricated preview link.
- Existing project validation is `npm run lint` and `npm run build`; no
  frontend test runner is currently configured.
- The app may use local React state and custom SVG/CSS for navigation and the
  analytics graph; no new dependency is required.

## Open questions
- None

## Phases

### Phase 1 · Create and copy real short URLs
Goal: deliver a usable Create URL screen that validates input and creates a
short link through the current API.

- [x] Replace the Vite starter app in `app/src/App.tsx` with the Shortly shell
  and Create URL screen, including semantic headings, labeled destination and
  optional name fields, primary submit action, and a success panel.
- [x] Add a typed API client module under `app/src/` that resolves
  `VITE_API_BASE_URL` with the `http://localhost:8080` fallback, sends the
  current `POST /urls` request shape, parses the current response, and exposes
  explicit errors for non-success responses and unavailable requests.
- [x] Add create-form state and validation for required complete HTTP/HTTPS
  URLs, including submit loading state, preserved values on failure, inline
  retryable errors, success focus management, and `Create another` reset
  behavior.
- [x] Implement clipboard copy feedback for the generated short URL with an
  accessible live announcement and a usable fallback/error state when
  clipboard access is unavailable.
- [x] Replace starter styles in `app/src/App.css` and `app/src/index.css`
  with the guideline tokens, typography, spacing, focus states, responsive
  layout, and reduced-motion behavior needed by the create flow.

**Done when:** a user can submit a valid URL against the configured API,
see the returned short code in a success panel, copy it with announced
feedback, retry an API failure without losing input, and `npm run lint` plus
`npm run build` pass.

### Phase 2 · Manage session links with preview analytics
Goal: deliver a responsive Manage URLs screen that makes the absence of real
analytics explicit while supporting search, filtering, selection, copying,
and date-range changes.

- [x] Add typed preview analytics data under `app/src/` matching the
  guideline contract for links returned by the real creation API.
- [x] Extract focused React modules/components and hooks for shared
  navigation state, mock link collection state, search/status filtering,
  selected-link state, date-range state, and copy feedback; keep API and
  business-independent data transformations outside presentational components.
- [x] Build the Manage URLs summary cards, search/status toolbar, desktop
  table, mobile stacked cards, row selection, copy actions, and empty state
  with keyboard-accessible controls and non-color selected indicators.
- [x] Build the selected-link analytics panel with preview-data labeling,
  range controls, responsive SVG/CSS graph, metric summaries, and an
  accessible textual representation of the plotted dates and values.
- [x] Add the Create URL navigation action and ensure navigation preserves
  the intended local state behavior without introducing a routing dependency.

**Done when:** API-created links appear on Manage URLs, search and status
filters update immediately, selecting a row updates the preview metrics and
graph, range controls swap the mocked series, copy feedback is announced, and
the empty state offers a Create URL action.

### Phase 3 · Connect creation results and verify responsive UX
Goal: make the two screens behave as one coherent frontend and verify the
required accessibility and responsive interaction contract.

- [x] Connect successful Create URL responses to the in-memory Manage URLs
  collection, preserving the optional frontend name, deriving a short URL
  from the returned code, and assigning clearly marked preview analytics for
  the new item.
- [x] Add the shared desktop/mobile top navigation, menu open/close behavior,
  Escape handling, focus visibility, and close-after-selection behavior
  described in the frontend guidelines.
- [x] Add responsive and accessibility refinements for form errors, live
  regions, focus transitions, graph text alternatives, truncated destination
  tooltips, heading hierarchy, and controls below the 640px breakpoint.
- [x] Remove unused starter assets and imports, then validate the completed
  app with `npm run lint`, `npm run build`, and a focused manual browser pass
  covering creation success/failure, copying, navigation, filtering,
  selection, range changes, keyboard use, mobile layout, and reduced motion.

**Done when:** a successful creation appears at the top of Manage URLs during
the same session, both destinations meet the documented keyboard and
responsive behavior, and the lint/build/manual acceptance checks pass.

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Use the existing React/Vite setup with local state and no new
  dependencies — the requested UI can be implemented with small modules,
  hooks, CSS, and a lightweight accessible graph.
- [upfront] Call `POST /urls` through a typed client using
  `VITE_API_BASE_URL` with a localhost fallback — this consumes the current
  API without requiring backend or Vite proxy changes.
- [upfront] Keep Manage URLs and analytics backed by seeded in-memory preview
  data, augmented by successful creations for the current session — the
  backend has no list or analytics contract yet, and fabricated persistence
  would be misleading.
- [upfront] Preserve form values and show retryable errors for API failures —
  failed requests must not look like successful link creation.
- [upfront] Label all analytics as preview data — mocked metrics must not be
  presented as backend measurements.
- [phase 1] Keep the API client independent from React and throw typed
  `ApiError` instances for network, HTTP, and malformed-response failures so
  the form can preserve input and present retryable feedback.
- [phase 2] Use a small typed data module plus local filtering/transformation
  helpers instead of adding a state-management or chart dependency; the
  collection is session-only by design.
- [phase 3] Use a local `screen` state for navigation and a document-level
  Escape listener for the mobile menu, preserving the no-routing-dependency
  constraint while meeting the keyboard interaction contract.
- [phase 3] Keep link records exclusively from successful `POST /urls`
  responses and generate only analytics values locally; this prevents preview
  links from being presented as persisted backend records.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
