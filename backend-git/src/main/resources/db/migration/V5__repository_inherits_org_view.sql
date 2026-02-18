-- Ensure repository visibility can be inherited from organization membership.
-- This aligns runtime behavior with the demo flow where linking:
--   repository:<repo>#organization@organization:<org>
-- should make organization members able to view/pull the repository.

WITH source_schema AS (
    SELECT schema_content, created_by
    FROM schema_versions
    WHERE is_current = TRUE
    ORDER BY created_at DESC
    LIMIT 1
)
INSERT INTO schema_versions (
    version_number,
    name,
    description,
    schema_content,
    created_by,
    is_current
)
SELECT
    'v1.0.1',
    'Repository Organization View Inheritance',
    'Repository view includes organization->view for demo relationship flows',
    CASE
        WHEN schema_content LIKE '%permission view = public_reader + read + write + admin + organization->view%'
            OR schema_content LIKE '%permission view = admin + organization->view + write + read + public_reader%'
            THEN schema_content
        ELSE REPLACE(
            schema_content,
            'permission view = public_reader + read + write + admin',
            'permission view = public_reader + read + write + admin + organization->view'
        )
    END,
    created_by,
    TRUE
FROM source_schema;

UPDATE schema_versions
SET is_current = (version_number = 'v1.0.1')
WHERE is_current = TRUE OR version_number = 'v1.0.1';
