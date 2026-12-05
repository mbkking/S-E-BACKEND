-- V53 : finalisation du module M1 (projets, bailleurs, partenaires, zones, workflow).
--
-- Cette migration est additive et conserve les donnees existantes. Elle :
--   * enrichit les bailleurs (type, coordonnees, informations institutionnelles, archivage) ;
--   * enrichit les partenaires (organisation, type, coordonnees, archivage) ;
--   * ajoute les champs projet objectif general, cible beneficiaires, auteur de creation
--     et date de demarrage effectif ;
--   * fiabilise les zones projet (unicite des cibles) ;
--   * ajoute les permissions des commandes de cycle de vie start/return/reject.

-- 1. Bailleurs ---------------------------------------------------------------
ALTER TABLE donors ADD COLUMN IF NOT EXISTS type VARCHAR(40);
ALTER TABLE donors ADD COLUMN IF NOT EXISTS country VARCHAR(100);
ALTER TABLE donors ADD COLUMN IF NOT EXISTS address TEXT;
ALTER TABLE donors ADD COLUMN IF NOT EXISTS contact_name VARCHAR(200);
ALTER TABLE donors ADD COLUMN IF NOT EXISTS contact_phone VARCHAR(50);
ALTER TABLE donors ADD COLUMN IF NOT EXISTS website VARCHAR(320);
ALTER TABLE donors ADD COLUMN IF NOT EXISTS institutional_info TEXT;
ALTER TABLE donors ADD COLUMN IF NOT EXISTS archived_at TIMESTAMPTZ;
ALTER TABLE donors ADD COLUMN IF NOT EXISTS archive_reason TEXT;

ALTER TABLE donors
    ADD CONSTRAINT ck_donors_type CHECK (
        type IS NULL OR type IN ('BILATERAL','MULTILATERAL','FOUNDATION','PRIVATE','NGO','GOVERNMENT','INDIVIDUAL','OTHER')
    );

CREATE INDEX IF NOT EXISTS idx_donors_org_active ON donors (organization_id, active);

-- 2. Projets ----------------------------------------------------------------
ALTER TABLE projects ADD COLUMN IF NOT EXISTS general_objective TEXT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS beneficiaries_target INTEGER;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS created_by UUID;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS started_at TIMESTAMPTZ;

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_projects_beneficiaries_target CHECK (beneficiaries_target IS NULL OR beneficiaries_target >= 0);

-- Reprise des objectifs generaux deja saisis dans la table des objectifs.
UPDATE projects p
SET general_objective = source.text
FROM (
    SELECT DISTINCT ON (project_id) project_id, text
    FROM project_objectives
    WHERE type = 'GENERAL'
    ORDER BY project_id, sort_order, created_at
) source
WHERE p.id = source.project_id
  AND p.general_objective IS NULL;

-- 3. Partenaires -------------------------------------------------------------
ALTER TABLE partners ADD COLUMN IF NOT EXISTS organization_id UUID;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS code VARCHAR(50);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS type VARCHAR(40) NOT NULL DEFAULT 'OTHER';
ALTER TABLE partners ADD COLUMN IF NOT EXISTS contact_name VARCHAR(200);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS contact_phone VARCHAR(50);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS address TEXT;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS country VARCHAR(100);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS website VARCHAR(320);
ALTER TABLE partners ADD COLUMN IF NOT EXISTS notes TEXT;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS archived_at TIMESTAMPTZ;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS archive_reason TEXT;
ALTER TABLE partners ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- Reprise de l'organisation a partir des projets auxquels le partenaire est rattache.
UPDATE partners p
SET organization_id = source.organization_id
FROM (
    SELECT DISTINCT ON (pp.partner_id) pp.partner_id, pr.organization_id
    FROM project_partners pp
    JOIN projects pr ON pr.id = pp.project_id
    ORDER BY pp.partner_id, pp.created_at
) source
WHERE p.id = source.partner_id
  AND p.organization_id IS NULL;

-- Si l'installation ne contient qu'une organisation, les partenaires orphelins
-- peuvent lui etre rattaches sans ambiguite.
UPDATE partners
SET organization_id = (SELECT id FROM organizations ORDER BY created_at, id LIMIT 1)
WHERE organization_id IS NULL
  AND (SELECT count(*) FROM organizations) = 1;

ALTER TABLE partners
    ADD CONSTRAINT fk_partners_organization FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_partners_type CHECK (type IN ('IMPLEMENTATION','INSTITUTIONAL','OTHER')),
    ADD CONSTRAINT ck_partners_version_non_negative CHECK (version >= 0);

CREATE UNIQUE INDEX IF NOT EXISTS uq_partners_org_code
    ON partners (organization_id, code)
    WHERE code IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_partners_org_active ON partners (organization_id, active);
CREATE INDEX IF NOT EXISTS idx_partners_type ON partners (type);

-- 4. Zones projet : unicite de la cible --------------------------------------
-- Les doublons historiques eventuels sont supprimes avant la creation des index.
DELETE FROM project_zones z
USING project_zones d
WHERE z.project_id = d.project_id
  AND z.id > d.id
  AND (
        (z.region_id IS NOT NULL AND z.region_id = d.region_id)
     OR (z.department_id IS NOT NULL AND z.department_id = d.department_id)
     OR (z.commune_id IS NOT NULL AND z.commune_id = d.commune_id)
     OR (z.village_id IS NOT NULL AND z.village_id = d.village_id)
  );

CREATE UNIQUE INDEX IF NOT EXISTS uq_project_zones_region
    ON project_zones (project_id, region_id) WHERE region_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_project_zones_department
    ON project_zones (project_id, department_id) WHERE department_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_project_zones_commune
    ON project_zones (project_id, commune_id) WHERE commune_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_project_zones_village
    ON project_zones (project_id, village_id) WHERE village_id IS NOT NULL;

-- 5. Permissions du cycle de vie projet --------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, 'project', v.action, v.description, NOW()
FROM (VALUES
    ('project:start',  'start',  'Demarrer un projet approuve'),
    ('project:return', 'return', 'Retourner un projet soumis pour correction'),
    ('project:reject', 'reject', 'Rejeter un projet soumis')
) AS v(code, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'project:start'
WHERE r.code IN ('DIR','COORD','CP')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:return','project:reject')
WHERE r.code IN ('DIR','COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

COMMENT ON COLUMN projects.general_objective IS 'Objectif general du projet (synthese, complete par les objectifs specifiques)';
COMMENT ON COLUMN projects.beneficiaries_target IS 'Nombre cible de beneficiaires directs du projet';
COMMENT ON COLUMN projects.created_by IS 'Utilisateur createur du projet (tracabilite)';
COMMENT ON COLUMN projects.started_at IS 'Date de passage effectif du projet en EN_COURS';
COMMENT ON COLUMN partners.type IS 'IMPLEMENTATION, INSTITUTIONAL ou OTHER ; les bailleurs financiers sont geres dans donors';
COMMENT ON COLUMN donors.type IS 'Type de bailleur (bilateral, multilaterale, fondation, prive, ONG, Etat, individu, autre)';
