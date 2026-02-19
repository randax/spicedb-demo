# SpiceDB Permissions Demo Guide

Run this as a strict, repeatable walkthrough in either Evolve Mode (build from minimal schema) or Preloaded Mode (fully prepared rehearsal state).

## Demo Outcome
1. In Evolve Mode, build the permission model incrementally from minimal schema `definition user {}`.
2. Keep assertions green at the end of each step.
3. Confirm app UI behavior matches expected org and repository visibility.

## Choose Start Mode
Choose one start mode before you begin.

- **Evolve Mode (default):** Start from minimal schema `definition user {}` and build the schema and relationships step by step.
- **Preloaded Mode (optional):** Start with fully developed schema and pre-populated relationships for fast rehearsal.

Hard rule when switching modes: always run `docker compose down -v` first.

## Frontend Compatibility Guardrail
Use only relation names currently supported in the frontend relationship form.

| Resource Type | Allowed Relations |
|---------------|-------------------|
| `organization` | `owner`, `admin`, `member`, `billing` |
| `team` | `organization`, `child`, `member` |
| `repository` | `organization`, `admin`, `write`, `read`, `public_reader` |
| `pull_request` | `repository`, `author`, `reviewer` |
| `branch` | `repository`, `allowed_pusher`, `allowed_deleter` |

Hard rule: do not introduce new relation names in this guide.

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

### Login and Navigation Shortcuts
- App: <http://localhost:3000>
- Playground: <http://localhost:3000/playground>
- Sign out first: <http://localhost:3000/api/auth/signout>
- Shared password for all users: `Password1!`

---

## Step 0A: Start Evolve Mode

### Goal
Start from minimal schema and evolve forward.

### Actions (UI clicks)
1. In terminal, run:
   ```bash
   docker compose down -v
   SEED_SPICEDB=false docker compose up -d
   docker compose ps
   ```
2. Open <http://localhost:3000/playground> and sign in.
3. Open the `Schema` tab.
4. Replace schema content with:
   ```zed
   definition user {}
   ```
5. Click `Validate`, then `Apply Schema`.
6. Open `Versions` tab and save version name `E0-USER-ONLY`.

### Expected Pass Condition
`docker compose ps` shows `gitty-api`, `gitty-frontend`, `gitty-zitadel`, and `gitty-spicedb` as running/healthy, and current schema is exactly `definition user {}`.

### If It Fails
- Wait 30-60 seconds and run `docker compose ps` again.
- If any service is not healthy, inspect logs with `docker compose logs <service-name>`.
- If schema apply fails, confirm the schema editor contains only `definition user {}`.

---

## Step 0B: Start Preloaded Mode

### Goal
Start with fully developed schema and populated relationships.

### Actions (UI clicks)
1. In terminal, run:
   ```bash
   docker compose down -v
   SEED_SPICEDB=true docker compose up -d
   docker compose ps
   ```
2. Optional seed verification:
   ```bash
   ./scripts/verify-seed-data.sh
   ```
3. Open <http://localhost:3000/playground> and sign in.

### Expected Pass Condition
`docker compose ps` shows `gitty-api`, `gitty-frontend`, `gitty-zitadel`, and `gitty-spicedb` as running/healthy, and relationships are already present in Playground.

### If It Fails
- Run `docker compose down -v` and retry Step 0B.
- If verification fails, inspect `seed-spicedb`, `gitty-api`, and `postgresql` logs.

---

## Evolve Mode Canonical Schema Build (Required Before Step 1)

Run this section only if you started with **Step 0A (Evolve Mode)**.

1. **Stage E1 - Add `organization` definition**
   - In `Schema` tab, append:
   ```zed
   definition organization {
       relation owner: user
       relation admin: user
       relation member: user
       relation billing: user

       permission create_team = admin + owner
       permission create_repository = admin + owner
       permission invite_member = admin + owner
       permission manage_billing = billing + owner
       permission view = member + admin + owner
   }
   ```
   - Click `Validate` then `Apply Schema`.
   - Save version `E1-ORGANIZATION`.

2. **Stage E2 - Add `team` definition**
   - In `Schema` tab, append:
   ```zed
   definition team {
       relation organization: organization
       relation child: team
       relation member: user

       permission effective_member = member + child->effective_member

       permission view = effective_member + organization->view
       permission manage = organization->admin + organization->owner
       permission add_member = organization->admin + organization->owner
   }
   ```
   - Click `Validate` then `Apply Schema`.
   - Save version `E2-TEAM`.

