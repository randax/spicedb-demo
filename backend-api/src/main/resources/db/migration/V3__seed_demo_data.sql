-- =============================================
-- V3: Seed Demo Data for Gitty Application
-- =============================================
-- This migration creates realistic demo data for
-- demonstrating SpiceDB authorization patterns.
-- =============================================

-- =============================================
-- Users (8 demo users)
-- =============================================
-- Passwords: all demo users use 'demo_password' (BCrypt hashed)
-- Zitadel IDs are synthetic for demo purposes

INSERT INTO users (id, zitadel_id, username, email, display_name, avatar_url, created_at, updated_at) VALUES
  ('a1000000-0000-0000-0000-000000000001', 'zitadel-alice-001',  'alice',   'alice@acme.com',       'Alice Anderson', NULL, now() - interval '90 days', now() - interval '1 day'),
  ('a1000000-0000-0000-0000-000000000002', 'zitadel-bob-002',    'bob',     'bob@acme.com',         'Bob Builder',    NULL, now() - interval '85 days', now() - interval '2 days'),
  ('a1000000-0000-0000-0000-000000000003', 'zitadel-charlie-003','charlie', 'charlie@acme.com',     'Charlie Chen',   NULL, now() - interval '80 days', now() - interval '3 days'),
  ('a1000000-0000-0000-0000-000000000004', 'zitadel-diana-004',  'diana',   'diana@acme.com',       'Diana Davis',    NULL, now() - interval '75 days', now() - interval '5 days'),
  ('a1000000-0000-0000-0000-000000000005', 'zitadel-eve-005',    'eve',     'eve@techstart.io',     'Eve Evans',      NULL, now() - interval '70 days', now() - interval '4 days'),
  ('a1000000-0000-0000-0000-000000000006', 'zitadel-frank-006',  'frank',   'frank@techstart.io',   'Frank Foster',   NULL, now() - interval '65 days', now() - interval '6 days'),
  ('a1000000-0000-0000-0000-000000000007', 'zitadel-grace-007',  'grace',   'grace@opensource.org',  'Grace Green',    NULL, now() - interval '60 days', now() - interval '2 days'),
  ('a1000000-0000-0000-0000-000000000008', 'zitadel-henry-008',  'henry',   'henry@opensource.org',  'Henry Hill',     NULL, now() - interval '55 days', now() - interval '7 days');

-- =============================================
-- Organizations (3 orgs)
-- =============================================

INSERT INTO organizations (id, name, display_name, description, created_at, updated_at) VALUES
  ('b2000000-0000-0000-0000-000000000001', 'acme',       'Acme Corp',              'Enterprise software company building scalable solutions',                now() - interval '90 days', now() - interval '1 day'),
  ('b2000000-0000-0000-0000-000000000002', 'techstart',  'TechStart',              'Innovative startup disrupting the mobile payments space',                now() - interval '70 days', now() - interval '4 days'),
  ('b2000000-0000-0000-0000-000000000003', 'opensource', 'OpenSource Foundation',  'Open source community building developer tools for everyone',            now() - interval '60 days', now() - interval '2 days');

-- =============================================
-- Teams (hierarchical, 3+ levels of nesting)
-- =============================================

