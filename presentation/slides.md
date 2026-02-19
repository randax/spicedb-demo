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
Talk track:
- Open with one sentence: access control failures are still the most common production security bug.
- Promise outcome: by the end, the audience will see a concrete pattern to centralize authz checks.
- Mention the structure: problem, model, architecture, then live demo.
Transition:
- "Before the technical part, quick context on who I am and why this topic matters to my day job."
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
    </ul>
  </div>
</div>


<!--
Timebox: 0:30
Goal: Credibility and context.
Talk track:
- Brief intro only: name, role, and the kind of platform problems you solve.
- Position this talk as practical engineering, not pure theory.
- Keep this short to preserve time for the demo.
Transition:
- "This conversation is timely for the cloud-native audience we have here."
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
    </ul>
  </div>
</div>


<!--
Timebox: 0:30
Goal: Event relevance and momentum.
Talk track:
- Call out the event and audience context: teams building distributed systems face distributed authorization problems.
- Mention this deck is tuned for engineers who must make security decisions in code and operations.
Transition:
- "Now let’s anchor on why this is still a top risk."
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
Talk track:
- Use one relatable exploit story: changing an ID in a URL/API and seeing someone else’s data.
- Emphasize impact: trust damage, incident response cost, and compliance risk.
- Point to OWASP A01 as external validation, not fear language.
Transition:
- "Most teams know authentication well; the failures happen in authorization."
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
Talk track:
- Keep the distinction simple: authN identifies, authZ decides allowed actions.
- Repeat the key line: logged in does not mean authorized for this object.
- Note that many BAC bugs come from blending these concerns.
Transition:
- "When authZ logic is spread in code, drift starts."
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
Talk track:
- Walk the code snippet quickly and point at the missing check comment as the real failure mode.
- Stress this is not developer negligence; it is a system design problem.
- Explain that duplicated checks create uneven coverage over time.
Transition:
- "So what does a better pattern prevent in practice?"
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
Talk track:
- Explain two common bug classes: object-level read bypass and action-level privilege bypass.
- State the counterpattern: check permission for every protected action path.
- Mention testing discipline: positive and negative authorization tests.
Transition:
- "Now the fix in one slide."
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
Talk track:
- Define the three moving parts clearly: schema, relationships, checks.
- Explain why this is simpler than scattered role checks: one policy model, many enforcement points.
- Keep wording operational: this is how you build and run authorization, not just model it.
Transition:
- "If you want to run this, what do you need in cloud vs on-prem?"
-->

---

# What You Need to Run SpiceDB

| Area | AuthZed Cloud | On-Prem |
| --- | --- | --- |
| Platform | AuthZed project + deployment | Your K8s/VM deployment |
| Access | Service account + token | gRPC auth (preshared key or mTLS) |
| Data layer | Managed by AuthZed | Supported datastore + migrations + backups |
| Operations | AuthZed handles scaling/upgrades | You own scaling, upgrades, monitoring |

- In both modes, your app still writes schema, writes relationships, and runs permission checks.

