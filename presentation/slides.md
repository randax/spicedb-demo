---
theme: slidev-theme-nord
title: Broken Access Control is #1 for a Reason: Fixing Authorization with SpiceDB
titleTemplate: '%s'
info: |
  Broken Access Control to Relationship-Based Authorization.
  Gitty demo aligned with OWASP A01 patterns.
class: text-left
highlighter: shiki
lineNumbers: false
drawings:
  enabled: false
mdc: true
transition: fade
---

<div style="height: 100%; display: flex; align-items: center; justify-content: center; text-align: center;">
  <h1 style="font-size: 4rem; line-height: 1.1; max-width: 16ch; margin: 0;">
    Broken Access Control is #1 for a Reason: Fixing Authorization with SpiceDB
  </h1>
</div>

---

# About Me

<div style="display: flex; align-items: center; gap: 32px; margin-top: 16px;">
  <div style="flex: 0 0 46%; display: flex; justify-content: center;">
    <img
      src="./assets/CloudNativeBergen_Portrett-8.jpg"
      alt="Øyvind Randa"
      style="max-width: 320px; border-radius: 12px;"
    />
  </div>
  <div style="flex: 1;">
    <ul style="line-height: 1.9; font-size: 1.15rem; margin: 0;">
      <li>Øyvind Randa</li>
      <li>Solution Architect at Nextgentel</li>
    </ul>
  </div>
</div>

<!--
Short variant: 20-30 seconds intro.
Long variant: 60 seconds with relevant background and why this topic matters in your daily work.
-->

---

<div class="cndn-title-wrap">
  <h1 class="cndn-title">Cloud Native Days Norway</h1>
</div>

<div class="cndn-slide">
  <div class="cndn-image-panel">
    <img
      src="./assets/cndn.png"
      alt="Cloud Native Days Norway"
      style="max-width: 100%; max-height: 360px; object-fit: contain; border-radius: 12px;"
    />
  </div>
  <div class="cndn-copy">
    <ul class="cndn-facts">
      <li style="--cndn-delay: 0.42s;">
        <span class="cndn-label">Dates</span>
        <span class="cndn-value">26th and 27th of October</span>
      </li>
      <li style="--cndn-delay: 0.56s;">
        <span class="cndn-label">Venue</span>
        <span class="cndn-value">Kulturhuset</span>
      </li>
      <li style="--cndn-delay: 0.7s;">
        <span class="cndn-label">Website</span>
        <span class="cndn-value"><a href="https://cloudnativedays.no" target="_blank">cloudnativedays.no</a></span>
      </li>
    </ul>
  </div>
</div>

<style>
.cndn-title-wrap {
  display: flex;
  justify-content: center;
}

.cndn-title {
  margin: 0 0 8px;
  text-align: center;
  font-size: 2.25rem;
  line-height: 1.1;
}

.cndn-slide {
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 14px;
  max-width: 960px;
  width: 100%;
  margin: 12px auto 0;
  isolation: isolate;
}

.cndn-slide::before {
  content: "";
  position: absolute;
  inset: -4% -6%;
  z-index: -1;
  background:
    radial-gradient(circle at 28% 44%, rgba(136, 192, 208, 0.36), transparent 58%),
    radial-gradient(circle at 78% 52%, rgba(191, 97, 106, 0.22), transparent 48%);
  filter: blur(20px);
  opacity: 0;
  animation: cndnGlow 1.1s ease-out 0.2s forwards;
}

.cndn-image-panel {
  flex: 0 0 54%;
  display: flex;
  justify-content: center;
  opacity: 0;
  transform: translateX(-80px) scale(0.94) rotate(-2deg);
  animation: cndnImageIn 900ms cubic-bezier(0.21, 1.02, 0.31, 0.99) 120ms forwards;
}

.cndn-image-panel img {
  box-shadow: 0 22px 45px rgba(46, 52, 64, 0.28);
  transform-origin: center center;
  animation: cndnFloat 5.2s ease-in-out 1.15s infinite;
}

.cndn-copy {
  flex: 0 0 36%;
  max-width: 360px;
  opacity: 0;
  transform: translateX(60px);
  animation: cndnCopyIn 700ms ease-out 280ms forwards;
}

.cndn-facts {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 12px;
}

.cndn-facts li {
  display: grid;
  gap: 4px;
  padding: 12px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.5);
  box-shadow: 0 8px 20px rgba(46, 52, 64, 0.14);
  opacity: 0;
  transform: translateY(20px);
  animation: cndnItemIn 560ms cubic-bezier(0.17, 0.84, 0.44, 1) var(--cndn-delay) forwards;
}

