# SpiceDB Permissions Demo Guide

A step-by-step walkthrough that builds SpiceDB permissions from scratch using the Playground UI. At each step, you log in as a different user to see how permissions affect what they can see and do.

## Prerequisites

1. Start the stack **without** SpiceDB seed data:

   ```bash
   SEED_SPICEDB=false docker compose up -d
   ```

2. Wait for all services to be healthy:

   ```bash
   docker compose ps
   ```

3. Open two browser tabs:
   - **App**: <http://localhost:3000>
   - **Playground**: <http://localhost:3000/playground> (log in as any user first)

4. All demo users share the same password: `Password1!`

> **Tip:** To switch users, sign out at <http://localhost:3000/api/auth/signout> then log in as the next user. Usernames are `<name>@gitty.dev` (e.g., `alice@gitty.dev`).

---

## Entity Reference

### Users

| Name    | Login Email        | UUID                                   | Intended Role       |
|---------|--------------------|----------------------------------------|---------------------|
| Alice   | alice@gitty.dev    | `a1000000-0000-0000-0000-000000000001` | Acme Corp owner     |
| Bob     | bob@gitty.dev      | `a1000000-0000-0000-0000-000000000002` | Acme Corp admin     |
| Charlie | charlie@gitty.dev  | `a1000000-0000-0000-0000-000000000003` | Acme Corp member    |
| Diana   | diana@gitty.dev    | `a1000000-0000-0000-0000-000000000004` | Acme Corp security  |
| Eve     | eve@gitty.dev      | `a1000000-0000-0000-0000-000000000005` | TechStart owner     |
| Frank   | frank@gitty.dev    | `a1000000-0000-0000-0000-000000000006` | TechStart admin     |
| Grace   | grace@gitty.dev    | `a1000000-0000-0000-0000-000000000007` | OpenSource owner    |
| Henry   | henry@gitty.dev    | `a1000000-0000-0000-0000-000000000008` | OpenSource member   |

### Organizations

| Name                   | UUID                                   |
|------------------------|----------------------------------------|
| Acme Corp              | `b2000000-0000-0000-0000-000000000001` |
| TechStart              | `b2000000-0000-0000-0000-000000000002` |
| OpenSource Foundation  | `b2000000-0000-0000-0000-000000000003` |

### Teams (Acme Corp)

| Name        | UUID                                   | Parent      |
|-------------|----------------------------------------|-------------|
| engineering | `c3000000-0000-0000-0000-000000000001` | -           |
| backend     | `c3000000-0000-0000-0000-000000000002` | engineering |
| platform    | `c3000000-0000-0000-0000-000000000003` | backend     |
| frontend    | `c3000000-0000-0000-0000-000000000004` | engineering |
| security    | `c3000000-0000-0000-0000-000000000005` | -           |
| devops      | `c3000000-0000-0000-0000-000000000006` | -           |

### Repositories (Acme Corp)

| Name         | UUID                                   | Visibility |
|--------------|----------------------------------------|------------|
| backend-api  | `d4000000-0000-0000-0000-000000000001` | private    |
| frontend-app | `d4000000-0000-0000-0000-000000000002` | private    |
| docs         | `d4000000-0000-0000-0000-000000000003` | public     |

### Branch Protection Rules

