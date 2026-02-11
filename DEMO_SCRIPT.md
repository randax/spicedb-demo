# Gitty Demo Script

Step-by-step presentation scenarios demonstrating SpiceDB authorization patterns.

## Introduction

Gitty is a GitHub clone built to demonstrate fine-grained, relationship-based access control (ReBAC) using [SpiceDB](https://authzed.com/spicedb). It showcases how real-world authorization problems — team hierarchies, repository permissions, branch protection, and PR approval workflows — can be modeled and enforced using SpiceDB's schema language.

**Target Audience**: Engineering teams evaluating SpiceDB, developers learning about ReBAC patterns, and anyone interested in modern authorization systems.

## Setup Instructions

1. Start the demo environment:
   ```bash
   docker-compose up -d
   ```
2. Wait for all services to be healthy (about 2 minutes on first startup).
3. Access the frontend at http://localhost:3000

### Demo Credentials

| User    | Email               | Role              | Org           |
|---------|---------------------|-------------------|---------------|
| Alice   | alice@acme.com      | Owner             | Acme Corp     |
| Bob     | bob@acme.com        | Admin             | Acme Corp     |
| Charlie | charlie@acme.com    | Member            | Acme Corp     |
| Diana   | diana@acme.com      | Member (Security) | Acme Corp     |
| Eve     | eve@techstart.io    | Owner             | TechStart     |
| Frank   | frank@techstart.io  | Admin             | TechStart     |
| Grace   | grace@opensource.org | Owner             | OpenSource    |
| Henry   | henry@opensource.org | Member            | OpenSource    |

---

## Scenario 1: Hierarchical Permissions

**Demonstrates**: Team nesting, computed permissions, inherited access

### Setup
Show the team hierarchy in Acme Corp:
```
Engineering
├── Backend
│   └── Platform (Alice is a member)
└── Frontend (Charlie is a member)
```

The `engineering` team has `write` access to the `backend-api` repository.

### Steps
1. Navigate to Acme Corp → Teams tab
2. Show the team hierarchy (Engineering → Backend → Platform)
3. Click into Alice's profile — she's a member of the Platform team
4. Navigate to the `backend-api` repository
5. Toggle the Debug Panel to show SpiceDB checks
6. Show that Alice can push to the repo despite being in the Platform team (3 levels deep)

### Expected Outcome
The debug panel shows the permission path:
```
user:alice → team:platform#member → team:backend#effective_member → team:engineering#effective_member → repository:backend-api#write
```

### SpiceDB Concepts
- **Computed permissions**: `effective_member = member + child->effective_member`
- **Team nesting**: Child team members inherit parent team permissions
- **Relationship traversal**: SpiceDB walks the graph to resolve permissions

### Talking Points
- "Notice how Alice never had direct access to the repo. SpiceDB computed her access through 3 levels of team nesting."
- "This is the power of ReBAC — permissions are derived from relationships, not static role assignments."
- "Adding Alice to Platform automatically grants her all permissions that flow through Engineering."

---

## Scenario 2: Additive Permissions

**Demonstrates**: Permission union, multiple access paths

### Setup
- Alice has `write` access to `backend-api` via the Engineering team hierarchy
- Alice also has direct `admin` access to `backend-api`

### Steps
1. Show Alice's team membership (Platform → Backend → Engineering → write)
2. Show Alice's direct admin relationship on `backend-api`
3. Check Alice's effective permissions on the repository
4. Toggle Debug Panel to see both access paths

### Expected Outcome
Alice's effective permission is `admin` (the highest level). The debug panel shows both relationships contributing to her access.

### SpiceDB Concepts
- **Union of permissions**: `push = write + admin` — if either is satisfied, permission is granted
- **Multiple access paths**: A user can have permissions from multiple sources
- **No permission conflicts**: Permissions are additive, never subtractive (except for `approve = write - author`)

### Talking Points
- "SpiceDB permissions are additive by default. Alice gets the union of all her access paths."
- "This eliminates the 'which role wins' problem in traditional RBAC systems."
- "The exclusion operator (`-`) is only used where explicitly needed, like preventing PR authors from approving their own PRs."

---

## Scenario 3: Complex PR Approval

**Demonstrates**: Branch protection rules, required approvals, team-based review requirements

### Setup
The `backend-api` repository has branch protection on `main`:
- Requires 2 approvals
- Requires code owner approval
- Requires Security team review
- Requires Backend team review

### Steps
1. Navigate to `backend-api` → Pull Requests → PR #4 (Pagination)
2. Show the branch protection status panel
3. Bob has requested changes — show the review list
4. As a Backend team member, Bob submits an approval
5. Show that the merge button is still disabled (need Security team approval)
6. Diana (Security team) submits an approval
7. Show the merge button becomes enabled

### Expected Outcome
PR can only merge when all branch protection requirements are satisfied: 2 approvals, including one from Security team and one from Backend team.

### SpiceDB Concepts
- **Conditional permissions**: Merge requires multiple conditions to be satisfied
- **Team-based reviews**: Required reviewer teams enforce who must approve
- **Author exclusion**: `approve = repository->write - author` prevents self-approval

### Talking Points
- "Branch protection combines database rules with SpiceDB permission checks."
- "Required reviewer teams ensure that the right people review the right code."
- "The `approve` permission uses SpiceDB's exclusion operator to prevent PR authors from approving their own changes."

---

## Scenario 4: Code Owners

**Demonstrates**: File-based authorization, CODEOWNERS integration

### Setup
The `backend-api` repository has a CODEOWNERS file:
```
* @acme/engineering
/src/main/java/com/acme/api/auth/* @acme/security
/docs/* @alice
```

### Steps
1. Navigate to `backend-api` → Code tab → CODEOWNERS file
2. Show the CODEOWNERS rules
3. Open PR #3 (SQL injection fix) which touches auth files
4. Show that Security team approval was required (Diana approved)
5. Explain how CODEOWNERS patterns map to SpiceDB relationships

### Expected Outcome
Changes to security-sensitive files require Security team approval, demonstrating file-level authorization rules.

### SpiceDB Concepts
- **File-based authorization**: CODEOWNERS patterns determine required reviewers
- **Team-based ownership**: Teams own directories, not just individuals
- **Layered protection**: CODEOWNERS + branch protection rules work together

### Talking Points
- "CODEOWNERS is a real-world pattern from GitHub that maps naturally to SpiceDB relationships."
- "Each CODEOWNERS rule creates authorization requirements that SpiceDB can enforce."
- "This ensures domain experts review changes to their area of expertise."

---

## Scenario 5: Git Operations

**Demonstrates**: Git protocol authorization, PAT validation

### Setup
Each user has a pre-seeded Personal Access Token (PAT) for git operations.

Demo PATs (format: `gitty_pat_<prefix>_<random>`):

| User    | Raw Token                                                    |
|---------|--------------------------------------------------------------|
| Alice   | `gitty_pat_a1b2c3d4_demo-alice-acme-token-for-gitty`        |
| Bob     | `gitty_pat_b1b2c3d4_demo-bob-acme-token-for-gitty`          |
| Charlie | `gitty_pat_c1b2c3d4_demo-charlie-acme-token-for-gitty`      |
| Diana   | `gitty_pat_d1b2c3d4_demo-diana-acme-token-for-gitty`        |
| Eve     | `gitty_pat_e1b2c3d4_demo-eve-techstart-token-for-gitty`     |
| Frank   | `gitty_pat_f1b2c3d4_demo-frank-techstart-token-for-gitty`   |
| Grace   | `gitty_pat_91b2c3d4_demo-grace-opensource-token-for-gitty`   |
| Henry   | `gitty_pat_81b2c3d4_demo-henry-opensource-token-for-gitty`   |

### Steps
1. Show the PAT management page
2. Clone a repository using a PAT:
   ```bash
   git clone http://alice:gitty_pat_a1b2c3d4_demo-alice-acme-token-for-gitty@localhost:8081/acme/backend-api.git
   ```
3. Make a change and push to a feature branch
4. Show the git server logs — SpiceDB authorization checks are logged
5. Try pushing to `main` — show that branch protection blocks it (unless user is in Platform team)

### Expected Outcome
Git push/pull operations are authorized via SpiceDB. Branch protection is enforced at the git protocol level.

### SpiceDB Concepts
- **Git protocol authorization**: Every git operation checks SpiceDB
- **PAT validation**: Tokens are validated and mapped to SpiceDB subjects
- **Branch-level permissions**: `push_restricted` checks allowed_pusher relationship

### Talking Points
- "Authorization happens at the git protocol level, not just the web UI."
- "Every push and pull is a SpiceDB permission check in real-time."
- "Branch protection rules are enforced consistently across both the UI and git protocol."

---

## Scenario 6: Permission Denied

**Demonstrates**: Authorization failures, debugging

### Setup
Henry is a member of OpenSource Foundation. He has no access to Acme Corp's private repositories.

### Steps
1. Log in as Henry
2. Try to access `backend-api` repository (private, Acme Corp)
3. Show the permission denied page with educational message
4. Toggle Debug Panel to see the SpiceDB check details
5. Show that Henry CAN view the public `docs` and `community-tools` repositories

### Expected Outcome
Clear error message explaining why access was denied, with SpiceDB check details visible in debug mode.

### SpiceDB Concepts
- **Authorization failures**: SpiceDB returns NO_PERMISSION with context
- **Public vs private**: `public_reader: user:*` grants universal view access
- **Debugging**: SpiceDB traces show exactly which relationships were evaluated

### Talking Points
- "When access is denied, SpiceDB can tell you exactly why — which relationships were missing."
- "Public repositories use the wildcard subject `user:*` to grant read access to everyone."
- "The debug panel is invaluable for understanding and troubleshooting authorization decisions."

---

## Scenario 7: Exploring SpiceDB with the Playground

**Demonstrates**: Interactive schema editing, permission testing, relationship visualization

### Setup
Navigate to the **Playground** from the main navigation bar.

### Steps
1. Open the **Schema** tab — show the Monaco editor with SpiceDB syntax highlighting
2. Make a small change (e.g., add a new permission) and click **Validate** to check for errors
3. Click **Apply Schema** to push the change to SpiceDB in real-time
4. Switch to the **Relationships** tab — browse all SpiceDB relationships with filtering
5. Click **Add Relationship** to create a new relationship and see it appear in the list
6. Open the **Permission Tester** panel at the bottom — enter `user:alice`, `push`, `repository:backend-api`
7. Click **Check Permission** and observe the ALLOWED/DENIED result with reasoning
8. Switch to the **Assertions** tab — create assertions like "alice CAN push backend-api"
9. Click **Run All** to validate all assertions at once
10. Switch to the **Versions** tab — show the version history and diff between versions

### Expected Outcome
The Playground provides a complete interactive environment for exploring and modifying SpiceDB policies.

### SpiceDB Concepts
- **Schema validation**: Changes are validated against SpiceDB before applying
- **Real-time testing**: Permission checks are executed live against the running SpiceDB instance
- **Assertions**: Define expected outcomes to verify your authorization model
- **Versioning**: Track schema evolution with rollback support

### Talking Points
- "The Playground lets you experiment with authorization policies without writing code."
- "Permission testing gives you instant feedback on whether your schema works as expected."
- "Assertions act as a test suite for your authorization model."
- "Schema versioning provides an audit trail of all changes to your permission model."

---

## Tips for Presenters

- **Start with the interactive tour** — it provides a natural narrative arc
- **Use the debug panel liberally** — it's the key differentiator from traditional auth demos
- **Show the SpiceDB schema** — use the Playground's Schema Editor to explain the permission model
- **Contrast with RBAC** — highlight how team nesting and computed permissions surpass static role assignments
- **Keep scenarios focused** — each scenario demonstrates 1-2 key concepts
- **Encourage questions** — the demo is designed to answer "but what if..." scenarios
- **Use the Playground** — let the audience interact with permissions in real-time
