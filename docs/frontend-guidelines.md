# URL Shortener Frontend Guidelines

This document defines the first frontend direction for the URL shortener. It is
an implementation guide for the React app, not a backend contract. The initial
experience should feel calm, direct, and trustworthy: a user should be able to
create a short URL in a few seconds and understand how existing links perform
without learning an analytics product.

## Product principles

1. **One obvious next action**: every screen has one dominant action.
2. **Useful by default**: show the information needed for the current task
   before exposing secondary controls.
3. **Compact, not cramped**: use generous page spacing and dense data tables
   only where comparison is useful.
4. **Honest analytics**: mocked analytics must be clearly treated as preview
   data until a real analytics source exists.
5. **Accessible interaction**: all actions must work with a keyboard and have a
   visible focus state.

## Information architecture

The app has two primary destinations in a compact top navigation:

| Destination | Purpose | Primary action |
| --- | --- | --- |
| Create URL | Create a short URL from a long destination | `Shorten URL` |
| Manage URLs | Find links, copy them, and inspect performance | `Create URL` |

Use the application name, **Shortly**, as the logo/brand mark at the left of
the top bar. The active destination is indicated by a filled or underlined
navigation state, not by color alone.

The initial prototype can model navigation with local React state. A later
implementation may map the destinations to routes without changing the visual
or interaction contract.

## Visual system

### Tone

Use a light, neutral canvas with one saturated accent. The visual hierarchy
should come from contrast, scale, and spacing rather than multiple bright
colors.

Suggested tokens:

| Token | Suggested value | Use |
| --- | --- | --- |
| `--color-canvas` | `#F7F8FA` | App background |
| `--color-surface` | `#FFFFFF` | Cards, table, top bar |
| `--color-surface-muted` | `#F1F3F5` | Input fills, table header, badges |
| `--color-text` | `#17202A` | Headings and primary content |
| `--color-text-muted` | `#667085` | Supporting text and metadata |
| `--color-border` | `#E4E7EC` | Dividers and control borders |
| `--color-accent` | `#5B5BD6` | Primary actions and selected states |
| `--color-accent-hover` | `#4747B8` | Hover/pressed primary actions |
| `--color-success` | `#16805B` | Successful creation and positive metrics |
| `--color-danger` | `#C43D4B` | Validation and destructive errors |
| `--color-focus` | `#8B8CF0` | Keyboard focus ring |

Use a system sans-serif stack for the interface:
`Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif`.
Use a monospace stack only for URLs and short codes.

### Type scale

| Style | Size / line height | Use |
| --- | --- | --- |
| Page title | 32px / 40px, semibold | Main heading |
| Section title | 20px / 28px, semibold | Card and panel headings |
| Body | 15px / 24px, regular | Descriptions and table content |
| Label | 13px / 18px, medium | Form labels and controls |
| Caption | 12px / 16px, regular | Metadata, timestamps, helper text |
| URL/code | 14px / 20px, medium | Long URLs and short links |

On screens narrower than 640px, reduce the page title to 26px / 34px and keep
body text at least 14px.

### Layout and surfaces

- The app content has a maximum width of `1180px`, centered with `24px` side
  padding on desktop.
- The top bar is full width; its inner content uses the same maximum width.
- Use an 8px spacing base. Common values are `8`, `12`, `16`, `24`, `32`, and
  `48px`.
- Cards use a `12px` radius, a 1px border, and a subtle shadow only when the
  card needs separation from the canvas.
- Buttons and inputs use an `8px` radius and a minimum height of `40px`.
- Do not use rounded pills for ordinary buttons. Reserve pill styling for
  status badges and date-range filters.

### Buttons and controls

- The primary button uses the accent color with white text.
- Secondary actions use a white surface with a border.
- Tertiary actions are text/icon buttons and should not compete with the
  primary action.
- Every icon-only action needs an accessible label and a tooltip/title on
  desktop.
- Destructive actions are out of scope for the first version. Do not add a
  delete action to the table until its behavior is specified.

## Shared top navigation

### Desktop

```text
+--------------------------------------------------------------------------+
| Shortly                         Create URL       Manage URLs     [avatar] |
+--------------------------------------------------------------------------+
```

- Height: approximately `64px`.
- Brand is left aligned and uses the text mark plus a small link/arrow symbol.
- Navigation items sit beside the brand, with the active item emphasized.
- Keep account/profile controls visually quiet; authentication is not part of
  this guideline.