| Name                | UUID                                   | Repo        | Pattern   |
|---------------------|----------------------------------------|-------------|-----------|
| backend-api main    | `180b0000-0000-0000-0000-000000000001` | backend-api | main      |
| backend-api release | `180b0000-0000-0000-0000-000000000002` | backend-api | release/* |

---

## How to Add Relationships in the Playground

1. Go to the **Relationships** tab in the Playground
2. Click the **+ Add** button
3. Fill in the form:
   - **Resource Type**: select from dropdown (e.g., `organization`)
   - **Resource ID**: search and select the entity (e.g., search "Acme")
   - **Relation**: select from dropdown (e.g., `owner`)
   - **Subject Type**: select from dropdown (e.g., `user`)
   - **Subject ID**: search and select the entity (e.g., search "Alice")
   - **Subject Relation** (optional): type if needed (e.g., `effective_member`)
4. Click **Create**

---

## Step 1: Organization Ownership

**Concept:** Direct role assignment. The `owner` role implies `view` permission.

### Add this relationship

| Resource Type | Resource        | Relation | Subject Type | Subject | Subject Relation |
|---------------|-----------------|----------|--------------|---------|------------------|
| organization  | Acme Corp       | owner    | user         | Alice   | -                |

### Verify

- **Log in as Alice** (`alice@gitty.dev` / `Password1!`)
  - Go to Dashboard -> Alice sees **Acme Corp** listed
- **Log in as Bob** (`bob@gitty.dev` / `Password1!`)
  - Go to Dashboard -> Bob sees **nothing** (no permissions yet)

### What happened?

Alice was given the `owner` role on Acme Corp. In the SpiceDB schema, `owner` is included in the `view` permission:

```
permission view = owner + admin + member
```

Since Bob has no relationship to any organization, his dashboard is empty.

---

## Step 2: Organization Roles

**Concept:** Role hierarchy. `owner`, `admin`, and `member` all grant `view` permission.

### Add these relationships

| Resource Type | Resource  | Relation | Subject Type | Subject | Subject Relation |
|---------------|-----------|----------|--------------|---------|------------------|
| organization  | Acme Corp | admin    | user         | Bob     | -                |
| organization  | Acme Corp | member   | user         | Charlie | -                |
| organization  | Acme Corp | member   | user         | Diana   | -                |

### Verify

- **Log in as Bob** -> Dashboard shows **Acme Corp**
- **Log in as Charlie** -> Dashboard shows **Acme Corp**
- **Log in as Diana** -> Dashboard shows **Acme Corp**

### What happened?

All three roles (`owner`, `admin`, `member`) are unioned in the `view` permission. This means any of these roles grants visibility. But they differ for other permissions:

- Only `owner` and `admin` can `invite_member`
- Only `owner` can `manage_billing`
- Only `owner` and `admin` can `create_repository`

You can verify these differences using the **Permission Tester** tab.

---

## Step 3: Repository-Organization Link

**Concept:** Repos belong to an organization. Org members inherit `view` permission on the org's repos.

### Add these relationships

| Resource Type | Resource     | Relation     | Subject Type | Subject   | Subject Relation |
|---------------|--------------|--------------|--------------|-----------|------------------|
| repository    | backend-api  | organization | organization | Acme Corp | -                |
| repository    | frontend-app | organization | organization | Acme Corp | -                |
| repository    | docs         | organization | organization | Acme Corp | -                |

### Verify

- **Log in as Alice** -> Navigate to Acme Corp -> sees all 3 repos listed
- **Log in as Bob** -> Navigate to Acme Corp -> sees all 3 repos listed
- **Log in as Charlie** -> Navigate to Acme Corp -> sees all 3 repos listed

### What happened?

The repository schema defines:

```
permission view = admin + organization->view + write + read + public_reader
```

By linking repos to the Acme Corp organization, anyone who can `view` the org (alice, bob, charlie, diana) can now also `view` the repos. No one can `push` yet though - that requires `write` or `admin` access.

---

## Step 4: Team Structure and Hierarchy

**Concept:** Nested teams with recursive `effective_member`. A member of a child team is an effective member of all parent teams.

### Add these relationships

Create the team structure and assign members. Add them one at a time:

**Team organization links:**

| Resource Type | Resource    | Relation     | Subject Type | Subject   | Subject Relation |
|---------------|-------------|--------------|--------------|-----------|------------------|
| team          | engineering | organization | organization | Acme Corp | -                |
| team          | backend     | organization | organization | Acme Corp | -                |
| team          | platform    | organization | organization | Acme Corp | -                |
| team          | frontend    | organization | organization | Acme Corp | -                |

**Team nesting (parent `child` child):**

| Resource Type | Resource    | Relation | Subject Type | Subject  | Subject Relation |
|---------------|-------------|----------|--------------|----------|------------------|
| team          | engineering | child    | team         | backend  | -                |
| team          | engineering | child    | team         | frontend | -                |
| team          | backend     | child    | team         | platform | -                |

**Team members:**

| Resource Type | Resource | Relation | Subject Type | Subject | Subject Relation |
|---------------|----------|----------|--------------|---------|------------------|
| team          | platform | member   | user         | Alice   | -                |
| team          | backend  | member   | user         | Bob     | -                |
| team          | frontend | member   | user         | Charlie | -                |

### Verify with Permission Tester

Go to the **Permission Tester** tab and check:

| Subject Type | Subject | Permission       | Resource Type | Resource    | Expected |
|--------------|---------|------------------|---------------|-------------|----------|
| user         | Alice   | effective_member | team          | engineering | **YES** (platform -> backend -> engineering) |
| user         | Bob     | effective_member | team          | engineering | **YES** (backend -> engineering) |
| user         | Charlie | effective_member | team          | engineering | **YES** (frontend -> engineering) |
| user         | Diana   | effective_member | team          | engineering | **NO** (not in any team) |

### What happened?

The team hierarchy looks like this:

```
engineering (top-level)
├── backend
│   └── platform  ← Alice is a direct member here
└── frontend      ← Charlie is a direct member here

Bob is a direct member of backend.
```

The `effective_member` permission recurses through the `child` relation:

```
permission effective_member = member + child->effective_member
```

So `engineering.effective_member` = direct members + backend.effective_member + frontend.effective_member. This means Alice, Bob, and Charlie are all effective members of the engineering team, even though none of them are direct members.

---

## Step 5: Team-Based Repository Write Access

**Concept:** Grant repository write access to a team's `effective_member`. Team hierarchy cascades to repo access.

### Add this relationship

| Resource Type | Resource    | Relation | Subject Type | Subject     | Subject Relation |
|---------------|-------------|----------|--------------|-------------|------------------|
| repository    | backend-api | write    | team         | engineering | effective_member |

### Verify with Permission Tester

| Subject Type | Subject | Permission | Resource Type | Resource    | Expected |
|--------------|---------|------------|---------------|-------------|----------|
| user         | Alice   | push       | repository    | backend-api | **YES** |
| user         | Bob     | push       | repository    | backend-api | **YES** |
| user         | Charlie | push       | repository    | backend-api | **YES** |
| user         | Diana   | push       | repository    | backend-api | **NO** |

### What happened?

The repository `write` relation accepts `team#effective_member` as a subject:

```
relation write: user | team#effective_member
```

By granting `engineering#effective_member` write access, all effective members of the engineering team (alice, bob, charlie) can now `push` to backend-api. Diana has no team membership, so she cannot push.

The `push` permission includes `write`:

```
permission push = admin + write + organization->admin
```

---

## Step 6: Direct Admin Access and Public Repos

**Concept:** Direct user-level grants and wildcard public access with `user:*`.

### Add these relationships

| Resource Type | Resource    | Relation      | Subject Type | Subject | Subject Relation |
|---------------|-------------|---------------|--------------|---------|------------------|
| repository    | backend-api | admin         | user         | Alice   | -                |
| repository    | docs        | public_reader | user         | *       | -                |

> **Note:** For the public_reader relationship, type `*` (asterisk) in the Subject ID field. This is SpiceDB's wildcard syntax meaning "all users".

### Verify with Permission Tester

| Subject Type | Subject | Permission | Resource Type | Resource    | Expected |
|--------------|---------|------------|---------------|-------------|----------|
| user         | Alice   | delete     | repository    | backend-api | **YES** (direct admin) |
| user         | Bob     | delete     | repository    | backend-api | **NO** (write only, not admin) |
| user         | Eve     | view       | repository    | docs        | **YES** (public) |
| user         | Eve     | view       | repository    | backend-api | **NO** (no access) |

### What happened?

Two different patterns demonstrated:

1. **Direct user grant:** Alice gets `admin` directly on backend-api, giving her `delete` permission (which requires `admin`).

2. **Wildcard public access:** `user:*` as `public_reader` means every user in the system can `view` the docs repo, even users from other organizations like Eve who has no other relationships.

---

## Step 7: Security Team (Read-Only Access)

**Concept:** Separate read and write access. A security/audit team can view code without being able to modify it.

### Add these relationships

| Resource Type | Resource    | Relation     | Subject Type | Subject   | Subject Relation |
|---------------|-------------|--------------|--------------|-----------|------------------|
| team          | security    | organization | organization | Acme Corp | -                |
| team          | security    | member       | user         | Diana     | -                |
| repository    | backend-api | read         | team         | security  | effective_member |

### Verify with Permission Tester

| Subject Type | Subject | Permission | Resource Type | Resource    | Expected |
|--------------|---------|------------|---------------|-------------|----------|
| user         | Diana   | pull       | repository    | backend-api | **YES** (read access) |
| user         | Diana   | push       | repository    | backend-api | **NO** (no write access) |
| user         | Diana   | view       | repository    | backend-api | **YES** (read implies view) |

### What happened?

Diana is on the security team, which has `read` access to backend-api. The schema separates read and write:

```
permission pull = admin + write + read + organization->member
permission push = admin + write + organization->admin
```

`pull` includes `read`, but `push` requires `write` or `admin`. Diana can pull (clone/fetch) the repo but cannot push changes. This is a common pattern for security audit teams that need code visibility without modification rights.

---

## Step 8: Branch Protection

**Concept:** Fine-grained branch-level restrictions. Even users who can push to a repo may be blocked from pushing to protected branches.

### Add these relationships

| Resource Type | Resource         | Relation       | Subject Type | Subject  | Subject Relation |
|---------------|------------------|----------------|--------------|----------|------------------|
| branch        | backend-api main | repository     | repository   | backend-api | -             |
| branch        | backend-api main | allowed_pusher | team         | platform | effective_member |

### Verify with Permission Tester

| Subject Type | Subject | Permission      | Resource Type | Resource         | Expected |
|--------------|---------|-----------------|---------------|------------------|----------|
| user         | Alice   | push_restricted | branch        | backend-api main | **YES** (platform member) |
| user         | Bob     | push_restricted | branch        | backend-api main | **NO** (backend, not platform) |
| user         | Charlie | push_restricted | branch        | backend-api main | **NO** (frontend, not platform) |

### What happened?

Even though Alice, Bob, and Charlie can all `push` to the backend-api repository (via the engineering team), only Alice can push to the protected `main` branch. The branch protection schema:

```
permission push_restricted = allowed_pusher + repository->admin
```

Only `allowed_pusher` (platform team) and repo admins can push to protected branches. Bob (backend team) and Charlie (frontend team) are blocked at the branch level despite having repo-level push access.

This demonstrates **layered access control**: repo-level permissions are necessary but not sufficient for protected branches.

---

## Step 9: Multi-Organization Isolation

**Concept:** Organizations are isolated from each other. Users in one org cannot see resources in another.

### Add these relationships

| Resource Type | Resource  | Relation | Subject Type | Subject | Subject Relation |
|---------------|-----------|----------|--------------|---------|------------------|
| organization  | TechStart | owner    | user         | Eve     | -                |
| organization  | TechStart | admin    | user         | Frank   | -                |

### Verify

- **Log in as Eve** -> Dashboard shows **TechStart only**, NOT Acme Corp
- **Log in as Alice** -> Dashboard shows **Acme Corp only**, NOT TechStart
- **Log in as Frank** -> Dashboard shows **TechStart only**

### What happened?

SpiceDB provides inherent isolation between organizations. Eve is the owner of TechStart but has no relationship to Acme Corp (except public repos from Step 6). Alice is the owner of Acme Corp but has no relationship to TechStart.

There is no "super admin" or global visibility - access is strictly based on the relationships you define. This is a fundamental property of Relationship-Based Access Control (ReBAC).

---

## Concept Summary

| Step | Concept                    | Key Takeaway |
|------|----------------------------|--------------|
| 1    | Direct role assignment      | `owner` role implies `view` permission |
| 2    | Role hierarchy              | Multiple roles (`owner`, `admin`, `member`) can grant the same permission |
| 3    | Resource-org linking        | Org membership cascades to repo visibility |
| 4    | Recursive team membership   | `effective_member` traverses the `child` relation up the team tree |
| 5    | Subject relations           | `team#effective_member` grants access to all effective members |
| 6    | Direct grants + wildcards   | Users can be granted access directly; `user:*` makes resources public |
| 7    | Read/write separation       | Security teams can audit code without modification rights |
| 8    | Branch protection           | Layered access: repo push + branch push are independent checks |
| 9    | Org isolation               | No cross-org leakage without explicit relationships |

---

## Resetting

To start over, bring down the stack and remove volumes:

```bash
docker compose down -v
SEED_SPICEDB=false docker compose up -d
```

To load **all** permissions at once (skip the step-by-step):

```bash
docker compose down -v
docker compose up -d
```