.cndn-label {
  font-size: 0.74rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: #4c566a;
}

.cndn-value {
  font-size: 1.02rem;
  font-weight: 600;
  line-height: 1.35;
  overflow-wrap: anywhere;
}

.cndn-value a {
  color: inherit;
  text-decoration-thickness: 2px;
}

@keyframes cndnGlow {
  from { opacity: 0; transform: scale(0.95); }
  to { opacity: 1; transform: scale(1); }
}

@keyframes cndnImageIn {
  from { opacity: 0; transform: translateX(-80px) scale(0.94) rotate(-2deg); }
  to { opacity: 1; transform: translateX(0) scale(1) rotate(0deg); }
}

@keyframes cndnCopyIn {
  from { opacity: 0; transform: translateX(60px); }
  to { opacity: 1; transform: translateX(0); }
}

@keyframes cndnItemIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes cndnFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

@media (max-width: 960px) {
  .cndn-title {
    font-size: 1.95rem;
  }

  .cndn-slide {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
  }

  .cndn-image-panel {
    flex-basis: auto;
  }

  .cndn-copy {
    flex-basis: auto;
    max-width: none;
  }
}
</style>

<!--
Short variant: 15-20 seconds.
Long variant: 45 seconds with why attendees should care.
-->

---

# Why This Topic: OWASP A01

## Broken Access Control is still the top web risk

Common symptoms:

- Changing an ID in a URL/API returns someone else's data
- A normal user can still perform admin-only actions
- One customer can accidentally see another customer's data
- UI hides an action, but the API still allows it

Impact:

- Security incidents that are hard to detect early
- Customer trust drops when data boundaries fail
- Compliance and audit findings, plus expensive firefighting