-- Acme Corp teams
INSERT INTO teams (id, organization_id, parent_team_id, name, description, privacy, created_at, updated_at) VALUES
  ('c3000000-0000-0000-0000-000000000001', 'b2000000-0000-0000-0000-000000000001', NULL,                                    'engineering', 'All engineering staff',                      'visible', now() - interval '89 days', now() - interval '1 day'),
  ('c3000000-0000-0000-0000-000000000002', 'b2000000-0000-0000-0000-000000000001', 'c3000000-0000-0000-0000-000000000001',  'backend',     'Backend services team',                      'visible', now() - interval '88 days', now() - interval '1 day'),
  ('c3000000-0000-0000-0000-000000000003', 'b2000000-0000-0000-0000-000000000001', 'c3000000-0000-0000-0000-000000000002',  'platform',    'Platform infrastructure and core services',  'visible', now() - interval '87 days', now() - interval '1 day'),
  ('c3000000-0000-0000-0000-000000000004', 'b2000000-0000-0000-0000-000000000001', 'c3000000-0000-0000-0000-000000000001',  'frontend',    'Frontend and UI team',                       'visible', now() - interval '86 days', now() - interval '2 days'),
  ('c3000000-0000-0000-0000-000000000005', 'b2000000-0000-0000-0000-000000000001', NULL,                                    'security',    'Security and compliance team',               'secret',  now() - interval '85 days', now() - interval '3 days'),
  ('c3000000-0000-0000-0000-000000000006', 'b2000000-0000-0000-0000-000000000001', NULL,                                    'devops',      'DevOps and infrastructure',                  'visible', now() - interval '84 days', now() - interval '5 days');

-- TechStart teams
INSERT INTO teams (id, organization_id, parent_team_id, name, description, privacy, created_at, updated_at) VALUES
  ('c3000000-0000-0000-0000-000000000007', 'b2000000-0000-0000-0000-000000000002', NULL,                                    'product',     'Product management team',                    'visible', now() - interval '69 days', now() - interval '4 days'),
  ('c3000000-0000-0000-0000-000000000008', 'b2000000-0000-0000-0000-000000000002', NULL,                                    'engineering', 'Engineering team',                           'visible', now() - interval '68 days', now() - interval '4 days'),
  ('c3000000-0000-0000-0000-000000000009', 'b2000000-0000-0000-0000-000000000002', 'c3000000-0000-0000-0000-000000000008',  'mobile',      'Mobile development team',                    'visible', now() - interval '67 days', now() - interval '6 days');

-- OpenSource Foundation teams
INSERT INTO teams (id, organization_id, parent_team_id, name, description, privacy, created_at, updated_at) VALUES
  ('c3000000-0000-0000-0000-000000000010', 'b2000000-0000-0000-0000-000000000003', NULL,                                    'core',        'Core maintainers',                           'visible', now() - interval '59 days', now() - interval '2 days'),
  ('c3000000-0000-0000-0000-000000000011', 'b2000000-0000-0000-0000-000000000003', NULL,                                    'community',   'Community contributors and moderators',       'visible', now() - interval '58 days', now() - interval '7 days');

-- =============================================
-- Repositories (6 repos, mix of public/private)
-- =============================================

INSERT INTO repositories (id, organization_id, name, description, visibility, default_branch, created_at, updated_at) VALUES
  ('d4000000-0000-0000-0000-000000000001', 'b2000000-0000-0000-0000-000000000001', 'backend-api',      'Core backend API service with authentication and authorization', 'private', 'main', now() - interval '80 days', now() - interval '1 day'),
  ('d4000000-0000-0000-0000-000000000002', 'b2000000-0000-0000-0000-000000000001', 'frontend-app',     'React-based frontend application',                              'private', 'main', now() - interval '78 days', now() - interval '2 days'),
  ('d4000000-0000-0000-0000-000000000003', 'b2000000-0000-0000-0000-000000000001', 'docs',             'Public documentation and API reference',                        'public',  'main', now() - interval '75 days', now() - interval '3 days'),
  ('d4000000-0000-0000-0000-000000000004', 'b2000000-0000-0000-0000-000000000002', 'mobile-app',       'Cross-platform mobile payment application',                     'private', 'main', now() - interval '65 days', now() - interval '4 days'),
  ('d4000000-0000-0000-0000-000000000005', 'b2000000-0000-0000-0000-000000000002', 'api-gateway',      'API gateway and routing service',                               'private', 'main', now() - interval '60 days', now() - interval '6 days'),
  ('d4000000-0000-0000-0000-000000000006', 'b2000000-0000-0000-0000-000000000003', 'community-tools',  'Open source developer tools and utilities',                     'public',  'main', now() - interval '55 days', now() - interval '2 days');

