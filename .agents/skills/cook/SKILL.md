---
name: cook
description: Implement a spec created by /spec, one phase at a time, running tests, ticking checkboxes in the spec file, and logging decisions. Works on a feature branch and opens a pull request when git is available. Use when the user runs /cook, or asks to implement, build, execute, continue or resume a spec, phase or task list from the specs/ directory.
---

# /cook — work the line

Implement `specs/NNN-<slug>.md`. The spec's checkboxes are the **only state**. There are no other tracking files.

## Step 1 — Parse the arguments

`/cook <spec> [phases]`

| Input | Meaning |
|---|---|
| `/cook 003` or `/cook password-reset` | Run every remaining phase, in order |
| `/cook 003 2` | Run Phase 2 only |
| `/cook 003 1-2` | Run Phases 1 and 2, in order |
| `/cook 003 all` | Run every remaining phase, in order |

Add `--git` to any of these to enable branching, commits, pushing and the pull request (Step 3 and Step 7). Without it, no git actions are performed.

Resolve `<spec>` by number prefix or by slug match against the file names in `specs/`. If it is ambiguous or not found, list the available specs and ask. If no spec is given and only one spec has unchecked tasks, use it; otherwise ask.

If the requested phase is already fully checked, say so and ask whether to re-verify it. Do not redo work silently.

## Step 2 — Load context

1. Read `CONTEXT.md` (stack, commands, boundaries, conventions, glossary). Use its commands for tests, lint and typecheck. Respect **Boundaries**: do what is under *Always*, stop and ask for anything under *Ask first*, never do what is under *Never*.
2. Read the selected spec file. Use the selected phases, earlier Decisions, and task state to guide the run. Do not load unrelated specs unless the user explicitly asks for cross-spec comparison or the selected spec directly references one.
3. Read only the files directly needed by the selected phase and its tasks. Do not preload the whole repository or broad historical context.
4. Run the test suite once before starting to get a baseline. If it is already failing, tell the user which tests fail and continue only with their go-ahead.

## Step 3 — Git setup (branch)

Skip this whole step, and the git parts of Step 7, unless `--git` was passed, the directory is not a git repository (`git rev-parse --is-inside-work-tree` fails), or `CONTEXT.md` **Boundaries** forbid branches, commits or pull requests. Say which reason applied in the final summary.

Otherwise:

1. **Branch name:** `feature/<spec file name without .md>`, for example `feature/003-password-reset`.
2. **Default branch:** the one `origin/HEAD` points to (`git symbolic-ref --short refs/remotes/origin/HEAD`); if that fails, `main`, then `master`.
3. **Pick the branch:**
   - Already on the feature branch: stay on it.
   - The feature branch exists locally: switch to it.
   - Otherwise create it from the default branch. If you are currently on some other branch, ask which base to use instead of assuming.
4. **Uncommitted changes:** if the working tree has changes that are not yours, stop and ask the user to commit or stash them. Never stash, reset or discard on their behalf.

## Step 4 — Implement each selected phase

Before the first task, if `status` is `draft`, set it to `in-progress`.

For every phase, in order:

1. **Work through the tasks in order.** After a task is implemented and its relevant tests pass, change its `- [ ]` to `- [x]` in the spec file immediately. Do not batch the ticking to the end.
2. **Write tests as specified.** If a task has no obvious test, add the smallest test that proves it works.
3. **Stay in scope.** Do only what the tasks and Goals describe. If you spot something useful that is out of scope, do not build it. Add a line under **Follow-ups**.
4. **Log decisions** (see Step 5) at the moment you make them.
5. **Verify the phase.** Run the full test suite plus lint and typecheck if `CONTEXT.md` lists them. Then check the phase's **Done when** statement against reality: run the command or exercise the behavior if you can. Only mark the phase done if it holds.
6. If a check fails, fix it. If you cannot fix it after a reasonable effort, leave the task unchecked, add a note under it (`<!-- blocked: reason -->`), and stop with a clear report.
7. **Commit the phase** (git only, see Step 3). Stage the code, tests, the updated spec file, and any ADR or `CONTEXT.md` change from this phase, and make one commit. Follow the repository's existing commit style if the history shows one; otherwise use `feat(<slug>): phase N · <phase name>`. Do not commit a phase whose checks are failing.