Reference: [OWASP Top 10 2025 - A01 Broken Access Control](https://owasp.org/Top10/2025/A01_2025-Broken_Access_Control/)

<!--
Short variant: 45s on prevalence and impact.
Long variant: include one internal/external breach anecdote if you have one.
-->

---

# Authentication vs Authorization

| Concern | Authentication | Authorization |
| --- | --- | --- |
| Question | Who are you? | What can you do here? |
| Output | Identity/session | Allow or deny action |
| Typical bug | Session spoofing | Privilege escalation |
| Scope | User identity | User + action + resource + context |

Key message:

- Being logged in does not imply access.
- Authorization must be evaluated per action and resource.

<!--
Short variant: one sentence per row.
Long variant: highlight that most production incidents are authz logic drift, not identity failures.
-->

---

# The Anti-Pattern: Scattered Checks

```java
// controller
if (!user.isAuthenticated()) return 401;

// service
if (!orgMember(user, orgId)) throw forbidden();

// repository query
WHERE repo_id = :repoId AND org_id IN (:userOrgs)

// mutation endpoint elsewhere
// (forgot to check manage_access)
```

Why this breaks:

- Logic duplicated across layers
- Different teams implement checks differently
- One forgotten check = exploit path

<!--
Short variant: summarize in 3 bullets.
Long variant: explain how this also creates testing blind spots.
-->

---

# SpiceDB in One Slide

SpiceDB externalizes authorization into:

1. **Schema**: what relations/permissions exist.
2. **Relationships**: runtime data edges.
3. **Checks**: `subject` has `permission` on `resource`?

This moves from:

- Scattered imperative checks in app code

to:

- Centralized, declarative policy model + consistent evaluation.

<!--
Short variant: 30s conceptual model.
Long variant: mention Zanzibar lineage and ReBAC explicitly.
-->

---

# Google Zanzibar Paper: Why It Matters

`Zanzibar: Google's Consistent, Global Authorization System` (USENIX ATC 2019)

Source: [Pang et al. (USENIX ATC 2019)](https://www.usenix.org/conference/atc19/presentation/pang)

- Established a shared authorization system for many Google products.
- Introduced a tuple-based relationship model instead of scattered app checks.
- Demonstrated internet-scale performance with strong consistency guarantees.
- Became the blueprint for modern ReBAC systems.

Why this matters here:

- SpiceDB follows this architecture and operational model closely.

<!--
Short variant: 30-45s on context and impact.
Long variant: explain why centralized authz was needed at Google scale.
-->

---

# Zanzibar Core Model

Everything is derived from relationship tuples:

```txt
object#relation@subject
repository:backend-api#writer@user:alice
```

Policy logic is userset algebra:

- Union: include from multiple paths
- Intersection: require multiple conditions
- Exclusion: allow minus blocked set
- Recursive traversal: follow graph edges across resources

Check question:

- Is `subject` a member of `object#permission` at this snapshot?

<!--
Short variant: tuple + one sentence.
Long variant: tie each operator to a concrete repo/team example.
-->

---

# Zanzibar Ideas You Should Steal

- Centralize authorization decisions in one service, not per endpoint.
- Treat permissions as graph data (`tuples`) that can be audited and replayed.
- Use consistency tokens (`zookie`/`zedtoken`) to avoid stale-read surprises.
- Keep app code thin: ask `check`, then execute business logic.

Practical effect:

- Fewer authz regressions, easier incident analysis, and safer feature velocity.

<!--
Short variant: read the four bullets only.
Long variant: mention the "new enemy" class of bugs prevented by consistency tokens.
-->

---

# Mental Model: Authorization as a Graph

```mermaid
graph LR
  U[user:alice] -->|member| T1[team:platform]
  T1 -->|effective_member| T2[team:backend]
  T2 -->|effective_member| T3[team:engineering]
  T3 -->|write| R[repository:backend-api]
```

Permission check = graph traversal over declared rules.

- No hardcoded "if user.role == X" in each endpoint.
- Access comes from relationship paths.

<!--
Short variant: walk the path once.
Long variant: compare this with RBAC role explosion.
-->

---

# Schema Fundamentals

## `definition` blocks model resource domains

- `definition organization`
- `definition team`
- `definition repository`
- `definition pull_request`
- `definition branch`

Design rule:

- Model **resource types** and **actions** before coding endpoint checks.

Source:
- `backend-api/src/main/resources/db/migration/V4__playground_schema.sql`

<!--
Short variant: one-liner per domain object.
Long variant: explain why clear type boundaries reduce accidental coupling.
-->

---

# Relations: Direct vs Inherited

Direct relation examples:

- `organization#owner@user:alice`
- `team#member@user:bob`

Inherited relation example:

- `team#effective_member` derived via child traversal

Use relation design to encode real org structure, not app convenience.

<!--
Short variant: direct vs inherited distinction.
Long variant: discuss when to create explicit direct grants vs inherited paths.
-->

---

# Permission Expressions

SpiceDB expression building blocks:

- Union: `+`
- Intersection: `&`
- Exclusion: `-`
- Arrow traversal: `->`

Examples:

- `push = write + admin`
- `approve = repository->write - author`
- `view = public_reader + read + write + admin`

<!--
Short variant: 60s operator cheat-sheet.
Long variant: explain why exclusion is powerful but should be used sparingly.
-->

---

# Recursive Modeling: `effective_member`

```text
definition team {
  relation child: team
  relation member: user
  permission effective_member = member + child->effective_member
}
```

Why it matters:

- Supports nested teams naturally
- Avoids duplicating grants to every child team
- Mirrors how orgs actually evolve

<!--
Short variant: one path example.
Long variant: explain performance/complexity implications and why bounded modeling matters.
-->

---

# Wildcards (`user:*`) and Safe Usage

Useful for intentionally public resources:

```text
relation public_reader: user:*
permission view = public_reader + read + write + admin
```

Safety guidance:

- Restrict wildcard use to explicitly public objects.
- Review wildcard grants during schema changes.
- Keep private resources on explicit relations only.

<!--
Short variant: wildcard = powerful and dangerous.
Long variant: tie to OWASP misconfiguration examples.
-->

---

# Relationships as Data Operations

Authorization state changes are data writes:

- Add relationship (grant)
- Remove relationship (revoke)
- Read relationships (explain/visualize)

Implications:

- Auditable and testable
- Versionable with schema and migration history
- Reproducible across environments

Source:
- `scripts/seed-spicedb-relationships.sh`

<!--
Short variant: emphasize operational clarity.
Long variant: map relationship writes to app-level admin actions.
-->

---

# Permission Check Lifecycle

1. App receives request `(subject, action, resource)`.
2. App maps action to permission string.
3. SpiceDB evaluates declared graph rules.
4. Decision and reason are returned.
5. App enforces allow/deny consistently.

Operational best practice:

- Capture check context in logs/debug UI for denied troubleshooting.

<!--
Short variant: one pass through lifecycle.
Long variant: show where policy drift is eliminated.
-->

---
layout: two-cols
class: compact-architecture
---

# Gitty Demo App: Architecture Overview

```mermaid
graph LR
  FE[Frontend Browser<br/>Next.js] -->|REST + WebSocket| API[backend-api<br/>Spring Boot]
  FE -->|OIDC login| ZIT[Zitadel]
  API -->|token validation| ZIT

  API -->|authorization checks| SDB[SpiceDB]
  API -->|application data| PG[(PostgreSQL)]

  GC[Git Client] -->|clone/push/pull| GIT[backend-git<br/>Spring Boot + JGit]
  GIT -->|authorization checks| SDB
  GIT -->|metadata| PG
  GIT -->|repo files| GV[(Git repos volume)]
```

::right::

### Key point

- UI requests and `git push/pull` both enforce access through the same SpiceDB policy layer.
- App data and git metadata remain in PostgreSQL; policy decisions come from SpiceDB.

<style>
.slidev-layout.compact-architecture h1 {
  margin-bottom: 0.2rem;
}

.slidev-layout.compact-architecture .mermaid {
  transform: scale(0.8);
  transform-origin: top left;
}

.slidev-layout.compact-architecture .col-right {
  font-size: 0.8rem;
  line-height: 1.25;
}

.slidev-layout.compact-architecture .col-right h3 {
  margin: 0.2rem 0 0.3rem;
  font-size: 0.95rem;
}

.slidev-layout.compact-architecture .col-right ul {
  margin-top: 0.1rem;
  padding-left: 1rem;
}

.slidev-layout.compact-architecture .col-right li {
  margin: 0 0 0.45rem;
}
</style>

<!--
Short variant: walk the two paths (UI and git client) and point to shared SpiceDB.
Long variant: call out that centralized authz prevents policy drift between services.
-->

---
class: compact-domain-model
---

# GitHub-Like Domain Model in This Demo

<div class="domain-mermaid">

```mermaid
graph TD
  O[organization] --> T[team]
  O --> R[repository]
  T --> T
  T -->|effective_member| U[user]
  R --> PR[pull_request]
  R --> B[branch]
```

</div>

Core resources:

- Organizations, teams, repositories
- Pull requests and branch rules

<style>
.slidev-layout.compact-domain-model h1 {
  margin-bottom: 0.3rem;
}

.slidev-layout.compact-domain-model .domain-mermaid {
  margin-top: -0.35rem;
  margin-bottom: -0.2rem;
}

.slidev-layout.compact-domain-model .domain-mermaid .mermaid {
  transform: scale(0.9);
  transform-origin: top center;
}

.slidev-layout.compact-domain-model ul {
  margin-top: 0.2rem;
  font-size: 0.92rem;
  line-height: 1.2;
}

.slidev-layout.compact-domain-model li {
  margin: 0.08rem 0;
}
</style>

<!--
Short variant: explain this as the minimal model.
Long variant: mention extensions like file-level CODEOWNERS.
-->

---

# Canonical Schema Snippet (Org + Team)

```text
definition organization {
  relation owner: user
  relation admin: user
  relation member: user

  permission create_repository = admin + owner
  permission invite_member = admin + owner
  permission view = member + admin + owner
}

definition team {
  relation organization: organization
  relation child: team
  relation member: user

  permission effective_member = member + child->effective_member
}
```

Source: `V4__playground_schema.sql`

<!--
Short variant: focus on view/create/invite and recursion.
Long variant: discuss role granularity tradeoffs.
-->

---

# Canonical Schema Snippet (Repo + PR + Branch)

```text
definition repository {
  relation admin: user | team#effective_member
  relation write: user | team#effective_member
  relation read: user | team#effective_member
  relation public_reader: user:*

  permission push = write + admin
  permission manage_access = admin + organization->owner
}

definition pull_request {
  permission approve = repository->write - author
}

definition branch {
  permission push_restricted = allowed_pusher + repository->admin
}
```

Source: `V4__playground_schema.sql`

<!--
Short variant: one sentence per definition.
Long variant: explain policy intent for each permission.
-->

---

# Real Relationship Examples (Seed Data)

```text
team:engineering#child@team:backend
team:backend#child@team:platform
team:platform#member@user:alice

repository:backend-api#write@team:engineering#effective_member
repository:backend-api#admin@user:alice

branch:backend-api-main#allowed_pusher@team:platform#effective_member
```

Source:
- `scripts/seed-spicedb-relationships.sh`

<!--
Short variant: read top-to-bottom as one access story.
Long variant: explain how each line changes effective permissions.
-->

---

# End-to-End Permission Paths

## 1) Team nesting to repository write

- `alice -> platform -> backend -> engineering -> backend-api#write`

## 2) PR approval with exclusion

- `approve = repository->write - author`
- Author cannot self-approve.

## 3) Branch-restricted push

- Requires `allowed_pusher` or repo admin.

Consistency outcome:

- Same model enforced in UI, API, and git protocol checks.

<!--
Short variant: enumerate three paths only.
Long variant: tie each path to a concrete scenario from DEMO_SCRIPT.
-->

---

# OWASP Mistake 1: BOLA / IDOR (A01)

## What the bug looks like

- Endpoint fetches object by ID but skips object-level authz check.

## How it gets exploited

- Attacker reuses/guesses object IDs and reads unauthorized data.

## SpiceDB counterpattern

- Every request performs explicit permission check on target resource.

## Validate it

- Use Playground Permission Tester and denied path verification.

<!--
Short variant: keep to threat + mitigation.
Long variant: include specific repo endpoint examples from your codebase verbally.
-->

---

# OWASP Mistake 2: Missing Function-Level Auth (A01)

## What the bug looks like

- High-risk mutation endpoint lacks `manage_access`/admin enforcement.

## How it gets exploited

- Non-admin user calls endpoint directly and escalates privileges.

## SpiceDB counterpattern

- Model sensitive actions as explicit permissions.
- Enforce centrally for every mutation path.

## Validate it

- Negative tests for non-admin users on grant/revoke/role-change endpoints.

<!--
Short variant: stress endpoint-level risk.
Long variant: discuss test strategy and policy-as-code review flow.
-->

---

# OWASP Mistake 3: Tenant Boundary Leak (A01/A04)

## What the bug looks like

- Cross-org grants accepted due to weak ownership/scope checks.

## How it gets exploited

- User in org A gains access to org B repository via malformed relationship.

## SpiceDB counterpattern

- Encode ownership and relationship traversal constraints in schema.
- Reject cross-tenant paths by design.

## Validate it

- Attempt cross-org team->repo grant and assert deny/conflict.

<!--
Short variant: one concrete cross-tenant scenario.
Long variant: add guidance on tenant-aware integration tests.
-->

---

# OWASP Mistakes 4 & 5

## 4) Policy Drift / Default-Allow Misconfiguration (A04/A05)

- Bug: UI and API use different checks, or wildcard grants are too broad.
- Exploit: unexpected allow path.
- Mitigation: single schema source + controlled wildcard usage + assertions.
- Validation: regression assertions for expected allow/deny matrix.

## 5) Missing Authorization Observability (A09)

- Bug: denied events lack actionable context.
- Exploit impact: hard incident response and recurring misconfigurations.
- Mitigation: expose check result + reason + debug trace context.
- Validation: verify denied UI/log paths are informative.

<!--
Short variant: quick compare table if time is short.
Long variant: explain observability as a security control, not just debugging comfort.
-->

---

# Live Demo Plan (12-15 min) + Wrap

## Demo Objective

Show how centralized relationship-based modeling prevents common access control mistakes.

## Demo Timebox

1. Schema walkthrough (2.5 min)
2. Team nesting path (2.5 min)
3. Additive access (2 min)
4. Denied case + debug trace (2 min)
5. One OWASP mistake/fix walkthrough (2-3 min)

## Takeaways

- Model permissions as graph data, not scattered endpoint logic.
- Keep schema and relationship changes versioned and testable.
- Treat authorization failures as first-class observable events.

<!--
Short variant: jump straight to live demo after this.
Long variant: include migration guidance from existing RBAC to SpiceDB.
-->

---
hide: true
---

# Appendix: Fallback Demo Assets

If live demo fails, use screenshots in:

- `presentation/assets/fallback/01-schema.png`
- `presentation/assets/fallback/02-relationships.png`
- `presentation/assets/fallback/03-graph-path.png`
- `presentation/assets/fallback/04-denied-page.png`
- `presentation/assets/fallback/05-debug-panel.png`

Narrative:

1. Model
2. Path
3. Decision
4. OWASP mitigation

---

<div style="height: 100%; display: flex; align-items: center; justify-content: center; text-align: center;">
  <h1 style="font-size: 5rem; line-height: 1; margin: 0;">Demo!</h1>
</div>
