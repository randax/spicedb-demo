# Live Demo Runbook (12-15 Minutes)

## 0:00-1:00 — Frame the Demo

- Open `http://localhost:3000/playground` and app tab side-by-side.
- Say: "I’ll show how permissions are modeled as relationships and centrally evaluated."

## 1:00-3:30 — Schema Core

- Open Schema tab.
- Highlight key definitions:
  - `organization`, `team`, `repository`, `pull_request`, `branch`.
- Point to:
  - recursive `effective_member`
  - `view/push/manage_access`
  - exclusion in PR approval.

## 3:30-6:00 — Team Nesting Path

- Open Relationships tab (or graph).
- Explain path:
  - user (Alice) -> team:platform -> team:backend -> team:engineering -> repository:backend-api#write.
- Emphasize recursion and why this prevents role sprawl.

## 6:00-8:00 — Additive Access

- Show user with both team-based write and direct admin grant.
- Explain union semantics: permission granted if any valid path satisfies expression.

## 8:00-10:00 — Denied Case + Debug

- Switch to a user lacking required path (e.g., Henry).
- Attempt access to private repo.
- Show denied page and debug panel/permission check reason.

## 10:00-12:00 — OWASP Mistake + Mitigation

- Use one concrete example:
  - Missing object-level check (BOLA) vs centralized check.
- Show how same check applies regardless of UI/API entrypoint.

## 12:00-15:00 — Optional Extensions (Use If Time)

- Branch-restricted push explanation.
- PR author exclusion pattern.
- Playground assertion as policy test.

## Closing Design Rules (30 seconds each)

1. Model domain relationships first, not endpoint checks.
2. Keep checks centralized and explicit per action.
3. Treat authorization schema as versioned code.
4. Add negative tests for high-risk mutations.
