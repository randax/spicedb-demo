#!/bin/bash
# =============================================
# Reset Demo Data for Gitty
# =============================================
# Drops and recreates all demo data.
# Useful for repeated presentations.
# =============================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"

echo "=== Gitty Demo Data Reset ==="
echo ""
echo "WARNING: This will destroy all existing data!"
echo "Press Ctrl+C within 5 seconds to cancel..."
sleep 5

echo ""
echo "[reset] Stopping services..."
cd "$PROJECT_DIR"
docker-compose down

echo "[reset] Removing volumes..."
docker volume rm spicedb-demo_postgres_data spicedb-demo_git_repos 2>/dev/null || true

echo "[reset] Removing seed flags..."
docker-compose run --rm --entrypoint sh init-git-repos -c "rm -f /var/gitty/repos/.git_repos_initialized" 2>/dev/null || true

echo "[reset] Starting fresh..."
docker-compose up -d postgresql
echo "[reset] Waiting for PostgreSQL to be healthy..."
sleep 10

echo "[reset] Starting all services (this will re-run migrations and seeding)..."
docker-compose up -d

echo ""
echo "[reset] Demo data reset complete!"
echo "[reset] Services are starting up. Use 'docker-compose logs -f' to monitor."
echo ""
echo "Access points:"
echo "  Frontend:    http://localhost:3000"
echo "  Backend API: http://localhost:8080"
echo "  Git Server:  http://localhost:8081"
echo "  Zitadel:     http://localhost:8082"