-- =============================================
-- Personal Access Tokens
-- =============================================
-- Token format: gitty_pat_<token_id_prefix>_<random>
-- Matches PatService / PatValidationService expected format.
-- Raw tokens (for use in git clone/push commands):
--   alice:   gitty_pat_a1b2c3d4_demo-alice-acme-token-for-gitty
--   bob:     gitty_pat_b1b2c3d4_demo-bob-acme-token-for-gitty
--   charlie: gitty_pat_c1b2c3d4_demo-charlie-acme-token-for-gitty
--   diana:   gitty_pat_d1b2c3d4_demo-diana-acme-token-for-gitty
--   eve:     gitty_pat_e1b2c3d4_demo-eve-techstart-token-for-gitty
--   frank:   gitty_pat_f1b2c3d4_demo-frank-techstart-token-for-gitty
--   grace:   gitty_pat_91b2c3d4_demo-grace-opensource-token-for-gitty
--   henry:   gitty_pat_81b2c3d4_demo-henry-opensource-token-for-gitty
-- token_id_prefix stores only the hex prefix (e.g., 'a1b2c3d4').
-- token_hash stores the BCrypt hash of the full raw token.

INSERT INTO personal_access_tokens (id, user_id, name, token_hash, token_id_prefix, created_at, last_used_at) VALUES
  ('e5000000-0000-0000-0000-000000000001', 'a1000000-0000-0000-0000-000000000001', 'alice-dev-token',    '$2b$10$h2KTdH48/Nt8DXevTxxAbe5sW3tT7v4WH6httOqCnspZt1ScDDpU.', 'a1b2c3d4',  now() - interval '30 days', now() - interval '1 day'),
  ('e5000000-0000-0000-0000-000000000002', 'a1000000-0000-0000-0000-000000000002', 'bob-ci-token',       '$2b$10$ukxj4snnTBiBIjlDlwiaZe2SiVc.97CUogbAfJgYaJzergEUZozwG', 'b1b2c3d4',  now() - interval '28 days', now() - interval '2 days'),
  ('e5000000-0000-0000-0000-000000000003', 'a1000000-0000-0000-0000-000000000003', 'charlie-dev-token',  '$2b$10$BdqvvElBhpX13l9Xm2z3n.ooIEsc2/jAe2hZ17gzn1e6YRNbpTQTW', 'c1b2c3d4',  now() - interval '25 days', now() - interval '3 days'),
  ('e5000000-0000-0000-0000-000000000004', 'a1000000-0000-0000-0000-000000000004', 'diana-sec-token',    '$2b$10$sOtwinqb8AROqxe7RUG/u.oqQshjLOiIAm/l3D.Lehj876MCFRBrq', 'd1b2c3d4',  now() - interval '20 days', now() - interval '5 days'),
  ('e5000000-0000-0000-0000-000000000005', 'a1000000-0000-0000-0000-000000000005', 'eve-dev-token',      '$2b$10$cPRSC5OplqOmkvTu6fX0o.g4WMkFyynm2lrOnFNCKmp9ItMLm62xm', 'e1b2c3d4',  now() - interval '18 days', now() - interval '4 days'),
  ('e5000000-0000-0000-0000-000000000006', 'a1000000-0000-0000-0000-000000000006', 'frank-mobile-token', '$2b$10$cbbLtllMLEyTcQK.vPcv9.J0yYTD.GnlGcfxWjfMmYCa99qDXNzXa', 'f1b2c3d4',  now() - interval '15 days', now() - interval '6 days'),
  ('e5000000-0000-0000-0000-000000000007', 'a1000000-0000-0000-0000-000000000007', 'grace-oss-token',    '$2b$10$hK0lpg.2Q1xnds4ujfUSv.XL.13KY2BKLn72V80rJL.AhcDm0TTS.', '91b2c3d4',  now() - interval '12 days', now() - interval '2 days'),
  ('e5000000-0000-0000-0000-000000000008', 'a1000000-0000-0000-0000-000000000008', 'henry-contrib-token','$2b$10$7JleYV.vM4/Luo6nzEYz5eBmVNYYd0SNykJLZziGeTBxR49axLAQO', '81b2c3d4',  now() - interval '10 days', now() - interval '7 days');

