---
name: spec
description: Write a feature spec as a single phased markdown file with testable checkbox tasks, saved to specs/NNN-name.md. Use when the user runs /spec, or asks to plan, specify, scope, or break down a feature, change, or piece of work before implementing it. Do not implement anything; implementation is done by /cook.
---

# /spec — write the recipe

Turn the user's input into **one file**: `specs/NNN-<slug>.md`. Plan only. Never write application code in this skill.

## Step 1 — Load context

1. Read `CONTEXT.md` if it exists. If it does not, continue, and mention at the end that `/prep` would improve results.
2. List the filenames in `specs/` to identify possible matches. Read an existing spec only when its filename or an explicit reference makes it a plausible continuation or duplicate; do not load the contents of unrelated specs.
3. Search the codebase for the areas the feature touches. Answers found here are never asked as questions.

## Step 2 — Size check

Classify the request:

| Size | Signal | Action |
|---|---|---|
| **Trivial** | One file, a few lines, no design choices | Tell the user a spec is not needed and offer to just do it. Stop. |
| **Small** | One concern, 1 phase, under ~6 tasks | 0 questions. State assumptions, write a 1-phase spec. |
| **Normal** | Multiple concerns or files | Interview (Step 3), then spec. |
| **Large** | Several independent capabilities | Propose splitting into separate specs, one per capability. Write only the first unless the user says otherwise. |

## Step 3 — Interview (bounded)

Rules, in order of importance:

1. **Ask only what you cannot answer** from `CONTEXT.md`, the code, or the user's input.
2. **Maximum 5 questions**, sent in **one message**, numbered.
3. **Every question has a recommended default** in the form `Default: …`. Tell the user they can reply "defaults" to accept all.
4. Prefer questions that change scope, data shape, or user-visible behavior. Skip naming, styling and other things that can be an assumption.
5. Anything non-blocking becomes a line under **Assumptions** in the spec instead of a question.

**Second round:** allowed only if the answers revealed a true blocker, meaning you cannot write testable tasks without it. Maximum 5 more questions, same format. Never run a third round; record the remaining unknowns under **Open questions** and proceed.

After the answers arrive, do not ask for confirmation to start writing.

## Step 4 — Number and name

Compute the number with the shell, do not guess:

```bash
mkdir -p specs
last=$(ls specs | grep -E '^[0-9]{3}-.*\.md$' | sort | tail -1 | cut -c1-3 | sed 's/^0*//')
next=$(printf "%03d" $(( ${last:-0} + 1 )))
```

Slug: lowercase kebab-case, 2–4 words, describes the outcome (`password-reset-flow`, not `feature`). File: `specs/${next}-<slug>.md`.

## Step 5 — Write the spec file

Use exactly this template. Keep every heading, even if a section holds only "None".

```markdown
---
status: draft
created: YYYY-MM-DD
---

# NNN · <Feature name>

## Summary
2–4 sentences: what is being built and why.

## Goals
- Observable outcomes the user cares about.

## Non-goals
- What this spec deliberately does not cover.

## Assumptions
- Things taken as true without asking. The user can correct these by editing this file.

## Open questions
- Only unresolved items that do not block the phases below. "None" if empty.

## Phases

### Phase 1 · <Name>
Goal: one sentence describing the working slice this phase delivers.

- [ ] Task (specific, testable, names the files or modules involved when known)
- [ ] Task

**Done when:** an observable check (a test passes, an endpoint returns X, a screen shows Y).

### Phase 2 · <Name>
...

## Decisions
<!-- Filled by /spec for upfront choices and by /cook during implementation. -->
- [upfront] Decision — reason.

## Follow-ups
<!-- Out-of-scope discoveries land here during /cook. -->
```

### Phase design rules

- **Vertical slices.** Every phase leaves the project in a working, testable state and delivers something end to end. Do not make phases like "all models", then "all endpoints", then "all UI".
- **Phase 1 is the thinnest working path** through the feature.
- **2–4 phases** is typical. A small spec has 1.
- **Each task is one verifiable unit**, roughly one commit. Include tests as tasks, or as part of the task's wording ("… with unit tests").
- Each phase must be implementable by `/cook` without needing the later phases.
- Do not pad. Fewer tasks that are precise beat many that are vague.

## Step 6 — Report

Reply with:

1. The spec file path.
2. One line per phase (name and number of tasks).
3. The assumptions that carry the most risk.
4. The next step: `/cook <number>` runs Phase 1.

Then stop.

## Rules

- One file per spec. No separate plan, research, data-model or contracts files.
- Do not create ADRs here. Upfront decisions go in the spec's **Decisions** section tagged `[upfront]`. `/cook` decides if any get promoted.
- Do not edit `CONTEXT.md` here. If you see it is wrong, say so in the report.
- Do not implement. If the user asks for implementation, tell them to run `/cook`.