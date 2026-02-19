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

<div style="height: 76%; display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; gap: 0.8rem;">
  <h1 style="font-size: 3.5rem; line-height: 1.1; max-width: 16ch; margin: 0;">
    Broken Access Control is #1 for a Reason
  </h1>
  <p style="font-size: 1.15rem; max-width: 34ch; margin: 0; opacity: 0.9;">
    From scattered checks to one enforceable authorization model.
  </p>
</div>

<style>
.slidev-layout h1 {
  margin-bottom: 0.35rem;
  line-height: 1.12;
}

.slidev-layout h2 {
  margin: 0.1rem 0 0.4rem;
  line-height: 1.2;
}

.slidev-layout p,
.slidev-layout li,
.slidev-layout td,
.slidev-layout th {
  line-height: 1.3;
}

.slidev-layout ul,
.slidev-layout ol {
  margin-top: 0.35rem;
  margin-bottom: 0.35rem;
}

.slidev-layout pre {
  font-size: 0.73rem;
  line-height: 1.16;
}

.slidev-layout code {
  overflow-wrap: anywhere;
}

.slidev-layout.compact-architecture .arch-mermaid .mermaid {
  transform: scale(0.74);
  transform-origin: top left;
}

.slidev-layout.compact-domain-model .domain-mermaid .mermaid {
  transform: scale(0.82);
  transform-origin: top center;
}

.slidev-layout.compact-schema pre {
  font-size: 0.67rem;
  line-height: 1.12;
}

.slidev-layout.compact-schema .source-note {
  font-size: 0.7rem;
  line-height: 1.2;
  overflow-wrap: anywhere;
}

.slidev-layout.compact-fallback li code {
  font-size: 0.78em;
}
</style>

<!--
Timebox: 0:30
Goal: Set promise and destination.
-->

---

# About Me

<div style="display: flex; align-items: center; gap: 28px; margin-top: 12px;">
  <div style="flex: 0 0 42%; display: flex; justify-content: center;">
    <img
      src="./assets/CloudNativeBergen_Portrett-8.jpg"
      alt="Øyvind Randa"
      style="max-width: 280px; border-radius: 12px;"
    />
  </div>
  <div style="flex: 1;">
    <ul style="line-height: 1.8; font-size: 1.05rem; margin: 0; padding-left: 1.1rem;">
      <li>Øyvind Randa</li>
      <li>Solution Architect at Nextgentel</li>
      <li>Focus: secure platform and cloud-native delivery</li>
      <li>Today: practical authorization that survives scale</li>
    </ul>
  </div>
</div>


<!--
Timebox: 0:30
Goal: Credibility and context.
-->

---

# Cloud Native Days Norway

<div style="display: flex; gap: 20px; align-items: center; margin-top: 10px;">
  <div style="flex: 0 0 56%;">
    <img
      src="./assets/cndn.png"
      alt="Cloud Native Days Norway"
      style="max-width: 100%; max-height: 320px; object-fit: contain; border-radius: 12px;"
    />
  </div>
  <div style="flex: 1;">
    <ul style="margin: 0; padding-left: 1rem; line-height: 1.7;">
      <li>26th and 27th of October</li>
      <li>Kulturhuset</li>
      <li><a href="https://cloudnativedays.no" target="_blank">cloudnativedays.no</a></li>
      <li>Why now: policy drift is a platform reliability problem</li>
    </ul>
  </div>
</div>


<!--
Timebox: 0:30
Goal: Event relevance and momentum.
-->

---

# Why This Topic: OWASP A01

## Broken Access Control is still the top web risk

