# Gitty - GitHub Clone with SpiceDB Authorization

A GitHub clone demonstrating SpiceDB authorization patterns. This project showcases fine-grained, relationship-based access control (ReBAC) using [SpiceDB](https://authzed.com/spicedb) with a two-service backend architecture and a Next.js frontend.

## Why SpiceDB?

Traditional RBAC systems struggle with complex authorization requirements like nested team hierarchies, additive permissions, and conditional approval workflows. SpiceDB solves this by modeling authorization as a graph of relationships, enabling:

- **Computed permissions** that traverse team hierarchies automatically
- **Additive access paths** where users get the union of all their permissions
- **Fine-grained controls** down to individual branches and files
- **Consistent enforcement** across web UI and git protocol

## Architecture

```mermaid
graph TB
    FE[Frontend<br/>Next.js 14] --> API[Backend API<br/>Spring Boot]
    GIT_CLIENT[Git Client] --> GIT[Backend Git<br/>Spring Boot + JGit]
    API --> PG[(PostgreSQL)]
    GIT --> PG
    API --> SDB[SpiceDB]
    GIT --> SDB
    API --> ZIT[Zitadel<br/>Identity]
    FE --> ZIT

    SEED_SDB[seed-spicedb] --> SDB
    INIT_GIT[init-git-repos] --> GIT_REPOS[(Git Repos<br/>Volume)]
    GIT --> GIT_REPOS
```

- **Backend API** (`backend-api`): Spring Boot REST API for the web application
- **Backend Git** (`backend-git`): Spring Boot Git protocol server (JGit + SpiceDB)
- **Frontend** (`frontend`): Next.js 14 with App Router and Tailwind CSS
- **PostgreSQL**: Shared database for all services
- **SpiceDB**: Fine-grained authorization engine
- **Zitadel**: Identity and access management

## SpiceDB Authorization Patterns

The demo showcases these key authorization patterns (managed via the SpiceDB Playground at `/playground`):

### Hierarchical Permissions (Team Nesting)
```
definition team {
    relation child: team
    relation member: user
    permission effective_member = member + child->effective_member
}
```
Members of child teams are automatically effective members of parent teams. Alice in Platform team inherits Backend and Engineering team permissions.

### Role-Based Org Access
```
definition organization {
    relation owner: user
    relation admin: user
    relation member: user
    permission create_repository = admin + owner
}
```

### Repository Access via Teams
```
definition repository {
    relation write: user | team#effective_member
    relation admin: user | team#effective_member
    permission push = write + admin
}
```
Repository access is granted to teams or users. Permissions are additive.

### PR Approval with Author Exclusion
```
definition pull_request {
    permission approve = repository->write - author
}
```
Anyone with write access can approve, except the PR author.

### Branch Protection
```
definition branch {
    relation allowed_pusher: user | team#effective_member
    permission push_restricted = allowed_pusher + repository->admin
}
```

## Prerequisites

- Docker 24.0+ and Docker Compose 2.20+
- At least 4GB RAM available for Docker
- Ports available: 3000, 5432, 8080, 8081, 8082, 50051

## Quick Start

```bash
# Clone the repository
git clone <repo-url> && cd spicedb-demo

# Copy environment template
cp .env.example .env

# Start all services
docker-compose up -d
```

Wait for all services to be healthy (first startup takes ~2 minutes for seed data), then access:

| Service         | URL                                  |
|-----------------|--------------------------------------|
| Frontend        | http://localhost:3000                 |
| Backend API     | http://localhost:8080/actuator/health |
| Git Server      | http://localhost:8081/actuator/health |
| Zitadel         | http://localhost:8082                 |
| SpiceDB (gRPC)  | localhost:50051                       |

### First-Time Startup

On first run, `docker-compose up` will:
1. Start PostgreSQL and wait for it to be healthy
2. Run SpiceDB migrations via the `spicedb-migrate` service
3. Start SpiceDB server after migrations complete
4. Start Backend API (runs Flyway migrations including seed data in V3)
5. Seed SpiceDB relationships (org roles, team nesting, repo access)
6. Initialize git repositories with realistic commit history and branches
7. Start Git Server (after git repos are initialized)
8. Start Frontend

The initialization services (`spicedb-migrate`, `seed-spicedb`, `init-git-repos`) run once and exit. Subsequent `docker-compose up` commands will show them as "exited" — this is expected behavior.

### Demo User Credentials

| User    | Email               | Org Role          | Team(s)               |
|---------|---------------------|-------------------|-----------------------|
| Alice   | alice@acme.com      | Acme Owner        | Platform              |
| Bob     | bob@acme.com        | Acme Admin        | Backend, DevOps       |
| Charlie | charlie@acme.com    | Acme Member       | Frontend              |
| Diana   | diana@acme.com      | Acme Member       | Security              |
| Eve     | eve@techstart.io    | TechStart Owner   | Product               |
| Frank   | frank@techstart.io  | TechStart Admin   | Mobile                |
| Grace   | grace@opensource.org | OpenSource Owner  | Core                  |
| Henry   | henry@opensource.org | OpenSource Member | Community             |

### Personal Access Tokens (for Git Operations)

Each demo user has a pre-seeded PAT for git clone/push/pull. Use the token as the password when prompted, or embed it in the URL:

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

Example git clone:
```bash
git clone http://alice:gitty_pat_a1b2c3d4_demo-alice-acme-token-for-gitty@localhost:8081/acme/backend-api.git
```

### Interactive Tour

On first visit, the frontend will launch an interactive tour highlighting key features. You can restart it anytime from the user menu (click your avatar → "Restart Tour").

## Demo Scenarios

See [DEMO_SCRIPT.md](DEMO_SCRIPT.md) for detailed step-by-step presentation scenarios:

1. **Hierarchical Permissions**: Team nesting and inherited access
2. **Additive Permissions**: Multiple access paths and permission union
3. **Complex PR Approval**: Branch protection and team-based reviews
4. **Code Owners**: File-based authorization with CODEOWNERS
5. **Git Operations**: Git protocol authorization with PATs
6. **Permission Denied**: Authorization failures and debugging
7. **SpiceDB Playground**: Interactive schema editing, permission testing, and relationship exploration

## Presentation Deck

A standalone Slidev presentation package is available in [`presentation/`](presentation/):

- `presentation/slides.md`: 24-slide deck (SpiceDB modeling + OWASP permission mistakes)
- `presentation/demo-runbook.md`: 12-15 minute live demo script
- `presentation/demo-checklist.md`: preflight and reliability checklist
- `presentation/command-cheatsheet.md`: talk operator command reference

Quick start:

```bash
npm --prefix presentation install
npm --prefix presentation run dev
```

## Project Structure

```
spicedb-demo/
├── backend-api/          # Spring Boot REST API service
│   ├── src/
│   │   └── main/resources/
│   │       └── db/migration/           # Flyway migrations (incl. V3 seed data, V4 playground)
│   ├── pom.xml
│   └── Dockerfile
├── backend-git/          # Spring Boot Git protocol server
│   ├── src/
│   ├── pom.xml
│   └── Dockerfile
├── frontend/             # Next.js 14 frontend
│   ├── app/
│   ├── components/
│   ├── package.json
│   └── Dockerfile
├── scripts/              # Initialization and utility scripts
│   ├── seed-spicedb-relationships.sh   # SpiceDB relationship seeding
│   ├── init-git-repositories.sh        # Git repo initialization
│   ├── reset-demo-data.sh              # Reset all demo data
│   ├── verify-seed-data.sh             # Verify seed data integrity
│   └── test-demo-flow.sh               # Automated demo tests
├── docker-compose.yml    # Service orchestration
├── .env.example          # Environment variable template
├── DEMO_SCRIPT.md        # Presentation scenarios
├── CONTRIBUTING.md        # Contribution guidelines
└── README.md
```

## Service Details

| Service            | Port  | Purpose                      | Health Check                              |
|--------------------|-------|------------------------------|-------------------------------------------|
| postgresql         | 5432  | Shared database              | `pg_isready -U gitty`                     |
| spicedb-migrate    | N/A   | DB migrations (one-off)      | Exits on completion                       |
| spicedb            | 50051 | Authorization engine         | gRPC health check                         |
| zitadel            | 8082  | Identity management          | http://localhost:8082/debug/healthz        |
| gitty-api          | 8080  | REST API                     | http://localhost:8080/actuator/health      |
| seed-spicedb       | N/A   | SpiceDB seeding (one-off)    | Exits on completion                       |
| init-git-repos     | N/A   | Git repo init (one-off)      | Exits on completion                       |
| gitty-git          | 8081  | Git protocol server          | http://localhost:8081/actuator/health      |
| gitty-frontend     | 3000  | Web UI                       | http://localhost:3000                      |

## Development Workflow

```bash
# Start all services
docker-compose up -d

# Stop all services
docker-compose down

# Rebuild after dependency changes
docker-compose up --build

# View logs for a specific service
docker-compose logs -f gitty-api

# Access a service shell
docker-compose exec gitty-api sh

# Clean up (remove volumes)
docker-compose down -v

# Reset demo data for a fresh presentation
./scripts/reset-demo-data.sh

# Verify seed data is loaded correctly
./scripts/verify-seed-data.sh

# Run automated demo tests
./scripts/test-demo-flow.sh
```

## Hot Reload

Source code changes are automatically detected in development:

- **Backend services**: Volume-mounted source code allows rebuilds (Spring Boot DevTools)
- **Frontend**: Next.js dev server with fast refresh enabled via volume mounts

Note: Dependency changes (pom.xml, package.json) require a rebuild with `docker-compose up --build`.

## SpiceDB Playground

The SpiceDB Playground (`/playground`) provides an interactive environment for exploring and modifying the authorization schema:

- **Schema Editor**: Monaco-based editor with SpiceDB syntax highlighting for editing the authorization schema in real-time
- **Relationship Explorer**: Browse, create, and delete SpiceDB relationships with filtering and pagination
- **Permission Tester**: Test permission checks interactively with detailed results and history
- **Assertions**: Define expected permission outcomes and validate them in bulk
- **Version History**: Track schema changes with versioning, diff comparison, and rollback support
- **Import/Export**: Export the full workspace (schema, relationships, assertions) as YAML

The schema is managed via the database (seeded in V4 migration) and loaded by both backend services on startup. Changes made in the Playground are applied directly to SpiceDB.

## Troubleshooting

**Port conflicts**: Check if ports are in use with `lsof -i :<port>` and stop conflicting processes.

**Services not starting**: Check logs with `docker-compose logs <service-name>` and verify dependencies are healthy.

**Database connection issues**: Ensure PostgreSQL is healthy with `docker-compose exec postgresql pg_isready -U gitty`.

**SpiceDB connection issues**: Verify SpiceDB is running with `docker-compose logs spicedb`.

**SpiceDB migration issues**: If migrations fail, check logs with `docker-compose logs spicedb-migrate`. To retry, run `docker-compose up spicedb-migrate` or restart the full stack with `docker-compose down && docker-compose up`.

**Seed data not loading**: Check that V3 migration ran with `docker-compose logs gitty-api | grep -i flyway`. If it didn't, ensure no previous partial migration exists.

**SpiceDB relationship errors**: Check `docker-compose logs seed-spicedb`. The script is idempotent and can be re-run safely.

**Git repository initialization failures**: Check `docker-compose logs init-git-repos`. The script skips initialization if repos already exist.

**Resetting everything**: Run `./scripts/reset-demo-data.sh` to destroy all data and reinitialize from scratch.