3. **Stage E3 - Add `repository` definition**
   - In `Schema` tab, append:
   ```zed
   definition repository {
       relation organization: organization
       relation admin: user | team#effective_member
       relation write: user | team#effective_member
       relation read: user | team#effective_member
       relation public_reader: user:*

       permission delete = admin
       permission push = write + admin
       permission pull = view
       permission manage_access = admin + organization->owner
       permission view = public_reader + read + write + admin + organization->view
   }
   ```
   - Click `Validate` then `Apply Schema`.
   - Save version `E3-REPOSITORY`.

4. **Stage E4 - Add `pull_request` definition**
   - In `Schema` tab, append:
   ```zed
   definition pull_request {
       relation repository: repository
       relation author: user
       relation reviewer: user

       permission view = repository->pull
       permission approve = repository->write - author
       permission merge = repository->write
       permission close = repository->write + author
   }
   ```
   - Click `Validate` then `Apply Schema`.
   - Save version `E4-PULL-REQUEST`.

5. **Stage E5 - Add `branch` definition**
   - In `Schema` tab, append:
   ```zed
   definition branch {
       relation repository: repository
       relation allowed_pusher: user | team#effective_member
       relation allowed_deleter: user | team#effective_member

       permission push_unrestricted = repository->push
       permission push_restricted = allowed_pusher + repository->admin
       permission delete_unrestricted = repository->delete
       permission delete_restricted = allowed_deleter + repository->admin
   }
   ```
   - Click `Validate` then `Apply Schema`.
   - Save version `E5-BRANCH`.

After Stage E5, continue to Step 1.

---

## Preloaded Mode Fast-Start Path

If you started with **Step 0B (Preloaded Mode)**:
1. Skip `Evolve Mode Canonical Schema Build` and skip relationship-creation steps.
2. Jump directly to `End-to-End Verification` and run the assertion matrix.
3. Use app UI spot checks from Steps 1-9 as needed.
4. Optional rollback exercise:
   - Open `Versions` tab.
   - Compare `v1.0.1` and `v1.0.0`.
   - Roll back to `v1.0.0` and run validation (expect repository-visibility canary failures).
   - Roll forward by rolling back to latest `v1.0.1` and run validation again.

---

## Step 1: Organization Ownership

### Goal
Create the first org relationship and prove owner can view the organization.

### Actions (UI clicks)
1. Open <http://localhost:3000/playground> and sign in as `alice@gitty.dev` / `Password1!`.
2. Go to `Relationships` tab.
3. Click `Add Relationship`.
4. Fill and submit:
   - Resource Type: `organization`
   - Resource ID: `b2000000-0000-0000-0000-000000000001` (Acme Corp)
   - Relation: `owner`
   - Subject Type: `user`
   - Subject ID: `a1000000-0000-0000-0000-000000000001` (Alice)
5. Verify UI outcome:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as Alice
   - Go to `Dashboard`
   - Confirm Acme Corp is visible

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `organization` | `b2000000-0000-0000-0000-000000000001` | `owner` | `user` | `a1000000-0000-0000-0000-000000000001` | - |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000001` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm relationship was created with exact UUIDs.
- Confirm assertion subject/resource strings use `type:id` format.

---

## Step 2: Organization Roles

### Goal
Add admin/member roles and confirm org visibility for those roles.

### Actions (UI clicks)
1. Stay in Playground `Relationships` tab.
2. Add the three relationships from the table below.
3. Verify UI outcome for each user:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as user
   - Go to `Dashboard`
   - Confirm Acme Corp is visible for Bob, Charlie, and Diana

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `organization` | `b2000000-0000-0000-0000-000000000001` | `admin` | `user` | `a1000000-0000-0000-0000-000000000002` | - |
| `organization` | `b2000000-0000-0000-0000-000000000001` | `member` | `user` | `a1000000-0000-0000-0000-000000000003` | - |
| `organization` | `b2000000-0000-0000-0000-000000000001` | `member` | `user` | `a1000000-0000-0000-0000-000000000004` | - |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertTrue` | `user:a1000000-0000-0000-0000-000000000001` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Keep | `assertFalse` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Deny |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000002` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000004` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000004` | `manage_billing` | `organization:b2000000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Recheck relation names: use `admin` and `member` exactly.
- Recheck that all subjects are Acme users, not TechStart users.