-- =============================================
-- Pull Requests (10 PRs across repositories)
-- =============================================

INSERT INTO pull_requests (id, repository_id, pr_number, title, description, author_id, base_branch, head_branch, status, merged_at, merged_by_id, created_at, updated_at) VALUES
  -- Acme backend-api PRs
  ('f6000000-0000-0000-0000-000000000001', 'd4000000-0000-0000-0000-000000000001', 1, 'Add JWT authentication middleware',
    'Implements JWT token validation for API endpoints.\n\n- Adds token parsing and validation\n- Integrates with Zitadel OIDC discovery\n- Adds auth middleware to filter chain',
    'a1000000-0000-0000-0000-000000000001', 'main', 'feature/jwt-auth', 'merged',
    now() - interval '60 days', 'a1000000-0000-0000-0000-000000000002',
    now() - interval '65 days', now() - interval '60 days'),

  ('f6000000-0000-0000-0000-000000000002', 'd4000000-0000-0000-0000-000000000001', 2, 'Implement rate limiting for API endpoints',
    'Adds configurable rate limiting using token bucket algorithm.\n\n- Per-user rate limits\n- Configurable via application.yml\n- Returns 429 with Retry-After header',
    'a1000000-0000-0000-0000-000000000002', 'main', 'feature/rate-limiting', 'merged',
    now() - interval '45 days', 'a1000000-0000-0000-0000-000000000001',
    now() - interval '50 days', now() - interval '45 days'),

  ('f6000000-0000-0000-0000-000000000003', 'd4000000-0000-0000-0000-000000000001', 3, 'Fix SQL injection vulnerability in search',
    'Critical security fix: parameterizes user input in repository search query.\n\n- Uses prepared statements\n- Adds input validation\n- Adds regression tests',
    'a1000000-0000-0000-0000-000000000004', 'main', 'fix/sql-injection', 'merged',
    now() - interval '30 days', 'a1000000-0000-0000-0000-000000000001',
    now() - interval '32 days', now() - interval '30 days'),

  ('f6000000-0000-0000-0000-000000000004', 'd4000000-0000-0000-0000-000000000001', 4, 'Add pagination support to list endpoints',
    'Implements cursor-based pagination for all list API endpoints.\n\n- Uses keyset pagination for performance\n- Adds page size configuration\n- Updates API documentation',
    'a1000000-0000-0000-0000-000000000003', 'main', 'feature/pagination', 'open',
    NULL, NULL,
    now() - interval '5 days', now() - interval '2 days'),

  ('f6000000-0000-0000-0000-000000000005', 'd4000000-0000-0000-0000-000000000001', 5, 'Refactor database connection pooling',
    'Optimizes connection pool settings and adds monitoring.\n\n- Switches to HikariCP configuration\n- Adds connection pool metrics\n- Adds health check for pool status',
    'a1000000-0000-0000-0000-000000000002', 'main', 'refactor/connection-pool', 'open',
    NULL, NULL,
    now() - interval '3 days', now() - interval '1 day'),

  -- Acme frontend-app PRs
  ('f6000000-0000-0000-0000-000000000006', 'd4000000-0000-0000-0000-000000000002', 1, 'Implement dark mode theme',
    'Adds system-preference-aware dark mode with manual toggle.\n\n- Uses CSS custom properties\n- Persists preference in localStorage\n- Smooth transition animations',
    'a1000000-0000-0000-0000-000000000003', 'main', 'feature/dark-mode', 'merged',
    now() - interval '40 days', 'a1000000-0000-0000-0000-000000000001',
    now() - interval '45 days', now() - interval '40 days'),

  ('f6000000-0000-0000-0000-000000000007', 'd4000000-0000-0000-0000-000000000002', 2, 'Add repository file browser component',
    'New component for browsing repository files and directories.\n\n- Tree view navigation\n- Syntax highlighting for code files\n- Breadcrumb navigation',
    'a1000000-0000-0000-0000-000000000003', 'main', 'feature/file-browser', 'open',
    NULL, NULL,
    now() - interval '7 days', now() - interval '3 days'),

  -- TechStart mobile-app PRs
  ('f6000000-0000-0000-0000-000000000008', 'd4000000-0000-0000-0000-000000000004', 1, 'Add biometric authentication',
    'Implements Face ID and Touch ID authentication for mobile app.\n\n- Fallback to PIN code\n- Secure enclave key storage\n- Session management integration',
    'a1000000-0000-0000-0000-000000000006', 'main', 'feature/biometric-auth', 'merged',
    now() - interval '20 days', 'a1000000-0000-0000-0000-000000000005',
    now() - interval '25 days', now() - interval '20 days'),

  -- OpenSource community-tools PRs
  ('f6000000-0000-0000-0000-000000000009', 'd4000000-0000-0000-0000-000000000006', 1, 'Add CLI scaffolding tool',
    'New CLI tool for scaffolding project templates.\n\n- Interactive prompts\n- Multiple language templates\n- Git initialization',
    'a1000000-0000-0000-0000-000000000008', 'main', 'feature/cli-scaffold', 'open',
    NULL, NULL,
    now() - interval '10 days', now() - interval '5 days'),

  ('f6000000-0000-0000-0000-000000000010', 'd4000000-0000-0000-0000-000000000006', 2, 'Fix broken links in documentation',
    'Fixes several broken links in README and contribution guide.\n\n- Updates outdated URLs\n- Adds link checking to CI',
    'a1000000-0000-0000-0000-000000000008', 'main', 'fix/broken-links', 'closed',
    NULL, NULL,
    now() - interval '15 days', now() - interval '12 days');

