# Contributing to Gitty

Thank you for your interest in contributing to the Gitty demo project!

## Adding New Demo Scenarios

1. Add seed data to `backend-api/src/main/resources/db/migration/V3__seed_demo_data.sql`
2. Add SpiceDB relationships to `scripts/seed-spicedb-relationships.sh`
3. If git repos are needed, update `scripts/init-git-repositories.sh`
4. Document the scenario in `DEMO_SCRIPT.md`
5. Reset demo data with `scripts/reset-demo-data.sh` and verify with `scripts/verify-seed-data.sh`

## Extending Seed Data

### Adding Users
Add to V3 migration SQL:
```sql
INSERT INTO users (id, zitadel_id, username, email, display_name) VALUES
  ('a1000000-0000-0000-0000-00000000000X', 'zitadel-newuser-X', 'newuser', 'new@acme.com', 'New User');
```

Then add SpiceDB relationships in `scripts/seed-spicedb-relationships.sh`:
```bash
write_rel "organization" "<org-id>" "member" "user" "<user-id>"
write_rel "team" "<team-id>" "member" "user" "<user-id>"
```

### Adding Repositories
1. Add to V3 SQL migration
2. Add SpiceDB org and access relationships
3. Add git repo initialization in `scripts/init-git-repositories.sh`

## Code Style

- **Java (backend)**: Follow existing Spring Boot patterns, use Lombok annotations
- **TypeScript (frontend)**: Follow Next.js App Router conventions, use Tailwind CSS
- **SQL**: Use uppercase keywords, lowercase table/column names
- **Shell scripts**: Use `set -euo pipefail`, add `[tag]` prefixes to log messages

## Testing

Run the automated test suite:
```bash
./scripts/test-demo-flow.sh
```

Verify seed data:
```bash
./scripts/verify-seed-data.sh
```

## Development Workflow

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f gitty-api

# Reset demo data
./scripts/reset-demo-data.sh

# Rebuild after changes
docker-compose up --build
```
