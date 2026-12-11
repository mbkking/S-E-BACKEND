-- V84: organization invitations (client org scope)

CREATE TABLE IF NOT EXISTS organization_invitations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations (id),
    email VARCHAR(320) NOT NULL,
    role_id UUID REFERENCES roles (id),
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMPTZ NOT NULL,
    invited_by_user_id UUID REFERENCES users (id),
    accepted_by_user_id UUID REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    note TEXT
);

CREATE INDEX IF NOT EXISTS idx_org_invitations_org_status ON organization_invitations (organization_id, status);
CREATE INDEX IF NOT EXISTS idx_org_invitations_email ON organization_invitations (lower(email));
