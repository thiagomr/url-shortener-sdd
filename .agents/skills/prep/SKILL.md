---
name: prep
description: Create or update CONTEXT.md, the short project briefing with stack, commands, boundaries and domain glossary. Use when the user runs /prep, wants to set up or document the project's stack, conventions or glossary, or when CONTEXT.md is missing or outdated. Works for new (greenfield) and existing (brownfield) projects.
---

# /prep — set up the kitchen

Produce one file, `CONTEXT.md` at the repo root, that every later `/spec` and `/cook` run reads first. Keep it **under 150 lines**. If it grows past that, cut; do not split into more files.

## Step 1 — Pick the mode

| Situation | Mode |
|---|---|
| `CONTEXT.md` exists | **update** |
| No file, repo has source code or a manifest (`package.json`, `pyproject.toml`, `go.mod`, `Cargo.toml`, etc.) | **brownfield** |
| No file, repo is empty or near empty | **greenfield** |

## Step 2 — Gather facts

**Brownfield / update: scan first, ask later.**
Read the manifest(s), lockfiles, README, CI config, top-level folder structure, test setup, and linter/formatter config. Look at 3–5 representative source files to learn conventions and naming. Extract the domain vocabulary from type names, table names, routes and module names.

Then find the exact commands for: install, dev, build, test (all and single file), lint, typecheck. Verify each command exists in a script or config. Never invent one.

**Greenfield: interview.**
Ask at most 5 questions in a single batch. Each question includes a recommended default so the user can answer "defaults". Cover only: what the product does, language/framework, datastore, how it is deployed or run, and test approach. Everything else becomes an assumption.

**Update mode:**
Compare the file against what the scan finds. Report drift as a short list (stale commands, new modules, removed deps, new terms). Change only what drifted. Do not rewrite sections that are still accurate.

## Step 3 — Confirm before writing

Show the user a compact draft summary: stack, commands, boundaries, and the glossary terms you inferred. Ask them to correct anything wrong. Then write the file. Skip this confirmation only in update mode when the changes are purely mechanical (for example a renamed script).

## Step 4 — Write CONTEXT.md

Use exactly this structure and these headings:

```markdown
# Project context

## Overview
One paragraph: what this project is and who uses it.

## Stack
- Language / runtime:
- Framework:
- Datastore:
- Key libraries:
- Hosting / deploy:

## Commands
| Task | Command |
|---|---|
| Install | |
| Dev | |
| Build | |
| Test (all) | |
| Test (single) | |
| Lint | |
| Typecheck | |

## Structure
Short annotated tree of the top two levels. One line per folder.

## Conventions
- Naming, file layout, error handling, testing style. Bullet points, only things not obvious from the code.

## Boundaries
**Always:** things the agent should do without asking.
**Ask first:** things that need confirmation (new dependency, schema change, public API change).
**Never:** things the agent must not do (edit generated files, touch secrets, commit to main).

## Glossary
| Term | Meaning | Not to be confused with |
|---|---|---|

## Decisions
Index of ADRs in `docs/adr/`, one line each. Empty until the first ADR exists.
```

Glossary rules:
- Use the names that appear in the code. If code and the team's language differ, list both and mark which one the code uses.
- Include only terms specific to this domain. Skip generic words like "user" unless they have a special meaning here.
- Mark inferred entries with `(inferred)` until the user has confirmed them.

## Step 5 — Make agents load it

Check `AGENTS.md` and `CLAUDE.md` at the repo root. If neither references `CONTEXT.md`, add this line to the one that exists (prefer `AGENTS.md`; create it if neither exists):

```markdown
Read `CONTEXT.md` before planning or implementing anything. Specs live in `specs/`.
```

## Step 6 — Report

Print: the mode used, the file path, the line count, and a short list of assumptions the user should double-check. Then stop. Do not start a spec.

## Rules

- One file only. Do not create `docs/` folders, diagrams or extra markdown here.
- Be factual. No marketing language, no aspirational design. Describe what is, or what the user decided for greenfield.
- When unsure about a fact, leave it out and list it under the report's "double-check" list. Do not guess.