- Changing IDs can expose another customer's data.
- Hidden UI actions can still be called through APIs.
- Incidents cause trust loss and expensive firefighting.
- Reference: [OWASP Top 10 2025 A01](https://owasp.org/Top10/2025/A01_2025-Broken_Access_Control/)


<!--
Timebox: 1:30
Goal: Stakes and urgency.
-->

---

# Authentication vs Authorization

| Concern | Authentication | Authorization |
| --- | --- | --- |
| Core question | Who are you? | What can you do here? |
| Decision output | Identity/session | Allow or deny action |
| Typical failure | Session spoofing | Privilege escalation |
| Evaluation scope | Identity only | Subject + action + resource |

- Being logged in never implies resource access.


<!--
Timebox: 1:00
Goal: Remove terminology confusion.
-->

---

# The Anti-Pattern: Scattered Checks

```java
if (!user.isAuthenticated()) return 401;
if (!orgMember(user, orgId)) throw forbidden();
if (!canWriteRepo(user, repoId)) throw forbidden();
// later endpoint forgets manage_access check
```

- Logic gets duplicated across controller, service, and query layers.
- One missing check becomes a production exploit path.
- Tests miss paths when policy is spread across files.


<!--
Timebox: 1:00
Goal: Root cause before introducing tool.
-->

---

# Common Failures Prevented (OWASP A01)

- **Bug:** object ID reads and admin mutations skip checks.
- **Exploit:** guessed IDs leak data; non-admin triggers privileged action.
- **SpiceDB counterpattern:** every path runs explicit permission checks.
- **Validation:** negative tests for read and mutation endpoints.


<!--
Timebox: 1:45
Goal: Merge mistake 1 and 2 with one micro-template.
-->

---

# SpiceDB in One Slide

SpiceDB externalizes authorization into three parts:

1. **Schema** defines relations and permissions.
2. **Relationships** store runtime access graph edges.
3. **Checks** answer: subject has permission on resource?

**Single policy model, multiple enforcement points.**


<!--
Timebox: 1:00
Goal: Introduce fix in plain terms.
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

- A permission check is graph traversal over declared rules.
- Access comes from paths, not endpoint-local role if-statements.


<!--
Timebox: 1:15
Goal: Build intuition before formal model.
-->

---

# Zanzibar Core Model

Everything derives from tuples and userset algebra:

```txt
object#relation@subject
repository:backend-api#writer@user:alice
```

- Union `+`, intersection `&`, exclusion `-`, traversal `->`.
- Check asks membership of `resource#permission` for `subject`.
- SpiceDB follows this architecture for practical systems.


<!--
Timebox: 1:15
Goal: Minimal theoretical grounding.
-->

class: compact-schema
---

# SpiceDB: Object Definitions and Relationships

```text
definition user {}

definition organization {
  relation owner: user
  relation member: user
}
```

- `definition` creates an object type boundary.
- `relation` defines who or what can be attached.
- Example tuple: `organization:acme#owner@user:alice`.

Source: [AuthZed - Schema Language Reference](https://authzed.com/docs/spicedb/concepts/schema)

<!--
Timebox: 1:15
Goal: Cover object definitions and relationship tuples clearly.
-->

---
class: compact-schema
---

# Permission Modeling

```text
definition repository {
  relation admin: user
  relation write: user
  relation read: user
  permission push = write + admin
  permission view = read + write + admin
}
```

- Permissions are computed sets, not stored tuples.
- Model actions (`view`, `push`) as permissions.
- Write relationships to relations; compute behavior in permissions.

Source: [AuthZed - Schema Language Reference](https://authzed.com/docs/spicedb/concepts/schema)

<!--
Timebox: 1:15
Goal: Explain permission modeling as computed authorization.
-->

---
class: compact-schema
---

# Arrow (`->`) for Traversal

```text
definition organization {
  relation member: user
  permission view = member
}

definition repository {
  relation organization: organization
  permission view = organization->view
}
```

- `->` walks from a relation to a permission/relation on target objects.
- Prefer pointing to permissions on the right side for readability.
- Great for inheritance: repo access from org access.

Source: [AuthZed - Arrow operator](https://authzed.com/docs/spicedb/concepts/schema)

<!--
Timebox: 1:15
Goal: Explain traversal and inherited access.
-->

---
class: compact-schema
---

# Subject Relationships (`type#relation`)

```text
definition group {
  relation member: user
}

definition document {
  relation viewer: user | group#member
  permission view = viewer
}
```

- Subject sets allow grants to a relation, not only a user.
- Example tuple: `document:roadmap#viewer@group:eng#member`.
- Reuses group/team membership without duplicating user tuples.

Source: [AuthZed - Subject Relations](https://authzed.com/docs/spicedb/concepts/schema)

<!--
Timebox: 1:15
Goal: Cover subject relationships and delegated membership.
-->

---
class: compact-schema
---

# Wildcard Relationships (`user:*`)

```text
definition repository {
  relation public_reader: user:*
  relation read: user
  permission view = public_reader + read
}
```

- `user:*` means any user is in that relation.
- Use only for intentionally public resources.
- Keep sensitive access on explicit non-wildcard relations.

Source: [AuthZed - Wildcards](https://authzed.com/docs/spicedb/concepts/schema)

<!--
Timebox: 1:00
Goal: Explain wildcard behavior and safety boundary.
-->

---
class: compact-schema
---

# Caveats (Conditional Relationships)

```text
caveat business_hours(now_hour int) {
  now_hour >= 9 && now_hour < 17
}

definition document {
  relation viewer: user with business_hours
  permission view = viewer
}
```

- Caveats attach conditions to relationships.
- Permission may be conditional when required context is missing.
- Useful for ABAC-like rules without leaving the graph model.

Source: [AuthZed - Caveats](https://authzed.com/docs/spicedb/concepts/caveats)

<!--
Timebox: 1:30
Goal: Cover conditional authorization with caveats.
-->

---

# Tenant Safety, Drift Control, and Observability

- **Bug:** cross-org grants, default-allow drift, missing deny context.
- **Exploit:** tenant boundary leaks and silent privilege expansion.
- **SpiceDB counterpattern:** encoded ownership plus explicit action permissions.
- **Validation:** cross-org deny tests, regression matrix, reasoned deny traces.


<!--
Timebox: 1:45
Goal: Cover mistake 3, 4, and 5 compactly.
-->

---

<div style="height: 100%; display: flex; align-items: center; justify-content: center; text-align: center;">
  <h1 style="font-size: 5rem; line-height: 1; margin: 0;">Demo!</h1>
</div>

<!--
Timebox: 0:15
Goal: Hard transition into live execution.
-->

---
class: compact-architecture
---

# Gitty Demo App: Architecture Overview

<div class="arch-mermaid">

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

</div>

- UI and git protocol share the same authorization decision layer.
- **Single policy model, multiple enforcement points.**


<!--
Timebox: 1:30
Goal: Connect model to runtime architecture.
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

- Core resources: orgs, teams, repos, pull requests, branches.
- Teams can nest; permissions inherit through paths.
- This is the vocabulary for the next schema slides.


<!--
Timebox: 1:00
Goal: Anchor resource vocabulary.
-->

---
hide: true
---

# Appendix: Google Zanzibar Paper

`Zanzibar: Google's Consistent, Global Authorization System` (USENIX ATC 2019)

- Established centralized authorization at internet scale.
- Demonstrated tuple model with strong consistency guarantees.
- Became the practical blueprint for modern ReBAC systems.

Source: [Pang et al. (USENIX ATC 2019)](https://www.usenix.org/conference/atc19/presentation/pang)


<!--
Timebox: 1:00 (optional)
Goal: Optional theory support during Q&A.
-->

---
hide: true
---

# Appendix: Zanzibar Ideas You Should Steal

- Centralize authorization decisions in one service.
- Treat permissions as graph data for audits and replay.
- Use consistency tokens to avoid stale-read surprises.
- Keep app code thin: check first, then execute logic.


<!--
Timebox: 1:00 (optional)
Goal: Optional practical guidance in Q&A.
-->

---
hide: true
class: compact-fallback
---

# Appendix: Fallback Demo Assets

If live demo fails, use screenshots in:

- `assets/fallback/01-schema.png`
- `assets/fallback/02-relationships.png`
- `assets/fallback/03-graph-path.png`
- `assets/fallback/04-denied-page.png`
- `assets/fallback/05-debug-panel.png`

Narrative order:

1. Model
2. Path
3. Decision
4. OWASP mitigation


<!--
Timebox: 1:00 (fallback only)
Goal: Keep presentation resilient under demo failure.
-->
