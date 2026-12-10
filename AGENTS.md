# AGENTS.md

URL shortener

## Priorities (in order)
1. Correctness: business rules are enforced in code, never in prompts. The model proposes, the code enforces.
2. Modularity: small modules with one clear purpose and explicit boundaries.
3. Minimal scope: do only what the task asks.
4. Fast feedback: run the smallest check that proves the change.

## Scope
- Do only what the task asks. Put extras in a follow-up note instead of building them.
- No new abstraction, dependency or layer until there are two real uses for it.

## Structure
- Each module has one purpose you can state in one sentence. If you can't, split it.
- Dependencies point inward: business logic never imports framework, database or HTTP code.
- Business rules are plain code testable without a server or database.
- Modules talk only through their public interface. No reaching into another module's internals, no circular dependencies.
- Architecture checks run as part of lint. If one fails, fix the structure; don't disable the rule.

## Testing
- While iterating, run the smallest relevant test set. Run the full suite once, at the end.
- Test behavior and business rules. Don't test getters, DTOs, framework wiring or one-line delegations.
- Never weaken or delete a failing test to make it pass.


## Boundaries
- Ask first: new dependencies, changes to existing entities or tool schemas.
- Never: commit secrets, edit applied migrations, or add auth, payments, streaming or embeddings without a spec.