---

## Step 3: Repository-Organization Link

### Goal
Link repositories to Acme and confirm org members can view repos through org visibility.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add the three relationships below.
2. Verify UI outcome:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as `charlie@gitty.dev`
   - Navigate to `Organizations` -> `Acme Corp`
   - Confirm repos `backend-api`, `frontend-app`, and `docs` are listed

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `repository` | `d4000000-0000-0000-0000-000000000001` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `repository` | `d4000000-0000-0000-0000-000000000002` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `repository` | `d4000000-0000-0000-0000-000000000003` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm each repository has exactly one `organization` relation to Acme.
- Confirm resource type is `repository`, not `organization`.

---

## Step 3A: Schema Checkpoint 1 (Expression Change Only)

### Goal
Show how a permission-expression change flips an existing assertion, then restore it.

### Actions (UI clicks)
1. Open Playground `Versions` tab and save version name `S3-BASELINE`.
2. Open `Schema` tab.
3. Find repository `view` permission and temporarily remove org inheritance.
4. Apply schema and save version `S3-BREAK-ORG-INHERITANCE`.

Temporary schema edit:
```zed
permission view = public_reader + read + write + admin
```

5. Run validation and confirm one known failure appears.
6. In `Schema` tab, restore the original expression, apply, and save `S3-RESTORED`.

Restore schema line:
```zed
permission view = public_reader + read + write + admin + organization->view
```

### Relationships to Add
None.

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep (canary) | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |

### Run Validation
1. Run once after the breaking edit: expect failure for the canary assertion.
2. Run again after restore: expect all assertions pass.

### Expected Result
The canary assertion flips to fail during the checkpoint and returns to pass after restore.

### If It Fails
- Confirm you edited only the `permission view` expression and restored it exactly.
- Confirm current schema is the restored version before continuing.

---

## Step 4: Team Structure and Recursive Membership

### Goal
Create team hierarchy and prove recursive `effective_member` behavior.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add all relationships below.
2. Open `Permission Tester` to spot-check `effective_member` before assertions if needed.

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `team` | `c3000000-0000-0000-0000-000000000001` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `team` | `c3000000-0000-0000-0000-000000000002` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `team` | `c3000000-0000-0000-0000-000000000003` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `team` | `c3000000-0000-0000-0000-000000000004` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `team` | `c3000000-0000-0000-0000-000000000001` | `child` | `team` | `c3000000-0000-0000-0000-000000000002` | - |
| `team` | `c3000000-0000-0000-0000-000000000001` | `child` | `team` | `c3000000-0000-0000-0000-000000000004` | - |
| `team` | `c3000000-0000-0000-0000-000000000002` | `child` | `team` | `c3000000-0000-0000-0000-000000000003` | - |
| `team` | `c3000000-0000-0000-0000-000000000003` | `member` | `user` | `a1000000-0000-0000-0000-000000000001` | - |
| `team` | `c3000000-0000-0000-0000-000000000002` | `member` | `user` | `a1000000-0000-0000-0000-000000000002` | - |
| `team` | `c3000000-0000-0000-0000-000000000004` | `member` | `user` | `a1000000-0000-0000-0000-000000000003` | - |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000001` | `effective_member` | `team:c3000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000002` | `effective_member` | `team:c3000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `effective_member` | `team:c3000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000004` | `effective_member` | `team:c3000000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm `child` direction is parent -> child.
- Confirm user membership is set on child teams, not directly on engineering.

---

## Step 5: Team-Based Repository Write Access

### Goal
Grant repository `write` via `team#effective_member` and verify push access.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add the relationship below.
2. Verify UI outcome:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as Bob
   - Navigate to `Organizations` -> `Acme Corp` -> `backend-api`
   - Confirm repository is visible and writable operations are available where expected

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `repository` | `d4000000-0000-0000-0000-000000000001` | `write` | `team` | `c3000000-0000-0000-0000-000000000001` | `effective_member` |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertFalse` | `user:a1000000-0000-0000-0000-000000000004` | `effective_member` | `team:c3000000-0000-0000-0000-000000000001` | Deny |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000001` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000002` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000003` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000004` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm Subject Relation is exactly `effective_member`.
- Confirm relation is `write`, not `read`.

---

## Step 6: Direct Admin Access and Public Repository

### Goal
Show direct user grant and wildcard public visibility.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add the two relationships below.
2. Verify UI outcome for public access:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as Eve
   - Navigate to repository list/search
   - Confirm `docs` is viewable while `backend-api` remains restricted

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `repository` | `d4000000-0000-0000-0000-000000000001` | `admin` | `user` | `a1000000-0000-0000-0000-000000000001` | - |
| `repository` | `d4000000-0000-0000-0000-000000000003` | `public_reader` | `user` | `*` | - |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertTrue` | `user:a1000000-0000-0000-0000-000000000002` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000001` | `delete` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000002` | `delete` | `repository:d4000000-0000-0000-0000-000000000001` | Deny |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `repository:d4000000-0000-0000-0000-000000000003` | Allow |
| Keep | `assertFalse` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm wildcard subject is exactly `*` with subject type `user`.
- Confirm `admin` grant was applied to `backend-api`, not `docs`.

