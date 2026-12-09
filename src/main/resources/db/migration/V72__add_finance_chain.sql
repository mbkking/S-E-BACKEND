-- Migration V72 : chaine financiere complete (topo frontend, lot 5A : B31, B32, B33, B34, B35, B36).
--
-- 1. B31 : permission de validation des depenses (`budget:validate`) pour FIN, DIR et COORD.
--    L'enregistrement (`budget:manage`) et la lecture (`budget:read`) restent separes.
--    ADMIN ne conserve aucun droit metier (arbitrage Module 0).
-- 2. B32 : conventions de financement avec tranches de dechargement.
-- 3. B33 : engagements (bons de commande / contrats / marches) lies a une ligne.
-- 4. B34 : depenses justifiees par une piece, avec decision de validation/rejet.
-- 5. B35 : reallocation budgetaire entre lignes de meme devise.
--
-- Migration additive : aucune donnee existante n'est supprimee.

-- 1. Droit de validation des depenses (enregistrement reste budget:manage, lecture budget:read) ------
INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'budget:validate', 'Valider les depenses du budget projet', 'budget', 'validate', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'budget:validate');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'budget:validate'
WHERE r.code IN ('FIN', 'DIR', 'COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 2. Conventions de financement --------------------------------------------------
CREATE TABLE finance_conventions (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    donor_id UUID NOT NULL REFERENCES donors (id) ON DELETE RESTRICT,
    agreement_ref VARCHAR(80) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    created_by UUID REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_finance_conventions_project_agreement UNIQUE (project_id, agreement_ref),
    CONSTRAINT ck_finance_conventions_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_finance_conventions_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_finance_conventions_version_non_negative CHECK (version >= 0)
);

CREATE TABLE finance_tranches (
    id UUID PRIMARY KEY,
    convention_id UUID NOT NULL REFERENCES finance_conventions (id) ON DELETE CASCADE,
    label VARCHAR(120) NOT NULL,
    expected_date DATE NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    received_date DATE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_finance_tranches_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_finance_tranches_version_non_negative CHECK (version >= 0)
);

CREATE TABLE finance_events (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    entity_type VARCHAR(30) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(60) NOT NULL,
    reason TEXT,
    actor_id UUID REFERENCES users (id) ON DELETE SET NULL,
    actor_name VARCHAR(200) NOT NULL DEFAULT '',
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_finance_events_project_entity ON finance_events (project_id, entity_type, entity_id, occurred_at DESC);

CREATE TABLE finance_commitments (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    line_id UUID NOT NULL REFERENCES budget_lines (id) ON DELETE CASCADE,
    activity_id UUID REFERENCES project_activities (id) ON DELETE SET NULL,
    reference VARCHAR(40) NOT NULL,
    supplier VARCHAR(160) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    amount NUMERIC(19, 2) NOT NULL,
    date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'open',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    created_by UUID REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_finance_commitments_project_reference UNIQUE (project_id, reference),
    CONSTRAINT ck_finance_commitments_status CHECK (status IN ('open', 'settled', 'cancelled')),
    CONSTRAINT ck_finance_commitments_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_finance_commitments_version_non_negative CHECK (version >= 0)
);

CREATE INDEX idx_finance_commitments_project_status ON finance_commitments (project_id, status, date DESC);

CREATE TABLE finance_expenses (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    line_id UUID NOT NULL REFERENCES budget_lines (id) ON DELETE CASCADE,
    activity_id UUID REFERENCES project_activities (id) ON DELETE SET NULL,
    commitment_id UUID REFERENCES finance_commitments (id) ON DELETE SET NULL,
    reference VARCHAR(60) NOT NULL,
    date DATE NOT NULL,
    payee VARCHAR(160) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'XOF',
    evidence_url VARCHAR(1500),
    overrun_reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'recorded',
    decided_by UUID REFERENCES users (id) ON DELETE SET NULL,
    decided_on TIMESTAMPTZ,
    decision_comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    created_by UUID REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_finance_expenses_project_reference UNIQUE (project_id, reference),
    CONSTRAINT ck_finance_expenses_status CHECK (status IN ('recorded', 'validated', 'rejected')),
    CONSTRAINT ck_finance_expenses_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_finance_expenses_version_non_negative CHECK (version >= 0)
);

CREATE INDEX idx_finance_expenses_project_status ON finance_expenses (project_id, status, date DESC);

CREATE TABLE finance_reallocations (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    from_line_id UUID NOT NULL REFERENCES budget_lines (id) ON DELETE CASCADE,
    to_line_id UUID NOT NULL REFERENCES budget_lines (id) ON DELETE CASCADE,
    amount NUMERIC(19, 2) NOT NULL,
    reason TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_finance_reallocations_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_finance_reallocations_project ON finance_reallocations (project_id, created_at DESC);

-- 3. Extension du budget light : categories, structure, convention, revision -------------
ALTER TABLE budget_lines
    ADD COLUMN category VARCHAR(30) NOT NULL DEFAULT 'other',
    ADD COLUMN structure_id UUID,
    ADD COLUMN convention_id UUID,
    ADD COLUMN revision BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN created_by UUID REFERENCES users (id) ON DELETE SET NULL;

ALTER TABLE budget_lines
    ADD CONSTRAINT fk_budget_lines_convention FOREIGN KEY (convention_id) REFERENCES finance_conventions (id) ON DELETE RESTRICT;

CREATE INDEX idx_budget_lines_project_structure ON budget_lines (project_id, structure_id);

COMMENT ON COLUMN budget_lines.category IS 'Categorie fonctionnelle : personnel, equipment, training, services, travel, operations, indirect, other';
COMMENT ON COLUMN budget_lines.structure_id IS 'Element de structure du projet (composante ou sous-composante) budgetise';
COMMENT ON COLUMN budget_lines.convention_id IS 'Convention de financement (funder) liee a la ligne';
COMMENT ON COLUMN budget_lines.revision IS 'Revision optimistice de la ligne budgetaire';

COMMENT ON TABLE finance_conventions IS 'Conventions de financement d un projet (B31)';
COMMENT ON TABLE finance_tranches IS 'Tranches de dechargement d une convention (B31)';
COMMENT ON TABLE finance_events IS 'Journal des evenements metier de la chaine financiere (B31-B36)';
COMMENT ON TABLE finance_commitments IS 'Engagements de depenses lies a une ligne budgetaire (B33)';
COMMENT ON TABLE finance_expenses IS 'Depenses justifiees par une piece avec decision (B34)';
COMMENT ON TABLE finance_reallocations IS 'Reallocations de budget entre lignes de meme devise (B35)';