### Mobile

```text
+--------------------------------------+
| Shortly                         [≡]  |
+--------------------------------------+
```

The menu button opens a simple vertical menu. It must close after selecting a
destination or pressing `Escape`. Avoid a complex drawer for this initial
experience.

## Screen 1: Create URL

### Goal

Let a user paste a destination URL, optionally name it for recognition, and
receive a short link that is immediately ready to copy.

### Layout

```text
Create a short URL
Turn a long link into something easy to share.

+--------------------------------------------------------------------------+
| Destination URL *                                                        |
| [ https://example.com/a-long-page...                          ]          |
|                                                                          |
| Link name (optional)                                                     |
| [ Campaign landing page                                      ]           |
|                                                                          |
|                                                  [Shorten URL]           |
+--------------------------------------------------------------------------+

Recent links                                             View all links ->
+--------------------------------------------------------------------------+
| /spring-sale       Campaign landing page     128 clicks       2 min ago |
| /docs              Product documentation      64 clicks       Yesterday  |
+--------------------------------------------------------------------------+
```

The form should be the visual focus. Recent links are optional supporting
content and should not prevent the form from fitting comfortably above the
fold on desktop.

### Fields and content

- **Destination URL**: required text input. Placeholder:
  `https://example.com/your-long-url`.
- **Link name**: optional text input. Placeholder:
  `e.g. Spring campaign`.
- Helper text below the destination field:
  `Paste the full URL you want to redirect visitors to.`
- Primary button label: `Shorten URL`.
- While submitting, change the label to `Creating...` and disable the form
  controls to prevent duplicate submissions.

### Validation and feedback states

| State | Behavior |
| --- | --- |
| Empty submit | Mark the destination field invalid and show `Enter a URL to continue.` |
| Invalid URL | Show `Use a complete URL, including https://.` |
| Valid submit | Show a success panel with the generated short URL |
| Submit failure | Keep entered values and show an inline error with a retry action |
| Copy success | Change the copy button label to `Copied` briefly and announce it |

Validation should happen on submit and, after an invalid submit, when the user
leaves the field. Do not reject a valid URL because of URL length or analytics
metadata that the frontend cannot verify.

### Success panel

After a successful mocked creation, replace or append below the form:

```text
Your short URL is ready
Share this link anywhere.

+--------------------------------------------------------------------------+
| shortly.app/spring-sale                              [Copy link]          |
| Redirects to: example.com/landing-page                                    |
+--------------------------------------------------------------------------+

[Create another]
```

The short code can be deterministic mock data such as `spring-sale` when a
name is supplied, or `go-8f3k2` when it is not. The UI should not imply that
the code has been persisted by a real backend.

### Local interaction flow

1. User enters a destination URL and optional name.
2. User submits the form.
3. The UI shows the loading state, then a mocked success response.
4. The new link appears in the success panel and at the top of recent links.
5. `Copy link` writes the full short URL to the clipboard when available.
6. `Create another` clears the form and returns focus to the destination field.

## Screen 2: Manage URLs and analytics

### Goal

Give users a quick overview of their links, then let them select one link to
understand its performance over a chosen date range.

### Page layout

```text
Manage URLs                                      [Create URL]
Track, search, and understand your shared links.

+----------------+  +----------------+  +----------------+
| Total links    |  | Total clicks  |  | Click rate     |
| 12             |  | 4,892         |  | +18.4%         |
+----------------+  +----------------+  +----------------+

[ Search links...                                      ] [All status v]

+--------------------------------------------------------------------------+
| Short link       Name                 Clicks   Created       Actions     |
| shortly.app/...  Spring campaign      1,248    Dec 08        [copy] [>]  |
| shortly.app/...  Product docs           892    Dec 02        [copy] [>]  |
| shortly.app/...  Partner launch         417    Nov 28        [copy] [>]  |
+--------------------------------------------------------------------------+

Selected: Spring campaign
+--------------------------------------------------------------------------+
| 1,248 clicks     42% returning     +18.4% vs previous period             |
|                                  [7 days] [30 days] [90 days]             |
|                                                                          |
|                         /\        /\                                     |
|             /\         /  \  /\  /  \                                    |
|____/\______/  \_______/    \/  \/    \________                            |
|                                                                          |
| Dec 01                         Dec 08                         Dec 10      |
+--------------------------------------------------------------------------+
```

