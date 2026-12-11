-- V87: platform clients and licenses
CREATE TABLE IF NOT EXISTS platform_clients (
  id UUID PRIMARY KEY,
  organization_id UUID NOT NULL UNIQUE REFERENCES organizations(id),
  display_name VARCHAR(255) NOT NULL,
  contact_email VARCHAR(320),
  status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
  provisioned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  provisioned_by UUID REFERENCES users(id),
  notes TEXT
);

CREATE TABLE IF NOT EXISTS platform_licenses (
  id UUID PRIMARY KEY,
  client_id UUID NOT NULL REFERENCES platform_clients(id),
  plan_code VARCHAR(80) NOT NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
  starts_at DATE,
  ends_at DATE,
  max_users INTEGER,
  notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_platform_licenses_client ON platform_licenses(client_id);
