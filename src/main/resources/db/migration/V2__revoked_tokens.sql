-- Hold token revocations: conductor devices poll this to stay current offline
CREATE TABLE revoked_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL,
    hold_id     UUID,
    reason      VARCHAR(64) NOT NULL DEFAULT 'MANUAL',
    revoked_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_revoked_user     ON revoked_tokens(user_id);
CREATE INDEX idx_revoked_hold     ON revoked_tokens(hold_id) WHERE hold_id IS NOT NULL;
CREATE INDEX idx_revoked_at       ON revoked_tokens(revoked_at);
