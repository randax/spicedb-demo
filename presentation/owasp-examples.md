# OWASP Permission Mistakes Mapped to This Repo

## 1) A01: BOLA / IDOR (Object-Level Authorization Missing)

- What it looks like:
  - Endpoint accepts repo/org ID and only validates format, not access.
- Exploit:
  - Attacker iterates UUIDs or guessed IDs to read private resources.
- SpiceDB counterpattern:
  - Every read/write action checks permission against object: `user -> permission -> resource`.
- Validate:
  - Use Playground Permission Tester and denied-page debug context.

## 2) A01: Missing Function-Level Authorization

- What it looks like:
  - User can call sensitive mutation endpoint (e.g., grant access, role change) without `manage_access`/admin check.
- Exploit:
  - Privilege escalation by direct API call.
- SpiceDB counterpattern:
  - Define explicit high-risk permissions (`manage_access`, `invite_member`, etc.) and enforce centrally.
- Validate:
  - Negative tests for non-admin roles on mutation endpoints.

## 3) A01/A04: Tenant Boundary Leak

- What it looks like:
  - Cross-org team/repo assignment accepted due to weak scope checks.
- Exploit:
  - User in org A gains access to org B resources through malformed grant.
- SpiceDB counterpattern:
  - Model org ownership relations and require valid traversal path through owning org.
- Validate:
  - Attempt cross-org grant and assert deny/conflict behavior.

## 4) A04/A05: Policy Drift and Default-Allow Misconfiguration

- What it looks like:
  - UI checks differ from API checks, or wildcard relation applied too broadly.
- Exploit:
  - Access unexpectedly allowed through forgotten path.
- SpiceDB counterpattern:
  - Single source of truth schema + centralized checks + review of wildcard usage (`user:*`).
- Validate:
  - Assertions in Playground and regression checks across UI/API/git paths.

## 5) A09: Poor Authorization Observability

- What it looks like:
  - Denied events have no traceable reason/path.
- Exploit impact:
  - Incidents are hard to detect and diagnose; repeated misconfigurations persist.
- SpiceDB counterpattern:
  - Capture check outcome, reason, and path-like context; surface in debug tooling.
- Validate:
  - Confirm denied actions show educational context in UI and logs.