On initial load, select the first link if data exists. If there are no links,
show an empty state with a `Create your first URL` action instead of an empty
table and graph.

### Summary cards

Show three cards above the table:

- **Total links**: count of links in the current mocked collection.
- **Total clicks**: sum of clicks in the selected or overall collection.
- **Click rate**: a mocked comparison percentage, with a small `vs previous
  period` caption.

The cards are informative, not interactive. Use a positive color only for a
positive change; do not color the total values as if they were status labels.

### Toolbar and table

- Search matches the short code, destination URL, and optional name.
- Status filter options may be `All`, `Active`, and `Expired`, even if the
  first mock dataset contains only active links.
- Table columns: short link, name/destination, clicks, created date, and
  actions.
- Keep short links in monospace and truncate long destinations with a visible
  tooltip or accessible full value.
- The copy action copies the full short URL and briefly changes to `Copied`.
- Selecting a row or its detail action updates the analytics panel without
  navigating away.
- Use a visible selected-row background and a non-color indicator such as a
  leading border or `aria-selected`.
- On mobile, convert each row into a stacked card while preserving the same
  fields and actions.

### Analytics detail panel

The detail panel is shown below the table on desktop and below the selected
card on mobile. It contains:

1. Selected link name and full destination.
2. Three compact metrics: clicks, returning visitors, and change vs the
   previous period.
3. Date-range controls: `7 days`, `30 days`, and `90 days`.
4. One responsive line or area graph.
5. A plain-text summary such as `Most traffic arrived on Dec 08`.

The graph is a communication aid, not a precise reporting tool. Include
accessible text describing the range and values, either as a visually hidden
data table or as a summary adjacent to the chart. Do not rely on hover-only
tooltips.

### Mock data contract

Use a local typed collection shaped like:

```ts
type MockUrl = {
  id: string
  shortCode: string
  destination: string
  name?: string
  status: 'active' | 'expired'
  createdAt: string
  clicks: number
  analytics: {
    range: '7d' | '30d' | '90d'
    points: Array<{ date: string; clicks: number }>
    returningRate: number
    changePercent: number
  }[]
}
```

The exact values are not product behavior. They only need to be internally
consistent enough that filtering, selecting, copying, and changing ranges are
credible during UI development. Label the analytics area with `Preview data`
or equivalent helper text until a real source is connected.

### Local interaction flow

1. The page loads the mocked links and selects the first link.
2. Search and status filters update the visible list immediately.
3. Selecting a row updates the detail panel and preserves the current range.
4. Selecting a date range swaps the selected link's mocked point series and
   metrics.
5. Copying a row's short URL gives immediate feedback without changing
   selection.
6. Selecting `Create URL` moves to the creation screen.

## Responsive behavior

### Breakpoints

Use behavior-based breakpoints rather than device-specific assumptions:

- **Small**: below `640px`. Stack form and metrics, collapse navigation, turn
  table rows into cards, and make primary actions full width where helpful.
- **Medium**: `640px` to `959px`. Keep the top navigation visible when space
  allows, use two-column metric cards, and allow the table to scroll
  horizontally only as a last resort.
- **Large**: `960px` and above. Use the centered content container, full table,
  and side-by-side controls where they improve scanability.

Do not hide important data at smaller sizes. Reorder content so the selected
link's identity and key metrics remain above the graph.

## Accessibility requirements

- Use one `h1` per screen and a logical heading hierarchy.
- Associate every label and helper/error message with its form control.
- Move focus to the success panel after creation, and to the destination input
  after `Create another`.
- Keep keyboard focus visible with a 2px focus ring and sufficient contrast.
- Use buttons for actions and links for navigation; do not use clickable
  non-interactive containers.
- Announce copy success and form errors through an appropriate live region.
- Give the graph a meaningful accessible name and provide its data in text.
- Ensure text and controls meet WCAG AA contrast targets.
- Respect `prefers-reduced-motion`; transitions must not be required to
  understand state changes.

## Implementation boundaries

This guideline intentionally does not define:

- Authentication, teams, permissions, or account settings.
- Link deletion, editing, expiration configuration, or custom domains.
- Real analytics ingestion, attribution, or event definitions.
- API error schemas or persistence behavior.
- A charting library, routing library, icon library, or design-system package.

The first implementation should use the existing React/Vite setup and local
mock data. Any new dependency or change to the API contract should be proposed
separately before implementation.
