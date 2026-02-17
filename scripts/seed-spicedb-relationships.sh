#!/bin/sh
# =============================================
# Seed SpiceDB Relationships for Gitty Demo
# =============================================
# This script creates all authorization relationships
# in SpiceDB for the demo environment.
# Uses TOUCH operation for idempotency.
# =============================================

set -eu

# Allow disabling seeding via env var for step-by-step demo mode
if [ "${SEED_SPICEDB:-true}" = "false" ]; then
    echo "[seed-spicedb] Seeding disabled (SEED_SPICEDB=false). Skipping."
    exit 0
fi

SPICEDB_ENDPOINT="${SPICEDB_ENDPOINT:-spicedb:50051}"
SPICEDB_KEY="${SPICEDB_PRESHARED_KEY:-dev_spicedb_key}"
SEED_FLAG="/tmp/.spicedb_seeded"

# Skip if already seeded (idempotency for container restarts)
if [ -f "$SEED_FLAG" ]; then
    echo "[seed-spicedb] Already seeded. Skipping."
    exit 0
fi

echo "[seed-spicedb] Waiting for SpiceDB to be ready..."
until grpcurl -plaintext -d '{}' "${SPICEDB_ENDPOINT}" grpc.health.v1.Health/Check > /dev/null 2>&1; do
    echo "[seed-spicedb] SpiceDB not ready, retrying in 3s..."
    sleep 3
done
echo "[seed-spicedb] SpiceDB is ready."

# Helper function to write a relationship
write_rel() {
    local resource_type="$1"
    local resource_id="$2"
    local relation="$3"
    local subject_type="$4"
    local subject_id="$5"
    local subject_relation="${6:-}"

    local subject_ref
    if [ -n "$subject_relation" ]; then
        subject_ref="\"subject\": {\"object\": {\"objectType\": \"${subject_type}\", \"objectId\": \"${subject_id}\"}, \"optionalRelation\": \"${subject_relation}\"}"
    else
        subject_ref="\"subject\": {\"object\": {\"objectType\": \"${subject_type}\", \"objectId\": \"${subject_id}\"}}"
    fi

    grpcurl -plaintext \
        -H "authorization: Bearer ${SPICEDB_KEY}" \
        -d "{
            \"updates\": [{
                \"operation\": \"OPERATION_TOUCH\",
                \"relationship\": {
                    \"resource\": {\"objectType\": \"${resource_type}\", \"objectId\": \"${resource_id}\"},
                    \"relation\": \"${relation}\",
                    ${subject_ref}
                }
            }]
        }" \
        "${SPICEDB_ENDPOINT}" \
        authzed.api.v1.PermissionsService/WriteRelationships > /dev/null
}

echo "[seed-spicedb] Seeding organization relationships..."

# =============================================
# Organization Roles
# =============================================
# Acme Corp
write_rel "organization" "b2000000-0000-0000-0000-000000000001" "owner"  "user" "a1000000-0000-0000-0000-000000000001"  # Alice = owner
write_rel "organization" "b2000000-0000-0000-0000-000000000001" "admin"  "user" "a1000000-0000-0000-0000-000000000002"  # Bob = admin
write_rel "organization" "b2000000-0000-0000-0000-000000000001" "member" "user" "a1000000-0000-0000-0000-000000000003"  # Charlie = member
write_rel "organization" "b2000000-0000-0000-0000-000000000001" "member" "user" "a1000000-0000-0000-0000-000000000004"  # Diana = member

# TechStart
write_rel "organization" "b2000000-0000-0000-0000-000000000002" "owner"  "user" "a1000000-0000-0000-0000-000000000005"  # Eve = owner
write_rel "organization" "b2000000-0000-0000-0000-000000000002" "admin"  "user" "a1000000-0000-0000-0000-000000000006"  # Frank = admin

# OpenSource Foundation
write_rel "organization" "b2000000-0000-0000-0000-000000000003" "owner"  "user" "a1000000-0000-0000-0000-000000000007"  # Grace = owner
write_rel "organization" "b2000000-0000-0000-0000-000000000003" "member" "user" "a1000000-0000-0000-0000-000000000008"  # Henry = member

echo "[seed-spicedb] Seeding team relationships..."