-- =============================================
-- PR Reviews
-- =============================================

INSERT INTO pr_reviews (id, pull_request_id, reviewer_id, status, comment, created_at) VALUES
  -- PR #1 (JWT auth) - approved by Bob and Diana
  ('170a0000-0000-0000-0000-000000000001', 'f6000000-0000-0000-0000-000000000001', 'a1000000-0000-0000-0000-000000000002', 'approved',
    'LGTM! Token validation looks solid. Good integration with Zitadel.', now() - interval '62 days'),
  ('170a0000-0000-0000-0000-000000000002', 'f6000000-0000-0000-0000-000000000001', 'a1000000-0000-0000-0000-000000000004', 'approved',
    'Security review passed. Token handling follows best practices.', now() - interval '61 days'),

  -- PR #2 (Rate limiting) - approved by Alice
  ('170a0000-0000-0000-0000-000000000003', 'f6000000-0000-0000-0000-000000000002', 'a1000000-0000-0000-0000-000000000001', 'approved',
    'Good implementation. Consider adding per-endpoint limits in the future.', now() - interval '47 days'),

  -- PR #3 (SQL injection fix) - approved by Alice and Bob
  ('170a0000-0000-0000-0000-000000000004', 'f6000000-0000-0000-0000-000000000003', 'a1000000-0000-0000-0000-000000000001', 'approved',
    'Critical fix, verified the parameterization is correct.', now() - interval '31 days'),
  ('170a0000-0000-0000-0000-000000000005', 'f6000000-0000-0000-0000-000000000003', 'a1000000-0000-0000-0000-000000000002', 'approved',
    'Regression tests look comprehensive. Merging ASAP.', now() - interval '31 days'),

  -- PR #4 (Pagination) - changes requested by Bob, then commented by Alice
  ('170a0000-0000-0000-0000-000000000006', 'f6000000-0000-0000-0000-000000000004', 'a1000000-0000-0000-0000-000000000002', 'changes_requested',
    'The cursor encoding needs to handle edge cases for null timestamps. See inline comments.', now() - interval '4 days'),
  ('170a0000-0000-0000-0000-000000000007', 'f6000000-0000-0000-0000-000000000004', 'a1000000-0000-0000-0000-000000000001', 'commented',
    'Overall approach is great. Agreeing with Bob on the cursor edge case.', now() - interval '3 days'),

  -- PR #5 (Connection pooling) - approved by Alice
  ('170a0000-0000-0000-0000-000000000008', 'f6000000-0000-0000-0000-000000000005', 'a1000000-0000-0000-0000-000000000001', 'approved',
    'HikariCP settings look good. Metrics integration is a nice touch.', now() - interval '2 days'),

  -- PR #6 (Dark mode) - approved by Alice
  ('170a0000-0000-0000-0000-000000000009', 'f6000000-0000-0000-0000-000000000006', 'a1000000-0000-0000-0000-000000000001', 'approved',
    'Smooth transitions and good system preference detection.', now() - interval '42 days'),

  -- PR #8 (Biometric auth) - approved by Eve
  ('170a0000-0000-0000-0000-000000000010', 'f6000000-0000-0000-0000-000000000008', 'a1000000-0000-0000-0000-000000000005', 'approved',
    'Secure enclave integration looks correct. PIN fallback works well.', now() - interval '22 days'),

  -- PR #9 (CLI scaffold) - commented by Grace
  ('170a0000-0000-0000-0000-000000000011', 'f6000000-0000-0000-0000-000000000009', 'a1000000-0000-0000-0000-000000000007', 'commented',
    'Nice start! Could we add a Rust template as well?', now() - interval '8 days');

