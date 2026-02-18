#!/bin/sh
# =============================================
# Create Demo Users in Zitadel & Link to Gitty DB
# =============================================
# Creates 8 demo users in Zitadel via the Management API,
# then updates the Gitty DB users.zitadel_id to link
# seed data users to real Zitadel identities.
#
# This allows demo users to log in and see their
# organizations, teams, and repositories (which are
# authorized via SpiceDB using the Gitty DB UUIDs).
# =============================================

set -eu

echo "[init-demo-users] Installing dependencies..."
apk add --no-cache curl jq postgresql-client > /dev/null 2>&1

ZITADEL_URL="${ZITADEL_URL:-http://zitadel:8080}"
ZITADEL_HOST="${ZITADEL_HOST:-localhost:8082}"
PAT_FILE="/machinekey/pat.txt"
FLAG_FILE="/machinekey/.demo_users_created"

export PGHOST="${PGHOST:-postgresql}"
export PGPORT="${PGPORT:-5432}"
export PGDATABASE="${PGDATABASE:-gitty}"
export PGUSER="${PGUSER:-gitty}"
export PGPASSWORD="${PGPASSWORD:-gitty_dev_password}"

# Wait for PAT file
echo "[init-demo-users] Waiting for Zitadel PAT file..."
retries=0
while [ ! -f "$PAT_FILE" ] || [ ! -s "$PAT_FILE" ]; do
  retries=$((retries + 1))
  if [ "$retries" -gt 30 ]; then
    echo "[init-demo-users] ERROR: Timed out waiting for PAT file at $PAT_FILE"
    exit 1
  fi
  sleep 2
done
PAT=$(cat "$PAT_FILE")

# Wait for database to be reachable
echo "[init-demo-users] Waiting for database..."
retries=0
until psql -c "SELECT 1" > /dev/null 2>&1; do
  retries=$((retries + 1))
  if [ "$retries" -gt 30 ]; then
    echo "[init-demo-users] ERROR: Timed out waiting for database"
    exit 1
  fi
  sleep 2
done

# Detect whether provisioning is actually needed.
TOTAL_COUNT=$(psql -t -c "SELECT COUNT(*) FROM users;" 2>/dev/null | tr -d ' ')
SEED_COUNT=$(psql -t -c "SELECT COUNT(*) FROM users WHERE zitadel_id LIKE 'zitadel-%';" 2>/dev/null | tr -d ' ')

if [ -z "$TOTAL_COUNT" ] || [ "$TOTAL_COUNT" = "0" ]; then
  echo "[init-demo-users] ERROR: No users found in database. Is gitty-api healthy?"
  exit 1
fi

if [ -z "$SEED_COUNT" ] || [ "$SEED_COUNT" = "0" ]; then
  echo "[init-demo-users] Demo users already linked to Zitadel IDs. Skipping."
  touch "$FLAG_FILE"
  exit 0
fi

if [ -f "$FLAG_FILE" ]; then
  echo "[init-demo-users] Stale provisioning flag detected. Re-provisioning users after database reset."
fi

echo "[init-demo-users] Found $SEED_COUNT seed users to provision."

PASSWORD="Password1!"
SUCCESS_COUNT=0

create_and_link_user() {
  local username="$1"
  local first_name="$2"
  local last_name="$3"
  local email="$4"
  local gitty_uuid="$5"

  echo "[init-demo-users] Creating: $username ($email)"

  RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/users/human" \
    -H "Host: $ZITADEL_HOST" \
    -H "Authorization: Bearer $PAT" \
    -H "Content-Type: application/json" \
    -d "{
      \"userName\": \"$username\",
      \"profile\": {
        \"firstName\": \"$first_name\",
        \"lastName\": \"$last_name\",
        \"displayName\": \"$first_name $last_name\"
      },
      \"email\": {
        \"email\": \"$email\",
        \"isEmailVerified\": true
      },
      \"initialPassword\": \"$PASSWORD\"
    }")

  USER_ID=$(echo "$RESPONSE" | jq -r '.userId // empty')

  if [ -z "$USER_ID" ]; then
    echo "[init-demo-users] WARN: Failed to create $username"
    echo "[init-demo-users] Response: $RESPONSE"
    return 1
  fi

  echo "[init-demo-users]   Zitadel ID: $USER_ID"

  # Update the Gitty DB seed user to point to real Zitadel identity
  psql -q -c "UPDATE users SET zitadel_id = '$USER_ID' WHERE id = '$gitty_uuid'::uuid;"

  echo "[init-demo-users]   Linked in database"
  SUCCESS_COUNT=$((SUCCESS_COUNT + 1))
}

echo ""
echo "[init-demo-users] Creating demo users in Zitadel..."
echo ""

create_and_link_user "alice"   "Alice"   "Johnson"  "alice@gitty.dev"   "a1000000-0000-0000-0000-000000000001"
create_and_link_user "bob"     "Bob"     "Williams" "bob@gitty.dev"     "a1000000-0000-0000-0000-000000000002"
create_and_link_user "charlie" "Charlie" "Brown"    "charlie@gitty.dev" "a1000000-0000-0000-0000-000000000003"
create_and_link_user "diana"   "Diana"   "Lee"      "diana@gitty.dev"   "a1000000-0000-0000-0000-000000000004"
create_and_link_user "eve"     "Eve"     "Martinez" "eve@gitty.dev"     "a1000000-0000-0000-0000-000000000005"
create_and_link_user "frank"   "Frank"   "Davis"    "frank@gitty.dev"   "a1000000-0000-0000-0000-000000000006"
create_and_link_user "grace"   "Grace"   "Wilson"   "grace@gitty.dev"   "a1000000-0000-0000-0000-000000000007"
create_and_link_user "henry"   "Henry"   "Taylor"   "henry@gitty.dev"   "a1000000-0000-0000-0000-000000000008"

echo ""
if [ "$SUCCESS_COUNT" -eq 8 ]; then
  echo "[init-demo-users] All $SUCCESS_COUNT demo users provisioned successfully!"
else
  echo "[init-demo-users] WARNING: Only $SUCCESS_COUNT/8 users provisioned."
fi

touch "$FLAG_FILE"
echo ""
echo "[init-demo-users] Login credentials: <username> / $PASSWORD"
echo "[init-demo-users] Users: alice, bob, charlie, diana, eve, frank, grace, henry"
echo ""
echo "[init-demo-users] Organization membership:"
echo "  Acme Corp:              alice (owner), bob (admin), charlie, diana"
echo "  TechStart:              eve (owner), frank (admin)"
echo "  OpenSource Foundation:  grace (owner), henry"
