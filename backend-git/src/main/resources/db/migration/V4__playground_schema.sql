-- Schema Versions table for SpiceDB schema versioning
CREATE TABLE schema_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_number VARCHAR(20) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    schema_content TEXT NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_schema_version_number UNIQUE (version_number)
);

CREATE INDEX idx_schema_versions_is_current ON schema_versions (is_current) WHERE is_current = TRUE;
CREATE INDEX idx_schema_versions_created_at ON schema_versions (created_at DESC);

-- Playground Assertions table
CREATE TABLE playground_assertions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    assertion_type VARCHAR(50) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    permission VARCHAR(100) NOT NULL,
    resource VARCHAR(200) NOT NULL,
    relation VARCHAR(100),
    description TEXT,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_playground_assertions_created_by ON playground_assertions (created_by);

-- Seed initial schema version from current schema.zed content
INSERT INTO schema_versions (version_number, name, description, schema_content, created_by, is_current)
VALUES (
    'v1.0.0',
    'Initial Gitty Schema',
    'Base schema with organization, team, repository, pull_request, and branch definitions',
    'definition user {}

definition organization {
    relation owner: user
    relation admin: user
    relation member: user
    relation billing: user

    permission create_team = admin + owner
    permission create_repository = admin + owner
    permission invite_member = admin + owner
    permission manage_billing = billing + owner
    permission view = member + admin + owner
}

definition team {
    relation organization: organization
    relation child: team
    relation member: user

    permission effective_member = member + child->effective_member

    permission view = effective_member + organization->view
    permission manage = organization->admin + organization->owner
    permission add_member = organization->admin + organization->owner
}

definition repository {
    relation organization: organization
    relation admin: user | team#effective_member
    relation write: user | team#effective_member
    relation read: user | team#effective_member
    relation public_reader: user:*

    permission delete = admin
    permission push = write + admin
    permission pull = view
    permission manage_access = admin + organization->owner
    permission view = public_reader + read + write + admin
}

definition pull_request {
    relation repository: repository
    relation author: user
    relation reviewer: user

    permission view = repository->pull
    permission approve = repository->write - author
    permission merge = repository->write
    permission close = repository->write + author
}

definition branch {
    relation repository: repository
    relation allowed_pusher: user | team#effective_member
    relation allowed_deleter: user | team#effective_member

    permission push_unrestricted = repository->push
    permission push_restricted = allowed_pusher + repository->admin
    permission delete_unrestricted = repository->delete
    permission delete_restricted = allowed_deleter + repository->admin
}',
    NULL,
    TRUE
);
