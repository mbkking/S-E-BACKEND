-- V88: platform modules catalog and entitlements
CREATE TABLE IF NOT EXISTS platform_modules (
  id UUID PRIMARY KEY,
  code VARCHAR(80) NOT NULL UNIQUE,
  name VARCHAR(255) NOT NULL,
  description TEXT,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS platform_client_modules (
  client_id UUID NOT NULL REFERENCES platform_clients(id),
  module_id UUID NOT NULL REFERENCES platform_modules(id),
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  enabled_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (client_id, module_id)
);

INSERT INTO platform_modules (id, code, name, description, active)
VALUES
  ('00000000-0000-0000-0000-000000000c01','PROJECTS','Projets','Gestion des projets',TRUE),
  ('00000000-0000-0000-0000-000000000c02','LOGFRAME','Cadre logique','Logframe et indicateurs',TRUE),
  ('00000000-0000-0000-0000-000000000c03','COLLECTION','Collecte','Formulaires et soumissions',TRUE),
  ('00000000-0000-0000-0000-000000000c04','FINANCE','Finance','Budget et d?penses',TRUE),
  ('00000000-0000-0000-0000-000000000c05','REPORTS','Rapports','Rapports et exports',TRUE),
  ('00000000-0000-0000-0000-000000000c06','DOCUMENTS','Documents','Gestion documentaire',TRUE)
ON CONFLICT (code) DO NOTHING;