# =============================================
# Team → Organization relationships
# =============================================
# Acme teams
write_rel "team" "c3000000-0000-0000-0000-000000000001" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # engineering → Acme
write_rel "team" "c3000000-0000-0000-0000-000000000002" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # backend → Acme
write_rel "team" "c3000000-0000-0000-0000-000000000003" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # platform → Acme
write_rel "team" "c3000000-0000-0000-0000-000000000004" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # frontend → Acme
write_rel "team" "c3000000-0000-0000-0000-000000000005" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # security → Acme
write_rel "team" "c3000000-0000-0000-0000-000000000006" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # devops → Acme

# TechStart teams
write_rel "team" "c3000000-0000-0000-0000-000000000007" "organization" "organization" "b2000000-0000-0000-0000-000000000002"  # product → TechStart
write_rel "team" "c3000000-0000-0000-0000-000000000008" "organization" "organization" "b2000000-0000-0000-0000-000000000002"  # engineering → TechStart
write_rel "team" "c3000000-0000-0000-0000-000000000009" "organization" "organization" "b2000000-0000-0000-0000-000000000002"  # mobile → TechStart

# OpenSource teams
write_rel "team" "c3000000-0000-0000-0000-000000000010" "organization" "organization" "b2000000-0000-0000-0000-000000000003"  # core → OpenSource
write_rel "team" "c3000000-0000-0000-0000-000000000011" "organization" "organization" "b2000000-0000-0000-0000-000000000003"  # community → OpenSource

# =============================================
# Team Nesting (child relationships)
# =============================================
# Acme: engineering → backend → platform
write_rel "team" "c3000000-0000-0000-0000-000000000001" "child" "team" "c3000000-0000-0000-0000-000000000002"  # engineering has child backend
write_rel "team" "c3000000-0000-0000-0000-000000000002" "child" "team" "c3000000-0000-0000-0000-000000000003"  # backend has child platform
# Acme: engineering → frontend
write_rel "team" "c3000000-0000-0000-0000-000000000001" "child" "team" "c3000000-0000-0000-0000-000000000004"  # engineering has child frontend

# TechStart: engineering → mobile
write_rel "team" "c3000000-0000-0000-0000-000000000008" "child" "team" "c3000000-0000-0000-0000-000000000009"  # engineering has child mobile

echo "[seed-spicedb] Seeding team memberships..."

# =============================================
# Team Memberships
# =============================================
# Acme teams
write_rel "team" "c3000000-0000-0000-0000-000000000003" "member" "user" "a1000000-0000-0000-0000-000000000001"  # Alice in Platform
write_rel "team" "c3000000-0000-0000-0000-000000000002" "member" "user" "a1000000-0000-0000-0000-000000000002"  # Bob in Backend
write_rel "team" "c3000000-0000-0000-0000-000000000004" "member" "user" "a1000000-0000-0000-0000-000000000003"  # Charlie in Frontend
write_rel "team" "c3000000-0000-0000-0000-000000000005" "member" "user" "a1000000-0000-0000-0000-000000000004"  # Diana in Security
write_rel "team" "c3000000-0000-0000-0000-000000000006" "member" "user" "a1000000-0000-0000-0000-000000000002"  # Bob also in DevOps

# TechStart teams
write_rel "team" "c3000000-0000-0000-0000-000000000007" "member" "user" "a1000000-0000-0000-0000-000000000005"  # Eve in Product
write_rel "team" "c3000000-0000-0000-0000-000000000009" "member" "user" "a1000000-0000-0000-0000-000000000006"  # Frank in Mobile

# OpenSource teams
write_rel "team" "c3000000-0000-0000-0000-000000000010" "member" "user" "a1000000-0000-0000-0000-000000000007"  # Grace in Core
write_rel "team" "c3000000-0000-0000-0000-000000000011" "member" "user" "a1000000-0000-0000-0000-000000000008"  # Henry in Community

echo "[seed-spicedb] Seeding repository access relationships..."

# =============================================
# Repository Access
# =============================================
# Acme repos - organization relationship
write_rel "repository" "d4000000-0000-0000-0000-000000000001" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # backend-api → Acme
write_rel "repository" "d4000000-0000-0000-0000-000000000002" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # frontend-app → Acme
write_rel "repository" "d4000000-0000-0000-0000-000000000003" "organization" "organization" "b2000000-0000-0000-0000-000000000001"  # docs → Acme