---

## Step 7: Security Team Read-Only Access

### Goal
Grant read-only repository access to security team and keep write denied.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add the three relationships below.
2. Verify UI outcome:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as Diana
   - Navigate to `Acme Corp` -> `backend-api`
   - Confirm she can view/read but cannot push

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `team` | `c3000000-0000-0000-0000-000000000005` | `organization` | `organization` | `b2000000-0000-0000-0000-000000000001` | - |
| `team` | `c3000000-0000-0000-0000-000000000005` | `member` | `user` | `a1000000-0000-0000-0000-000000000004` | - |
| `repository` | `d4000000-0000-0000-0000-000000000001` | `read` | `team` | `c3000000-0000-0000-0000-000000000005` | `effective_member` |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertFalse` | `user:a1000000-0000-0000-0000-000000000004` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Deny |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000004` | `pull` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000004` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm team membership is on `security` team.
- Confirm repository relation is `read` with subject relation `effective_member`.

---

## Step 7A: Schema Checkpoint 2 (Expression Change Only)

### Goal
Temporarily tighten `push` permission, observe assertion failure, then restore.

### Actions (UI clicks)
1. Open Playground `Versions` tab and save `S7-BASELINE`.
2. Open `Schema` tab.
3. Change repository push permission line from:
   ```zed
   permission push = write + admin
   ```
   to:
   ```zed
   permission push = admin
   ```
4. Apply schema and save `S7-PUSH-ADMIN-ONLY`.
5. Run validation and confirm Bob push assertion fails.
6. Restore:
   ```zed
   permission push = write + admin
   ```
7. Apply schema and save `S7-RESTORED`.

### Relationships to Add
None.

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep (canary) | `assertTrue` | `user:a1000000-0000-0000-0000-000000000002` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |

### Run Validation
1. Run after temporary tightening: expect canary failure.
2. Run after restore: expect all assertions pass.

### Expected Result
The canary assertion fails only during the temporary edit and passes after restore.

### If It Fails
- Confirm the push line was restored exactly to `write + admin`.
- Confirm current schema version is `S7-RESTORED` before continuing.

---

## Step 8: Branch Protection Restriction

### Goal
Enforce branch-level restriction with `allowed_pusher`.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add the two relationships below.
2. Verify UI outcome:
   - Open <http://localhost:3000/api/auth/signout>, sign in as Alice, and confirm restricted push path is allowed on `backend-api main`.
   - Repeat for Bob and Charlie and confirm restricted push is denied.

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `branch` | `180b0000-0000-0000-0000-000000000001` | `repository` | `repository` | `d4000000-0000-0000-0000-000000000001` | - |
| `branch` | `180b0000-0000-0000-0000-000000000001` | `allowed_pusher` | `team` | `c3000000-0000-0000-0000-000000000003` | `effective_member` |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertTrue` | `user:a1000000-0000-0000-0000-000000000002` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000001` | `push_restricted` | `branch:180b0000-0000-0000-0000-000000000001` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000002` | `push_restricted` | `branch:180b0000-0000-0000-0000-000000000001` | Deny |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000003` | `push_restricted` | `branch:180b0000-0000-0000-0000-000000000001` | Deny |

### Run Validation
In `Assertions` tab, click `Run Validation`.

### Expected Result
All assertions pass.

### If It Fails
- Confirm branch `repository` relation points to `backend-api` UUID.
- Confirm `allowed_pusher` points to `platform` team with `effective_member`.

---

## Step 9: Multi-Organization Isolation + Rollback Drill

### Goal
Prove cross-org isolation and validate rollback workflow.

### Actions (UI clicks)
1. In Playground `Relationships` tab, add TechStart ownership/admin relationships below.
2. Verify UI outcome:
   - Open <http://localhost:3000/api/auth/signout>
   - Sign in as Eve -> `Dashboard` shows TechStart only
   - Sign in as Alice -> `Dashboard` shows Acme only
3. Open Playground `Versions` tab.
4. Compare versions `S7-PUSH-ADMIN-ONLY` vs `S7-RESTORED`.
5. Roll back to `S7-PUSH-ADMIN-ONLY`, run validation, observe push canary failure.
6. Roll back to `S7-RESTORED`, run validation again.

### Relationships to Add
| Resource Type | Resource ID | Relation | Subject Type | Subject ID | Subject Relation |
|---------------|-------------|----------|--------------|------------|------------------|
| `organization` | `b2000000-0000-0000-0000-000000000002` | `owner` | `user` | `a1000000-0000-0000-0000-000000000005` | - |
| `organization` | `b2000000-0000-0000-0000-000000000002` | `admin` | `user` | `a1000000-0000-0000-0000-000000000006` | - |

### Assertions to Add/Update
| Change | Type | Subject | Permission | Resource | Expected |
|--------|------|---------|------------|----------|----------|
| Keep | `assertFalse` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Deny |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000005` | `view` | `organization:b2000000-0000-0000-0000-000000000002` | Allow |
| Add | `assertTrue` | `user:a1000000-0000-0000-0000-000000000006` | `view` | `organization:b2000000-0000-0000-0000-000000000002` | Allow |
| Add | `assertFalse` | `user:a1000000-0000-0000-0000-000000000001` | `view` | `organization:b2000000-0000-0000-0000-000000000002` | Deny |

