-- V68 : finalisation M11 services transversaux (jobs, imports, partages rapports).
-- Migration additive : V36/V37/V43/V44 restent inchanges.

-- 1. Jobs imports : tra?abilite, idempotence, organisation/perimetre.
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS organization_id UUID;
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS project_id UUID;
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS file_sha256 VARCHAR(64);
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS started_at TIMESTAMPTZ;
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMPTZ;
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS cancel_reason TEXT;
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS result_summary JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE import_jobs ADD COLUMN IF NOT EXISTS error_message TEXT;

ALTER TABLE import_jobs DROP CONSTRAINT IF EXISTS fk_import_jobs_org;
ALTER TABLE import_jobs ADD CONSTRAINT fk_import_jobs_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE RESTRICT;
ALTER TABLE import_jobs DROP CONSTRAINT IF EXISTS fk_import_jobs_project;
ALTER TABLE import_jobs ADD CONSTRAINT fk_import_jobs_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_import_jobs_org ON import_jobs(organization_id);
CREATE INDEX IF NOT EXISTS idx_import_jobs_project ON import_jobs(project_id);
CREATE INDEX IF NOT EXISTS idx_import_jobs_sha ON import_jobs(file_sha256);

-- 2. Jobs rapports : organisation, annulation, progression simple.
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS organization_id UUID;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS started_at TIMESTAMPTZ;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMPTZ;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS cancel_reason TEXT;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS progress_percent INT NOT NULL DEFAULT 0;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS result_summary JSONB NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE report_jobs DROP CONSTRAINT IF EXISTS fk_report_jobs_org;
ALTER TABLE report_jobs ADD CONSTRAINT fk_report_jobs_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE RESTRICT;

CREATE INDEX IF NOT EXISTS idx_report_jobs_org ON report_jobs(organization_id);

-- Backfill organisation depuis le createur/projet.
UPDATE import_jobs j
SET organization_id = u.organization_id
FROM users u
WHERE j.requested_by = u.id AND j.organization_id IS NULL;

UPDATE report_jobs r
SET organization_id = p.organization_id
FROM projects p
WHERE r.project_id = p.id AND r.organization_id IS NULL;

UPDATE report_jobs r
SET organization_id = u.organization_id
FROM users u
WHERE r.requested_by = u.id AND r.organization_id IS NULL;

-- 3. Partage explicite des rapports (ressource ciblee, pas d'acces global).
CREATE TABLE IF NOT EXISTS report_shares (
    id UUID PRIMARY KEY,
    report_id UUID NOT NULL REFERENCES report_jobs(id) ON DELETE CASCADE,
    target_user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    target_role_code VARCHAR(30),
    permission VARCHAR(30) NOT NULL DEFAULT 'READ',
    granted_by UUID REFERENCES users(id) ON DELETE SET NULL,
    expires_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    revoked_by UUID REFERENCES users(id) ON DELETE SET NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_report_shares_target CHECK (target_user_id IS NOT NULL OR target_role_code IS NOT NULL),
    CONSTRAINT ck_report_shares_permission CHECK (permission IN ('READ','DOWNLOAD'))
);
CREATE INDEX IF NOT EXISTS idx_report_shares_report ON report_shares(report_id);
CREATE INDEX IF NOT EXISTS idx_report_shares_target_user ON report_shares(target_user_id);
CREATE INDEX IF NOT EXISTS idx_report_shares_target_role ON report_shares(target_role_code);

CREATE TABLE IF NOT EXISTS report_share_audit (
    id UUID PRIMARY KEY,
    report_share_id UUID REFERENCES report_shares(id) ON DELETE CASCADE,
    report_id UUID NOT NULL REFERENCES report_jobs(id) ON DELETE CASCADE,
    action VARCHAR(30) NOT NULL,
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_report_share_audit_report ON report_share_audit(report_id);

-- 4. Permissions complementaires.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('report:share', 'report', 'share', 'Partager un rapport explicitement'),
    ('import:cancel', 'import', 'cancel', 'Annuler un import'),
    ('report:cancel', 'report', 'cancel', 'Annuler un rapport')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- ADMIN reste strictement technique (V52) : pas de droits metier M11.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('report:share','report:cancel')
WHERE r.code IN ('DIR','SE')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('import:cancel')
WHERE r.code IN ('DIR','SE')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