-- =============================================
-- Branch Protection Rules
-- =============================================

INSERT INTO branch_protection_rules (id, repository_id, branch_pattern, require_pull_request, required_approvals, require_code_owner_approval, require_status_checks, created_at, updated_at) VALUES
  -- Acme backend-api: strict protection on main
  ('180b0000-0000-0000-0000-000000000001', 'd4000000-0000-0000-0000-000000000001', 'main',      true,  2, true,  true,  now() - interval '79 days', now() - interval '1 day'),
  -- Acme backend-api: moderate protection on release branches
  ('180b0000-0000-0000-0000-000000000002', 'd4000000-0000-0000-0000-000000000001', 'release/*', true,  1, false, true,  now() - interval '70 days', now() - interval '5 days'),
  -- Acme frontend-app: standard protection on main
  ('180b0000-0000-0000-0000-000000000003', 'd4000000-0000-0000-0000-000000000002', 'main',      true,  1, false, false, now() - interval '77 days', now() - interval '2 days'),
  -- TechStart mobile-app: strict protection on main
  ('180b0000-0000-0000-0000-000000000004', 'd4000000-0000-0000-0000-000000000004', 'main',      true,  1, true,  true,  now() - interval '64 days', now() - interval '4 days'),
  -- OpenSource community-tools: light protection on main
  ('180b0000-0000-0000-0000-000000000005', 'd4000000-0000-0000-0000-000000000006', 'main',      true,  1, false, false, now() - interval '54 days', now() - interval '2 days');

-- =============================================
-- Required Reviewer Teams
-- =============================================

INSERT INTO required_reviewer_teams (id, branch_protection_rule_id, team_id, required_approvals) VALUES
  -- Acme backend-api main: requires Security team approval
  ('190c0000-0000-0000-0000-000000000001', '180b0000-0000-0000-0000-000000000001', 'c3000000-0000-0000-0000-000000000005', 1),
  -- Acme backend-api main: requires Backend team approval
  ('190c0000-0000-0000-0000-000000000002', '180b0000-0000-0000-0000-000000000001', 'c3000000-0000-0000-0000-000000000002', 1),
  -- TechStart mobile-app main: requires Product team approval
  ('190c0000-0000-0000-0000-000000000003', '180b0000-0000-0000-0000-000000000004', 'c3000000-0000-0000-0000-000000000007', 1);
