-- V89: platform invitations
CREATE TABLE IF NOT EXISTS platform_invitations (
  id UUID PRIMARY KEY,
  email VARCHAR(320) NOT NULL,
  token_hash VARCHAR(128) NOT NULL UNIQUE,
  status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
  expires_at TIMESTAMPTZ NOT NULL,
  invited_by_user_id UUID REFERENCES users(id),
  accepted_by_user_id UUID REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  accepted_at TIMESTAMPTZ,
  revoked_at TIMESTAMPTZ,
  note TEXT
);
CREATE INDEX IF NOT EXISTS idx_platform_invitations_email ON platform_invitations(lower(email));
