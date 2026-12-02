-- Script SQL V15__extend_projects_for_m1.sql du module M1 Projets et programmes.
CREATE TABLE donors (
    id              UUID         NOT NULL,
    organization_id UUID         NOT NULL,
    code            VARCHAR(50)  NOT NULL,
    name            VARCHAR(200) NOT NULL,
    contact_email   VARCHAR(320),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_donors PRIMARY KEY (id),
    CONSTRAINT uq_donors_org_code UNIQUE (organization_id, code),
    CONSTRAINT fk_donors_org FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT,
    CONSTRAINT ck_donors_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_donors_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_donors_version_non_negative CHECK (version >= 0)
);

ALTER TABLE projects
    ADD COLUMN description TEXT,
    ADD COLUMN donor_id UUID,
    ADD COLUMN budget_amount NUMERIC(19, 2),
    ADD COLUMN currency VARCHAR(3),
    ADD COLUMN start_date DATE,
    ADD COLUMN end_date DATE,
    ADD COLUMN status VARCHAR(30) NOT NULL DEFAULT 'EN_PREPARATION',
    ADD COLUMN direct_households_target INTEGER,
    ADD COLUMN manager_user_id UUID,
    ADD COLUMN submitted_at TIMESTAMPTZ,
    ADD COLUMN approved_at TIMESTAMPTZ,
    ADD COLUMN suspended_at TIMESTAMPTZ,
    ADD COLUMN closed_at TIMESTAMPTZ,
    ADD COLUMN suspension_reason TEXT,
    ADD COLUMN closure_note TEXT;

ALTER TABLE projects
    ADD CONSTRAINT fk_projects_donor FOREIGN KEY (donor_id) REFERENCES donors (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_projects_manager_user FOREIGN KEY (manager_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_projects_status CHECK (status IN ('EN_PREPARATION','SOUMIS','APPROUVE','EN_COURS','SUSPENDU','CLOTURE')),
    ADD CONSTRAINT ck_projects_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    ADD CONSTRAINT ck_projects_currency CHECK (currency IS NULL OR btrim(currency) <> ''),
    ADD CONSTRAINT ck_projects_budget_non_negative CHECK (budget_amount IS NULL OR budget_amount >= 0),
    ADD CONSTRAINT ck_projects_target_non_negative CHECK (direct_households_target IS NULL OR direct_households_target >= 0);

CREATE INDEX idx_projects_org_status ON projects (organization_id, status);
CREATE INDEX idx_projects_donor ON projects (donor_id);
CREATE INDEX idx_projects_manager ON projects (manager_user_id);

COMMENT ON TABLE donors IS 'Bailleurs référencés par les projets M1';
COMMENT ON COLUMN projects.status IS 'Statut workflow M1 RG-01';