### Run Validation
1. Run immediately after adding isolation relationships: expect pass.
2. Run after rollback to `S7-PUSH-ADMIN-ONLY`: expect Bob push canary failure.
3. Run after rollback back to `S7-RESTORED`: expect pass.

### Expected Result
Isolation assertions pass and rollback reproduces then resolves the known canary failure.

### If It Fails
- Confirm you rolled back to the correct named version.
- Confirm schema returns to `S7-RESTORED` before finalizing.

---

## End-to-End Verification

Run these checks in `Assertions` and confirm all pass at final state:

| Scenario | Subject | Permission | Resource | Expected |
|----------|---------|------------|----------|----------|
| Owner can view org | `user:a1000000-0000-0000-0000-000000000001` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Allow |
| Non-member cannot view other org | `user:a1000000-0000-0000-0000-000000000005` | `view` | `organization:b2000000-0000-0000-0000-000000000001` | Deny |
| Org link grants repo view | `user:a1000000-0000-0000-0000-000000000003` | `view` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Recursive team membership works | `user:a1000000-0000-0000-0000-000000000001` | `effective_member` | `team:c3000000-0000-0000-0000-000000000001` | Allow |
| Team write grants push | `user:a1000000-0000-0000-0000-000000000002` | `push` | `repository:d4000000-0000-0000-0000-000000000001` | Allow |
| Public reader works | `user:a1000000-0000-0000-0000-000000000005` | `view` | `repository:d4000000-0000-0000-0000-000000000003` | Allow |
| Branch restriction blocks non-platform | `user:a1000000-0000-0000-0000-000000000002` | `push_restricted` | `branch:180b0000-0000-0000-0000-000000000001` | Deny |
| Branch restriction allows platform member | `user:a1000000-0000-0000-0000-000000000001` | `push_restricted` | `branch:180b0000-0000-0000-0000-000000000001` | Allow |
| Cross-org isolation holds | `user:a1000000-0000-0000-0000-000000000001` | `view` | `organization:b2000000-0000-0000-0000-000000000002` | Deny |

---

## Reset and Rerun

### Evolve Mode Reset (full learning flow)
Use this when you want to start from minimal schema and re-run schema evolution:

```bash
docker compose down -v
SEED_SPICEDB=false docker compose up -d
```

### Preloaded Mode Reset (fully developed schema + relations)
Use this for rehearsal or time-constrained demos:

```bash
docker compose down -v
SEED_SPICEDB=true docker compose up -d
```

Preloaded Mode is valid for rehearsal, but it skips schema-building learning.