**Do not start a phase outside the selected range.** With no phase selector, the entire remaining spec is selected.

## Step 5 — Log decisions

Add an entry to the spec's **Decisions** section whenever you:

- choose between two or more reasonable approaches,
- deviate from the spec,
- pick a library, pattern or data shape the spec did not dictate,
- leave something out on purpose.

Format, one line each:

```markdown
- [phase 2] Used a debounce instead of a throttle — input fires per keystroke and only the last value matters.
```

Do not log trivia (variable names, formatting). If you would not explain it to a reviewer, skip it.

### Promote to an ADR (only sometimes)

At the end of the run, check each decision you logged. Promote it to `docs/adr/NNNN-<slug>.md` **only if at least one is true**:

- it affects other features or future specs,
- it is expensive or painful to reverse,
- a new team member would be surprised by it.

Otherwise it stays in the spec. Most decisions should not become ADRs.

To create an ADR: scan `docs/adr/` for the highest number and add 1 (4 digits). Create the folder if needed. Use this template and keep it short:

```markdown
# NNNN. <Title>

- Status: accepted
- Date: YYYY-MM-DD
- Spec: specs/NNN-<slug>.md

## Context
Why a decision was needed (2–4 sentences).

## Decision
What was chosen.

## Consequences
What gets easier, what gets harder, what to revisit.
```

Then link it from the log entry (`… See [ADR-0004](../docs/adr/0004-slug.md).`) and append one line to the **Decisions** section of `CONTEXT.md`. That is the only edit `/cook` makes to `CONTEXT.md`.

## Step 6 — Handle a wrong spec

| Situation | Action |
|---|---|
| Minor: a file name, a missing small task, a wrong detail | Fix the spec text, add a `Decisions` entry, continue |
| Moderate: a task is impossible as written but the goal still holds | Adapt the task, record why in `Decisions`, continue |
| Major: the approach or scope is invalid, or later phases no longer make sense | **Stop.** Explain what you found and propose a change. Wait for the user. |

Never silently diverge from the spec. The spec must always describe what was actually built.

## Step 7 — Close out

1. If every task in every phase is checked, set `status: done`. Otherwise leave it `in-progress`.
2. **Push and open the pull request** (git only, see Step 3):
   - Commit anything still uncommitted (for example the `status` change) as `docs(<slug>): update spec status`.
   - Push with `git push -u origin <branch>`. If there is no remote, or the push fails (for example authentication), keep the local commits, skip the pull request, and report what happened with the exact commands for the user to run. Never force-push.
   - Check for an open pull request on the branch: `gh pr list --head <branch> --state open`. This needs the GitHub CLI (`gh`) installed and authenticated; if it is not, skip the pull request and tell the user the branch name to open one from.
   - **No pull request yet:** create one against the default branch with `gh pr create`. Title: `<NNN> · <feature name>`. Open it as a **draft** while any task is unchecked, and as a normal pull request when the spec is done. Body: the spec's Summary, a checklist of phases (done or pending), the Decisions section including ADR links, Follow-ups, and the path to the spec file. Keep it short.
   - **Pull request already open:** the push updates it. If the spec is now done and the pull request is a draft, mark it ready with `gh pr ready`.
3. Reply with a short summary:
   - Phases completed, with tasks done out of total.
   - Test, lint and typecheck results.
   - Decisions logged, and any ADRs created.
   - Follow-ups found.
   - **Context drift:** if the work changed or contradicted something in `CONTEXT.md` (a new command, folder, dependency or glossary term), list it and suggest `/prep`. Do not edit the file yourself.
   - Git: the branch, commits made, and the pull request link (or why one was not opened).
   - The next step: `/cook <number>` for the next remaining phase, or "spec complete".

## Rules

- Git actions are limited to: creating or switching to the feature branch, committing, pushing that branch, and creating or updating its pull request.
- Never push to the default branch, force-push, rewrite history, merge the pull request, or delete branches.
- Never use `git stash`, `git reset --hard` or `git checkout .` on the user's work.
- Do not add dependencies listed under *Ask first* without asking.
- Do not rewrite the spec's goals or non-goals. Changes to scope require the user.
- Do not touch unrelated code, even to tidy it. Note it in **Follow-ups**.