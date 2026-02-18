#!/bin/sh
set -eu

apk add --no-cache curl jq > /dev/null 2>&1

ZITADEL_URL="${ZITADEL_URL:-http://zitadel:8080}"
PAT_FILE="/machinekey/pat.txt"
OUTPUT_FILE="/machinekey/zitadel-app.env"

# Wait for PAT file
echo "Waiting for Zitadel PAT file..."
retries=0
while [ ! -f "$PAT_FILE" ] || [ ! -s "$PAT_FILE" ]; do
  retries=$((retries + 1))
  if [ "$retries" -gt 30 ]; then
    echo "ERROR: Timed out waiting for PAT file at $PAT_FILE"
    exit 1
  fi
  sleep 2
done

PAT=$(cat "$PAT_FILE")

# Zitadel resolves instances by Host header (ExternalDomain=localhost)
# We must set Host to match, even though we connect via Docker service name
ZITADEL_HOST="${ZITADEL_HOST:-localhost:8082}"

# Validate cached credentials against the current Zitadel instance.
# This prevents stale /machinekey/zitadel-app.env from breaking auth
# after `docker compose down -v` recreates the database.
if [ -f "$OUTPUT_FILE" ] && [ -s "$OUTPUT_FILE" ]; then
  EXISTING_CLIENT_ID=$(awk -F= '/^ZITADEL_CLIENT_ID=/{print $2}' "$OUTPUT_FILE" | tail -n 1)
  if [ -n "$EXISTING_CLIENT_ID" ]; then
    echo "Validating existing Zitadel app credentials..."
    PROJECT_SEARCH_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects/_search" \
      -H "Host: $ZITADEL_HOST" \
      -H "Authorization: Bearer $PAT" \
      -H "Content-Type: application/json" \
      -d '{"queries": [{"nameQuery": {"name": "Gitty", "method": "TEXT_QUERY_METHOD_EQUALS"}}]}')
    EXISTING_PROJECT_ID=$(echo "$PROJECT_SEARCH_RESPONSE" | jq -r '.result[0].id // empty')

    if [ -n "$EXISTING_PROJECT_ID" ]; then
      APPS_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects/$EXISTING_PROJECT_ID/apps/_search" \
        -H "Host: $ZITADEL_HOST" \
        -H "Authorization: Bearer $PAT" \
        -H "Content-Type: application/json" \
        -d '{}')
      MATCHING_APP_ID=$(echo "$APPS_RESPONSE" | jq -r --arg client_id "$EXISTING_CLIENT_ID" '.result[]? | select(.oidcConfig.clientId == $client_id) | .id // empty' | head -n 1)

      if [ -n "$MATCHING_APP_ID" ]; then
        echo "Zitadel app already configured and valid. Skipping."
        cat "$OUTPUT_FILE"
        exit 0
      fi
    fi

    echo "Cached Zitadel app credentials are stale. Recreating app credentials..."
  else
    echo "Cached Zitadel app credentials are incomplete. Recreating app credentials..."
  fi
fi

echo "Got PAT, creating Gitty project and OIDC app..."

# Create project (or find existing one)
echo "Creating project..."
PROJECT_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects" \
  -H "Host: $ZITADEL_HOST" \
  -H "Authorization: Bearer $PAT" \
  -H "Content-Type: application/json" \
  -d '{"name": "Gitty"}')

PROJECT_ID=$(echo "$PROJECT_RESPONSE" | jq -r '.id // empty')

if [ -z "$PROJECT_ID" ]; then
  # Project may already exist, search for it
  echo "Project creation returned: $PROJECT_RESPONSE"
  echo "Searching for existing Gitty project..."
  SEARCH_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects/_search" \
    -H "Host: $ZITADEL_HOST" \
    -H "Authorization: Bearer $PAT" \
    -H "Content-Type: application/json" \
    -d '{"queries": [{"nameQuery": {"name": "Gitty", "method": "TEXT_QUERY_METHOD_EQUALS"}}]}')
  PROJECT_ID=$(echo "$SEARCH_RESPONSE" | jq -r '.result[0].id // empty')

  if [ -z "$PROJECT_ID" ]; then
    echo "ERROR: Could not create or find Gitty project."
    exit 1
  fi
  echo "Found existing project: $PROJECT_ID"
else
  echo "Created project: $PROJECT_ID"
fi

