-- Expand role CHECK constraint to include org roles
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IN ('PASSENGER','ADMIN','OPERATOR','ORG_OWNER','ORG_MANAGER','CONDUCTOR','DRIVER'));

-- Organizations: fleet owners (Sajha Yatayat, private bus owner, individual operator)
CREATE TABLE organizations (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(100) NOT NULL,
    type        VARCHAR(20) NOT NULL CHECK (type IN ('COOPERATIVE','PRIVATE','INDIVIDUAL')),
    reg_number  VARCHAR(50) UNIQUE,
    phone       VARCHAR(15),
    address     TEXT,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Org members: links users to orgs with a role within that org
CREATE TABLE org_members (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    org_id    UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id   UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    org_role  VARCHAR(20) NOT NULL CHECK (org_role IN ('OWNER','MANAGER','CONDUCTOR','DRIVER')),
    active    BOOLEAN NOT NULL DEFAULT TRUE,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(org_id, user_id)
);

-- One active org per user (a conductor can't work two orgs simultaneously)
CREATE UNIQUE INDEX idx_org_members_active_user ON org_members(user_id) WHERE active = TRUE;
CREATE INDEX idx_org_members_org  ON org_members(org_id);
CREATE INDEX idx_org_members_user ON org_members(user_id);
