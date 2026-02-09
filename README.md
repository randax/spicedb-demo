# Gitty - GitHub Clone with SpiceDB Authorization

A GitHub clone demonstrating SpiceDB authorization patterns. This project showcases fine-grained authorization using [SpiceDB](https://authzed.com/spicedb) with a two-service backend architecture and a Next.js frontend.

## Architecture

- **Backend API** (`backend-api`): Spring Boot REST API for the web application
- **Backend Git** (`backend-git`): Spring Boot Git protocol server
- **Frontend** (`frontend`): Next.js 14 with App Router and Tailwind CSS
- **PostgreSQL**: Shared database for all services
- **SpiceDB**: Fine-grained authorization engine
- **Zitadel**: Identity and access management

## Prerequisites

- Docker 24.0+ and Docker Compose 2.20+
- At least 4GB RAM available for Docker
- Ports available: 3000, 5432, 8080, 8081, 8082, 50051

## Quick Start

```bash
# Clone the repository
git clone <repo-url> && cd spicedb-demo

# Start all services
docker-compose up

# Or start in detached mode
docker-compose up -d
```

Wait for all services to be healthy, then access:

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
2. Run SpiceDB migrations via the `spicedb-migrate` service (one-off)
3. Start SpiceDB server after migrations complete
4. Start backend services and frontend

The migration service runs once and exits. Subsequent `docker-compose up` commands will show it as "exited" - this is expected behavior.

## Project Structure

```
spicedb-demo/
├── backend-api/          # Spring Boot REST API service
│   ├── src/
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
├── docker-compose.yml    # Service orchestration
└── README.md
```

## Development Workflow

```bash
# Start all services
docker-compose up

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
```

## Service Details

| Service      | Port  | Purpose                    | Health Check                              |
|--------------|-------|----------------------------|-------------------------------------------|
| postgresql   | 5432  | Shared database            | `pg_isready -U gitty`                     |
| spicedb-migrate | N/A | Database migrations (one-off) | Exits on completion                    |
| spicedb      | 50051 | Authorization engine       | N/A (migration ensures readiness)         |
| zitadel      | 8082  | Identity management        | http://localhost:8082/debug/healthz        |
| gitty-api    | 8080  | REST API                   | http://localhost:8080/actuator/health      |
| gitty-git    | 8081  | Git protocol server        | http://localhost:8081/actuator/health      |
| gitty-frontend | 3000 | Web UI                    | http://localhost:3000                      |

## Hot Reload

Source code changes are automatically detected in development:

- **Backend services**: Volume-mounted source code allows rebuilds (Spring Boot DevTools)
- **Frontend**: Next.js dev server with fast refresh enabled via volume mounts

Note: Dependency changes (pom.xml, package.json) require a rebuild with `docker-compose up --build`.

## Troubleshooting

**Port conflicts**: Check if ports are in use with `lsof -i :<port>` and stop conflicting processes.

**Services not starting**: Check logs with `docker-compose logs <service-name>` and verify dependencies are healthy.

**Database connection issues**: Ensure PostgreSQL is healthy with `docker-compose exec postgresql pg_isready -U gitty`.

**SpiceDB connection issues**: Verify SpiceDB is running with `docker-compose logs spicedb`.

**SpiceDB migration issues**: If migrations fail, check logs with `docker-compose logs spicedb-migrate`. To retry, run `docker-compose up spicedb-migrate` or restart the full stack with `docker-compose down && docker-compose up`.
