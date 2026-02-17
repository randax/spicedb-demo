#!/bin/bash
# =============================================
# Verify Seed Data for Gitty Demo
# =============================================
# Checks that all seed data is properly loaded.
# Useful for troubleshooting.
# =============================================

set -euo pipefail

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-gitty}"
DB_USER="${DB_USER:-gitty}"
DB_PASSWORD="${DB_PASSWORD:-gitty_dev_password}"
SPICEDB_ENDPOINT="${SPICEDB_ENDPOINT:-localhost:50051}"
SPICEDB_KEY="${SPICEDB_PRESHARED_KEY:-dev_spicedb_key}"
GIT_REPO_PATH="${GIT_REPO_PATH:-/var/gitty/repos}"

PASS=0
FAIL=0

check() {
    local description="$1"
    local result="$2"
    local expected="$3"

    if [ "$result" = "$expected" ]; then
        echo "  [PASS] $description (got: $result)"
        PASS=$((PASS + 1))
    else
        echo "  [FAIL] $description (expected: $expected, got: $result)"
        FAIL=$((FAIL + 1))
    fi
}

echo "=== Gitty Demo Data Verification ==="
echo ""

# =============================================
# PostgreSQL Checks
# =============================================
echo "--- PostgreSQL Data ---"

PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "" > /dev/null 2>&1
if [ $? -ne 0 ]; then
    echo "  [FAIL] Cannot connect to PostgreSQL"
    FAIL=$((FAIL + 1))
else
    echo "  [PASS] PostgreSQL connection OK"
    PASS=$((PASS + 1))

    user_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM users WHERE username IN ('alice','bob','charlie','diana','eve','frank','grace','henry');")
    check "Users seeded" "$user_count" "8"

    org_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM organizations WHERE name IN ('acme','techstart','opensource');")
    check "Organizations seeded" "$org_count" "3"

    team_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM teams;")
    check "Teams seeded (11 expected)" "$team_count" "11"

    repo_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM repositories;")
    check "Repositories seeded (6 expected)" "$repo_count" "6"

    pat_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM personal_access_tokens;")
    check "PATs seeded (8 expected)" "$pat_count" "8"

    pr_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM pull_requests;")
    check "Pull requests seeded (10 expected)" "$pr_count" "10"

    review_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM pr_reviews;")
    check "PR reviews seeded (11 expected)" "$review_count" "11"

    bpr_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM branch_protection_rules;")
    check "Branch protection rules seeded (5 expected)" "$bpr_count" "5"

    rrt_count=$(PGPASSWORD="$DB_PASSWORD" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -t -A -c "SELECT COUNT(*) FROM required_reviewer_teams;")
    check "Required reviewer teams seeded (3 expected)" "$rrt_count" "3"
fi

echo ""

# =============================================
# SpiceDB Checks
# =============================================
echo "--- SpiceDB Relationships ---"

if command -v grpcurl > /dev/null 2>&1; then
    # Check if SpiceDB is reachable
    grpcurl -plaintext -d '{}' "${SPICEDB_ENDPOINT}" grpc.health.v1.Health/Check > /dev/null 2>&1
    if [ $? -ne 0 ]; then
        echo "  [FAIL] Cannot connect to SpiceDB at ${SPICEDB_ENDPOINT}"
        FAIL=$((FAIL + 1))
    else
        echo "  [PASS] SpiceDB connection OK"
        PASS=$((PASS + 1))

        # Check a sample relationship: Alice is owner of Acme
        result=$(grpcurl -plaintext \
            -H "authorization: Bearer ${SPICEDB_KEY}" \
            -d '{
                "resource": {"objectType": "organization", "objectId": "b2000000-0000-0000-0000-000000000001"},
                "permission": "view",
                "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000001"}}
            }' \
            "${SPICEDB_ENDPOINT}" \
            authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
        check "Alice can view Acme org" "$result" "1"

        # Check repository access: Alice has admin on backend-api
        result=$(grpcurl -plaintext \
            -H "authorization: Bearer ${SPICEDB_KEY}" \
            -d '{
                "resource": {"objectType": "repository", "objectId": "d4000000-0000-0000-0000-000000000001"},
                "permission": "push",
                "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000001"}}
            }' \
            "${SPICEDB_ENDPOINT}" \
            authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
        check "Alice can push to backend-api" "$result" "1"

        # Check public access: anyone can view docs
        result=$(grpcurl -plaintext \
            -H "authorization: Bearer ${SPICEDB_KEY}" \
            -d '{
                "resource": {"objectType": "repository", "objectId": "d4000000-0000-0000-0000-000000000003"},
                "permission": "view",
                "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000008"}}
            }' \
            "${SPICEDB_ENDPOINT}" \
            authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
        check "Henry can view docs (public)" "$result" "1"
    fi
else
    echo "  [SKIP] grpcurl not installed, skipping SpiceDB checks"
fi

echo ""

# =============================================
# Git Repository Checks
# =============================================
echo "--- Git Repositories ---"

repos=("acme/backend-api" "acme/frontend-app" "acme/docs" "techstart/mobile-app" "techstart/api-gateway" "opensource/community-tools")

for repo in "${repos[@]}"; do
    bare_path="${GIT_REPO_PATH}/${repo}.git"
    if [ -d "$bare_path" ]; then
        branch_count=$(git --git-dir="$bare_path" branch | wc -l | tr -d ' ')
        echo "  [PASS] ${repo} exists (${branch_count} branch(es))"
        PASS=$((PASS + 1))
    else
        echo "  [FAIL] ${repo} not found at ${bare_path}"
        FAIL=$((FAIL + 1))
    fi
done

echo ""

# =============================================
# Summary
# =============================================
echo "=== Summary ==="
echo "  Passed: ${PASS}"
echo "  Failed: ${FAIL}"
echo ""

if [ "$FAIL" -gt 0 ]; then
    echo "Some checks failed. Review the output above for details."
    exit 1
else
    echo "All checks passed! Demo data is properly seeded."
    exit 0
fi