# Create OIDC application
echo "Creating OIDC app..."
APP_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects/$PROJECT_ID/apps/oidc" \
  -H "Host: $ZITADEL_HOST" \
  -H "Authorization: Bearer $PAT" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Gitty Web App",
    "redirectUris": ["http://localhost:8080/login/oauth2/code/zitadel", "http://localhost:3000/api/auth/callback/zitadel"],
    "responseTypes": ["OIDC_RESPONSE_TYPE_CODE"],
    "grantTypes": ["OIDC_GRANT_TYPE_AUTHORIZATION_CODE", "OIDC_GRANT_TYPE_REFRESH_TOKEN"],
    "appType": "OIDC_APP_TYPE_WEB",
    "authMethodType": "OIDC_AUTH_METHOD_TYPE_BASIC",
    "postLogoutRedirectUris": ["http://localhost:3000"],
    "accessTokenType": "OIDC_TOKEN_TYPE_JWT",
    "accessTokenRoleAssertion": true,
    "devMode": true
  }')

CLIENT_ID=$(echo "$APP_RESPONSE" | jq -r '.clientId // empty')
CLIENT_SECRET=$(echo "$APP_RESPONSE" | jq -r '.clientSecret // empty')

if [ -z "$CLIENT_ID" ] || [ -z "$CLIENT_SECRET" ]; then
  echo "App creation returned: $APP_RESPONSE"

  # App may already exist, find it and regenerate the secret
  echo "Searching for existing Gitty Web App..."
  APPS_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects/$PROJECT_ID/apps/_search" \
    -H "Host: $ZITADEL_HOST" \
    -H "Authorization: Bearer $PAT" \
    -H "Content-Type: application/json" \
    -d '{}')
  APP_ID=$(echo "$APPS_RESPONSE" | jq -r '.result[] | select(.name == "Gitty Web App") | .id // empty')
  CLIENT_ID=$(echo "$APPS_RESPONSE" | jq -r '.result[] | select(.name == "Gitty Web App") | .oidcConfig.clientId // empty')

  if [ -z "$APP_ID" ] || [ -z "$CLIENT_ID" ]; then
    echo "ERROR: Could not create or find Gitty Web App."
    exit 1
  fi

  echo "Found existing app: $APP_ID (clientId: $CLIENT_ID)"

  # Ensure JWT access tokens are configured
  echo "Updating app to use JWT access tokens..."
  curl -s -X PUT "$ZITADEL_URL/management/v1/projects/$PROJECT_ID/apps/$APP_ID/oidc_config" \
    -H "Host: $ZITADEL_HOST" \
    -H "Authorization: Bearer $PAT" \
    -H "Content-Type: application/json" \
    -d '{
      "redirectUris": ["http://localhost:8080/login/oauth2/code/zitadel", "http://localhost:3000/api/auth/callback/zitadel"],
      "responseTypes": ["OIDC_RESPONSE_TYPE_CODE"],
      "grantTypes": ["OIDC_GRANT_TYPE_AUTHORIZATION_CODE", "OIDC_GRANT_TYPE_REFRESH_TOKEN"],
      "appType": "OIDC_APP_TYPE_WEB",
      "authMethodType": "OIDC_AUTH_METHOD_TYPE_BASIC",
      "postLogoutRedirectUris": ["http://localhost:3000"],
      "accessTokenType": "OIDC_TOKEN_TYPE_JWT",
      "accessTokenRoleAssertion": true,
      "devMode": true
    }' > /dev/null

  # Regenerate client secret
  echo "Regenerating client secret..."
  SECRET_RESPONSE=$(curl -s -X POST "$ZITADEL_URL/management/v1/projects/$PROJECT_ID/apps/$APP_ID/oidc_config/_generate_client_secret" \
    -H "Host: $ZITADEL_HOST" \
    -H "Authorization: Bearer $PAT" \
    -H "Content-Type: application/json" \
    -d '{}')
  CLIENT_SECRET=$(echo "$SECRET_RESPONSE" | jq -r '.clientSecret // empty')

  if [ -z "$CLIENT_SECRET" ]; then
    echo "ERROR: Failed to regenerate client secret: $SECRET_RESPONSE"
    exit 1
  fi
fi

echo "OIDC app ready - Client ID: $CLIENT_ID"

# Write env file for other services to source
cat > "$OUTPUT_FILE" <<EOF
ZITADEL_CLIENT_ID=$CLIENT_ID
ZITADEL_CLIENT_SECRET=$CLIENT_SECRET
EOF

echo "Credentials written to $OUTPUT_FILE"
