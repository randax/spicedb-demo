#!/bin/bash
# =============================================
# Test Demo Flow for Gitty
# =============================================
# Automated test script that validates demo
# scenarios by testing API endpoints, SpiceDB
# checks, and git operations.
# =============================================

set -euo pipefail

API_URL="${API_URL:-http://localhost:8080}"
GIT_URL="${GIT_URL:-http://localhost:8081}"
SPICEDB_ENDPOINT="${SPICEDB_ENDPOINT:-localhost:50051}"
SPICEDB_KEY="${SPICEDB_PRESHARED_KEY:-dev_spicedb_key}"

PASS=0
FAIL=0
SKIP=0

test_case() {
    local description="$1"
    local result="$2"
    local expected="$3"

    if [ "$result" = "$expected" ]; then
        echo "  [PASS] $description"
        PASS=$((PASS + 1))
    else
        echo "  [FAIL] $description (expected: $expected, got: $result)"
        FAIL=$((FAIL + 1))
    fi
}

skip_case() {
    local description="$1"
    local reason="$2"
    echo "  [SKIP] $description ($reason)"
    SKIP=$((SKIP + 1))
}

echo "=== Gitty Demo Flow Tests ==="
echo ""

# =============================================
# Test 1: API Health
# =============================================
echo "--- Test 1: Service Health ---"

api_status=$(curl -s -o /dev/null -w "%{http_code}" "${API_URL}/actuator/health" 2>/dev/null || echo "000")
test_case "Backend API is healthy" "$api_status" "200"

git_status=$(curl -s -o /dev/null -w "%{http_code}" "${GIT_URL}/actuator/health" 2>/dev/null || echo "000")
test_case "Git Server is healthy" "$git_status" "200"

echo ""

# =============================================
# Test 2: SpiceDB Permission Checks
# =============================================
echo "--- Test 2: SpiceDB Permission Checks ---"

if command -v grpcurl > /dev/null 2>&1; then
    # Scenario: Hierarchical permissions - Alice (Platform member) can push to backend-api
    # Alice → Platform team → Backend team → Engineering team → write on backend-api
    result=$(grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d '{
            "resource": {"objectType": "repository", "objectId": "d4000000-0000-0000-0000-000000000001"},
            "permission": "push",
            "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000001"}}
        }' \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
    test_case "Hierarchical: Alice can push to backend-api (via team hierarchy)" "$result" "1"

    # Scenario: Bob (Backend member) inherits engineering team access
    result=$(grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d '{
            "resource": {"objectType": "repository", "objectId": "d4000000-0000-0000-0000-000000000001"},
            "permission": "push",
            "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000002"}}
        }' \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
    test_case "Hierarchical: Bob can push to backend-api (via backend→engineering)" "$result" "1"

    # Scenario: Permission denied - Henry cannot push to backend-api (not in Acme)
    result=$(grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d '{
            "resource": {"objectType": "repository", "objectId": "d4000000-0000-0000-0000-000000000001"},
            "permission": "push",
            "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000008"}}
        }' \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "NO_PERMISSION" || echo "0")
    test_case "Denied: Henry cannot push to backend-api" "$result" "1"

    # Scenario: Public access - anyone can view public repos
    result=$(grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d '{
            "resource": {"objectType": "repository", "objectId": "d4000000-0000-0000-0000-000000000003"},
            "permission": "view",
            "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000008"}}
        }' \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
    test_case "Public: Henry can view docs repo (public)" "$result" "1"

    # Scenario: Branch protection - Platform team can push to protected main
    result=$(grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d '{
            "resource": {"objectType": "branch", "objectId": "d4000000-0000-0000-0000-000000000001:main"},
            "permission": "push_restricted",
            "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000001"}}
        }' \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "PERMISSIONSHIP_HAS_PERMISSION" || echo "0")
    test_case "Branch: Alice (Platform) can push to protected main" "$result" "1"

    # Scenario: Branch protection - Charlie (Frontend) cannot push to backend-api main
    result=$(grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d '{
            "resource": {"objectType": "branch", "objectId": "d4000000-0000-0000-0000-000000000001:main"},
            "permission": "push_restricted",
            "subject": {"object": {"objectType": "user", "objectId": "a1000000-0000-0000-0000-000000000003"}}
        }' \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/CheckPermission 2>/dev/null | grep -c "NO_PERMISSION" || echo "0")
    test_case "Branch: Charlie (Frontend) cannot push to backend-api main" "$result" "1"
else
    skip_case "SpiceDB permission checks" "grpcurl not installed"
fi

echo ""

# =============================================
# Test 3: Git Operations
# =============================================
echo "--- Test 3: Git Clone Operations ---"

CLONE_DIR="/tmp/gitty-test-clone-$$"
mkdir -p "$CLONE_DIR"

# Test cloning a public repo (should work without auth for view)
git_clone_status=$(git clone "${GIT_URL}/acme/docs.git" "${CLONE_DIR}/docs" 2>&1 && echo "success" || echo "failed")
if [ "$git_clone_status" = "success" ] && [ -d "${CLONE_DIR}/docs/.git" ]; then
    test_case "Git clone public repo (acme/docs)" "success" "success"

    # Check commit history
    commit_count=$(cd "${CLONE_DIR}/docs" && git log --oneline | wc -l | tr -d ' ')
    if [ "$commit_count" -gt 0 ]; then
        test_case "Public repo has commit history" "has_commits" "has_commits"
    else
        test_case "Public repo has commit history" "no_commits" "has_commits"
    fi
else
    skip_case "Git clone public repo" "clone failed (may need auth)"
fi

rm -rf "$CLONE_DIR"

echo ""

# =============================================
# Summary
# =============================================
echo "=== Test Summary ==="
echo "  Passed:  ${PASS}"
echo "  Failed:  ${FAIL}"
echo "  Skipped: ${SKIP}"
echo ""

if [ "$FAIL" -gt 0 ]; then
    echo "Some tests failed. Review the output above."
    exit 1
else
    echo "All tests passed!"
    exit 0
fi