# TechStart repos
write_rel "repository" "d4000000-0000-0000-0000-000000000004" "organization" "organization" "b2000000-0000-0000-0000-000000000002"  # mobile-app → TechStart
write_rel "repository" "d4000000-0000-0000-0000-000000000005" "organization" "organization" "b2000000-0000-0000-0000-000000000002"  # api-gateway → TechStart

# OpenSource repos
write_rel "repository" "d4000000-0000-0000-0000-000000000006" "organization" "organization" "b2000000-0000-0000-0000-000000000003"  # community-tools → OpenSource

# Engineering team (Acme) has write access to backend-api
write_rel "repository" "d4000000-0000-0000-0000-000000000001" "write" "team" "c3000000-0000-0000-0000-000000000001" "effective_member"  # engineering → backend-api write

# Alice has direct admin access to backend-api (demonstrates additive permissions)
write_rel "repository" "d4000000-0000-0000-0000-000000000001" "admin" "user" "a1000000-0000-0000-0000-000000000001"  # Alice admin on backend-api

# Frontend team has write access to frontend-app
write_rel "repository" "d4000000-0000-0000-0000-000000000002" "write" "team" "c3000000-0000-0000-0000-000000000004" "effective_member"  # frontend → frontend-app write

# Security team has read access to all Acme repos
write_rel "repository" "d4000000-0000-0000-0000-000000000001" "read" "team" "c3000000-0000-0000-0000-000000000005" "effective_member"  # security → backend-api read
write_rel "repository" "d4000000-0000-0000-0000-000000000002" "read" "team" "c3000000-0000-0000-0000-000000000005" "effective_member"  # security → frontend-app read
write_rel "repository" "d4000000-0000-0000-0000-000000000003" "read" "team" "c3000000-0000-0000-0000-000000000005" "effective_member"  # security → docs read

# Public repos: user:* has public_reader access
write_rel "repository" "d4000000-0000-0000-0000-000000000003" "public_reader" "user" "*"  # docs = public
write_rel "repository" "d4000000-0000-0000-0000-000000000006" "public_reader" "user" "*"  # community-tools = public

# Product team (TechStart) has write access to mobile-app
write_rel "repository" "d4000000-0000-0000-0000-000000000004" "write" "team" "c3000000-0000-0000-0000-000000000007" "effective_member"  # product → mobile-app write

# Engineering team (TechStart) has write access to api-gateway
write_rel "repository" "d4000000-0000-0000-0000-000000000005" "write" "team" "c3000000-0000-0000-0000-000000000008" "effective_member"  # engineering → api-gateway write

# Core team (OpenSource) has admin access to community-tools
write_rel "repository" "d4000000-0000-0000-0000-000000000006" "admin" "team" "c3000000-0000-0000-0000-000000000010" "effective_member"  # core → community-tools admin

echo "[seed-spicedb] Seeding branch protection relationships..."

# =============================================
# Branch Protection Relationships
# =============================================
# Branch protection rule IDs match V3 seed data (branch_protection_rules table)
# backend-api main rule
write_rel "branch" "180b0000-0000-0000-0000-000000000001" "repository" "repository" "d4000000-0000-0000-0000-000000000001"
write_rel "branch" "180b0000-0000-0000-0000-000000000001" "allowed_pusher" "team" "c3000000-0000-0000-0000-000000000003" "effective_member"  # platform can push to main

# frontend-app main rule
write_rel "branch" "180b0000-0000-0000-0000-000000000003" "repository" "repository" "d4000000-0000-0000-0000-000000000002"

# mobile-app main rule
write_rel "branch" "180b0000-0000-0000-0000-000000000004" "repository" "repository" "d4000000-0000-0000-0000-000000000004"

# community-tools main rule
write_rel "branch" "180b0000-0000-0000-0000-000000000005" "repository" "repository" "d4000000-0000-0000-0000-000000000006"

echo "[seed-spicedb] SpiceDB relationship seeding complete!"
touch "$SEED_FLAG"