Sources:
- [AuthZed Cloud guide](https://authzed.com/docs/authzed/guides/cloud)
- [Deploying SpiceDB operator](https://authzed.com/docs/spicedb/ops/deploying-spicedb-operator)

<!--
Timebox: 1:00
Goal: Clarify practical deployment prerequisites for Cloud vs On-Prem.
Talk track:
- Cloud gives managed operations; on-prem gives control and responsibility.
- Highlight what stays identical in both modes: schema writes, relationship writes, and checks from app code.
- Frame decision criteria: team operational maturity, compliance, and ownership preference.
Transition:
- "Regardless of deployment, app integration looks like this."
-->

---
class: compact-schema
---

# Simple Java Integration (Illustrative)

```java
var channel = ManagedChannelBuilder.forTarget("<spicedb-endpoint>")
    .usePlaintext()
    .build();
var stub = PermissionsServiceGrpc.newBlockingStub(channel)
    .withCallCredentials(new BearerToken("<token>"));
var request = CheckPermissionRequest.newBuilder()
    .setResource(ObjectReference.newBuilder()
        .setObjectType("organization")
        .setObjectId("<org-id>")
        .build())
    .setPermission("view")
    .setSubject(SubjectReference.newBuilder()
        .setObject(ObjectReference.newBuilder()
            .setObjectType("user")
            .setObjectId("<user-id>")
            .build())
        .build())
    .build();

boolean allowed = stub.checkPermission(request).getPermissionship()
    == CheckPermissionResponse.Permissionship.PERMISSIONSHIP_HAS_PERMISSION;
```

Source: [Discovering SpiceDB](https://authzed.com/docs/spicedb/getting-started/discovering-spicedb), [First Steps](https://authzed.com/docs/spicedb/getting-started/first-steps)

<!--
Timebox: 1:15
Goal: Show a minimal integration shape without operational setup.
Note: Code is intentionally illustrative, not copy/paste runnable.
Talk track:
- Narrate the flow: create client, build check request, get allow/deny.
- Emphasize where this belongs: every protected API or git operation boundary.
- Keep policy logic out of handlers; handler should consume decision, not invent rules.
Transition:
- "Under the hood, this works because permissions are graph traversal."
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
Talk track:
- Read the graph left-to-right: user to team to parent team to repository action.
- Explain this as path-based authorization, not hardcoded role branching.
- Mention debuggability: paths are easier to reason about than scattered if-statements.
Transition:
- "This graph intuition maps directly to Zanzibar’s tuple model."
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
Talk track:
- Introduce tuple grammar once: object#relation@subject.
- Explain set algebra operators as permission composition primitives.
- Keep this grounded: every check is membership in a computed userset.
Transition:
- "Let’s map that to SpiceDB schema language."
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
Talk track:
- Object definitions are type boundaries; relations are typed edge definitions.
- Point out safety benefit: invalid subject/resource combinations are blocked by schema.
- Use tuple example to connect abstract model to actual stored data.
Transition:
- "Relations store facts; permissions express behavior."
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
Talk track:
- Relations are runtime facts; permissions are computed sets over those facts.
- Recommend action-based permission names (`view`, `push`) for readability and testing.
- Explain this keeps business logic and authorization logic cleanly separated.
Transition:
- "Next, inheritance across object boundaries with arrow traversal."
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
Talk track:
- Explain `->` as graph hop from related object to permission/relation on target.
- Show inheritance example: org visibility granting repo visibility.
- Guidance: prefer targeting permissions on the right side for maintainability.
Transition:
- "Now delegated membership through subject relationships."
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
Talk track:
- Explain `type#relation` as granting to a set, not a single principal.
- Value proposition: grant once to a group/team and reuse membership.
- Mention this avoids tuple explosion and manual sync mistakes.
Transition:
- "For public access use-cases, there is wildcard support with guardrails."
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
Talk track:
- Clarify wildcard means intentionally public for that relation.
- Warn that wildcard should be isolated to explicit public use-cases.
- Reinforce default stance: sensitive resources stay on explicit relations.
Transition:
- "For context-based rules, use caveats instead of ad hoc logic."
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
Talk track:
- Caveats make relationships conditional on request context.
- Explain conditional result concept: permission can require context evaluation.
- Position caveats as controlled ABAC within the same policy model.
Transition:
- "Now map this to tenant safety and policy drift prevention."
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
Talk track:
- Explain the three operational risks: tenant boundary leaks, policy drift, and poor denial observability.
- Counterpattern: encode boundaries in schema and validate with deny-first tests.
- Mention traceability: reasoned deny results help incident response and audits.
Transition:
- "With concepts in place, let's switch to the live demo."
-->

---

<div style="height: 100%; display: flex; align-items: center; justify-content: center; text-align: center;">
  <h1 style="font-size: 5rem; line-height: 1; margin: 0;">Demo!</h1>
</div>

<!--
Timebox: 0:15
Goal: Hard transition into live execution.
Talk track:
- Reset audience expectation: now we validate claims in running software.
- Tell them what to watch: relation changes, assertions, and visible UI outcomes.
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
Talk track:
- Walk both request paths: web API and git protocol.
- Highlight shared authorization dependency: both call SpiceDB for decisions.
- Repeat core message: one policy model, multiple enforcement points.
Transition:
- "Here is the domain vocabulary used in the demo data and schema."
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
Talk track:
- Define each object type once so the demo terms are unambiguous.
- Call out recursive teams and inherited effects as key behavior to watch.
- Tell audience this vocabulary maps 1:1 to schema and relationship tuples.
Transition:
- "From here, move into demo steps and show permission outcomes live."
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
Talk track:
- Use this only if asked why this model is trusted at scale.
- Keep it short: consistency + global scale + tuple model lineage.
- Return quickly to practical implications.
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
Talk track:
- Present as implementation checklist, not abstract principles.
- Emphasize central decision service and thin app handlers.
- Mention consistency tokens when discussing read-after-write expectations.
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
Talk track:
- If live demo breaks, narrate the same storyline with screenshots.
- Keep sequence tight: model -> path -> decision -> OWASP mitigation.
- End with the same takeaway: centralized policy reduces BAC risk and drift.
-->
