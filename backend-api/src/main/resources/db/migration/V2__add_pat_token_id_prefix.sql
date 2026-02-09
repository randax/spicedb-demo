-- Add token_id_prefix column for efficient PAT lookup
-- Instead of iterating all tokens with O(n) bcrypt checks,
-- we store a unique prefix identifier to enable direct lookup.
ALTER TABLE personal_access_tokens ADD COLUMN token_id_prefix VARCHAR(16);

CREATE UNIQUE INDEX idx_pats_token_id_prefix ON personal_access_tokens(token_id_prefix);
