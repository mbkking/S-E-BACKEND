-- V71 : programmes, secteurs, financements multiples et suppression logique
-- (topo frontend, lot 4 : B25, B26, B27 + champ programme absent).
--
-- 1. Programmes : un projet peut etre un programme (kind=PROGRAM) ou etre
--    rattache a un programme (program_id). La profondeur reste limitee a un
--    niveau : un programme ne peut pas dependre d'un autre programme.
-- 2. B26 : referentiel de secteurs par organisation et liaison projet/secteur.
-- 3. B25 : plusieurs sources de financement par projet (bailleur, montant,
--    devise, periode). Le champ historique projects.donor_id reste le bailleur
--    principal et n'est pas modifie.
-- 4. B27 : suppression logique d'un projet en preparation jamais soumis.
--
-- Migration additive : aucune donnee existante n'est supprimee. Les projets
-- existants sont de type PROJECT.

ALTER TABLE projects
    ADD COLUMN kind VARCHAR(20) NOT NULL DEFAULT 'PROJECT',
    ADD COLUMN program_id UUID,
    ADD COLUMN deleted_at TIMESTAMPTZ,
    ADD COLUMN deleted_by UUID;

ALTER TABLE projects
    ADD CONSTRAINT ck_projects_kind CHECK (kind IN ('PROJECT', 'PROGRAM')),
    ADD CONSTRAINT fk_projects_program FOREIGN KEY (program_id) REFERENCES projects (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_projects_deleted_by FOREIGN KEY (deleted_by) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_projects_not_own_program CHECK (program_id IS NULL OR program_id <> id);

CREATE INDEX idx_projects_program ON projects (program_id);
CREATE INDEX idx_projects_not_deleted ON projects (organization_id) WHERE deleted_at IS NULL;

COMMENT ON COLUMN projects.kind IS 'PROJECT pour un projet, PROGRAM pour un programme portefeuille';
COMMENT ON COLUMN projects.program_id IS 'Programme parent facultatif (un seul niveau)';
COMMENT ON COLUMN projects.deleted_at IS 'Suppression logique : projet en preparation jamais soumis';

-- B26 : referentiel des secteurs d'intervention ------------------------------
CREATE TABLE sectors (
    id              UUID         NOT NULL,
    organization_id UUID         NOT NULL,
    code            VARCHAR(50)  NOT NULL,
    name            VARCHAR(200) NOT NULL,
    description     TEXT,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_sectors PRIMARY KEY (id),
    CONSTRAINT uq_sectors_org_code UNIQUE (organization_id, code),
    CONSTRAINT fk_sectors_org FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT,
    CONSTRAINT ck_sectors_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_sectors_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_sectors_version_non_negative CHECK (version >= 0)
);

CREATE INDEX idx_sectors_org_active ON sectors (organization_id, active);

CREATE TABLE project_sectors (
    id         UUID        NOT NULL,
    project_id UUID        NOT NULL,
    sector_id  UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_project_sectors PRIMARY KEY (id),
    CONSTRAINT uq_project_sectors_pair UNIQUE (project_id, sector_id),
    CONSTRAINT fk_project_sectors_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_sectors_sector FOREIGN KEY (sector_id) REFERENCES sectors (id) ON DELETE RESTRICT
);

CREATE INDEX idx_project_sectors_project ON project_sectors (project_id);
CREATE INDEX idx_project_sectors_sector ON project_sectors (sector_id);

-- B25 : sources de financement multiples ------------------------------------
CREATE TABLE project_fundings (
    id          UUID          NOT NULL,
    project_id  UUID          NOT NULL,
    donor_id    UUID          NOT NULL,
    label       VARCHAR(200),
    amount      NUMERIC(19, 2),
    currency    VARCHAR(3),
    start_date  DATE,
    end_date    DATE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version     BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_fundings PRIMARY KEY (id),
    CONSTRAINT fk_project_fundings_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_fundings_donor FOREIGN KEY (donor_id) REFERENCES donors (id) ON DELETE RESTRICT,
    CONSTRAINT ck_project_fundings_amount_non_negative CHECK (amount IS NULL OR amount >= 0),
    CONSTRAINT ck_project_fundings_currency_not_blank CHECK (currency IS NULL OR btrim(currency) <> ''),
    CONSTRAINT ck_project_fundings_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_project_fundings_version_non_negative CHECK (version >= 0)
);

CREATE INDEX idx_project_fundings_project ON project_fundings (project_id);
CREATE INDEX idx_project_fundings_donor ON project_fundings (donor_id);

COMMENT ON TABLE project_fundings IS 'Sources de financement d un projet (B25)';
COMMENT ON TABLE sectors IS 'Referentiel des secteurs d intervention (B26)';

-- B27 : droit de suppression logique d'un projet -----------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), 'project:delete', 'project', 'delete',
       'Supprimer logiquement un projet en preparation jamais soumis', now()
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = 'project:delete');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'project:delete'
WHERE r.code IN ('DIR', 'COORD', 'CP')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
